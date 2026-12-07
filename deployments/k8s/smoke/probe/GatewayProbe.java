import com.google.protobuf.Value;
import com.vn9melody.openerp.plugin.data.v1.ExecuteRequest;
import com.vn9melody.openerp.plugin.data.v1.ExecuteResponse;
import com.vn9melody.openerp.plugin.data.v1.PingRequest;
import com.vn9melody.openerp.plugin.data.v1.PingResponse;
import com.vn9melody.openerp.plugin.data.v1.PluginDataServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.MetadataUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Sprint 19 smoke probe for the Plugin Data Gateway failover / OTel checks.
 * Runs inside the cluster so calls resolve the ClusterIP Service (not a single
 * pod). Every invocation creates a fresh channel to force a new TCP connection
 * and therefore a new Kubernetes load-balancing decision.
 */
public final class GatewayProbe {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static void main(String[] args) throws Exception {
        Map<String, String> options = parse(args);
        String mode = options.getOrDefault("mode", "ping");
        String target = options.getOrDefault("target", "openerp-plugin-gateway");
        int port = Integer.parseInt(options.getOrDefault("port",
                "health".equals(mode) ? "8089" : "9091"));
        String probeId = options.getOrDefault("probe-id", "probe-" + randomHex(4));
        String traceId = options.getOrDefault("trace-id", randomHex(16));
        String parentSpanId = randomHex(8);
        String traceparent = options.getOrDefault("traceparent",
                "00-" + traceId + "-" + parentSpanId + "-01");

        System.out.println("probe_id=" + probeId);
        System.out.println("mode=" + mode);
        System.out.println("target=" + target + ":" + port);
        System.out.println("trace_id=" + traceId);
        System.out.println("traceparent=" + traceparent);

        try {
            switch (mode) {
                case "health" -> health(target, port, probeId, traceparent);
                case "ping" -> ping(target, port, probeId, traceparent);
                case "execute" -> execute(target, port, probeId, traceparent,
                        options.getOrDefault("token", ""),
                        options.getOrDefault("query", "catalog.types.visible"));
                default -> throw new IllegalArgumentException("unknown mode " + mode);
            }
            System.out.println("RESULT=OK");
        } catch (Exception e) {
            System.out.println("RESULT=FAIL " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace(System.out);
            System.exit(1);
        }
    }

    private static void health(String target, int port, String probeId, String traceparent)
            throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + target + ":" + port + "/q/health/ready?probe=" + probeId))
                .timeout(Duration.ofSeconds(10))
                .header("x-probe-id", probeId)
                .header("traceparent", traceparent)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("http_status=" + response.statusCode());
        String body = response.body();
        System.out.println("http_body=" + (body.length() > 300 ? body.substring(0, 300) : body));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("health status " + response.statusCode());
        }
    }

    private static void ping(String target, int port, String probeId, String traceparent) {
        ManagedChannel channel = channel(target, port);
        try {
            PingResponse response = stub(channel, probeId, traceparent, "")
                    .withDeadlineAfter(10, TimeUnit.SECONDS)
                    .ping(PingRequest.newBuilder().build());
            System.out.println("service=" + response.getService());
            System.out.println("version=" + response.getVersion());
        } finally {
            close(channel);
        }
    }

    private static void execute(String target, int port, String probeId, String traceparent,
                                String token, String queryId) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("execute mode requires --token");
        }
        ManagedChannel channel = channel(target, port);
        try {
            ExecuteRequest request = ExecuteRequest.newBuilder()
                    .setQueryId(queryId)
                    .setRequestId(probeId)
                    .putParams("page", Value.newBuilder().setNumberValue(1).build())
                    .putParams("size", Value.newBuilder().setNumberValue(10).build())
                    .build();
            ExecuteResponse response = stub(channel, probeId, traceparent, token)
                    .withDeadlineAfter(15, TimeUnit.SECONDS)
                    .execute(request);
            System.out.println("success=" + response.getSuccess());
            System.out.println("code=" + response.getCode());
            System.out.println("rows=" + response.getRowsCount());
            System.out.println("total_rows=" + response.getTotalRows());
            if (!response.getSuccess()) {
                throw new IllegalStateException("execute returned " + response.getCode());
            }
        } finally {
            close(channel);
        }
    }

    private static PluginDataServiceGrpc.PluginDataServiceBlockingStub stub(
            ManagedChannel channel, String probeId, String traceparent, String token) {
        Metadata metadata = new Metadata();
        metadata.put(Metadata.Key.of("x-probe-id", Metadata.ASCII_STRING_MARSHALLER), probeId);
        metadata.put(Metadata.Key.of("traceparent", Metadata.ASCII_STRING_MARSHALLER), traceparent);
        if (token != null && !token.isBlank()) {
            metadata.put(Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER), token);
        }
        return PluginDataServiceGrpc.newBlockingStub(channel)
                .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata));
    }

    private static ManagedChannel channel(String target, int port) {
        return NettyChannelBuilder.forAddress(target, port).usePlaintext().build();
    }

    private static void close(ManagedChannel channel) {
        channel.shutdownNow();
        try {
            channel.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Map<String, String> parse(String[] args) {
        Map<String, String> values = new HashMap<>();
        for (int index = 0; index < args.length; index++) {
            String argument = args[index];
            if (!argument.startsWith("--")) {
                continue;
            }
            String key = argument.substring(2);
            String value = index + 1 < args.length && !args[index + 1].startsWith("--")
                    ? args[++index] : "true";
            values.put(key, value);
        }
        return values;
    }

    private static String randomHex(int bytes) {
        byte[] data = new byte[bytes];
        RANDOM.nextBytes(data);
        StringBuilder value = new StringBuilder(bytes * 2);
        for (byte item : data) {
            value.append(String.format("%02x", item));
        }
        return value.toString();
    }

    private GatewayProbe() {
    }
}
