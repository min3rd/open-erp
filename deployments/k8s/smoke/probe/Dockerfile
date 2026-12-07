# Build context is assembled by scripts/smoke-gateway-k8s.mjs:
#   GatewayProbe.java, Dockerfile and the gateway quarkus-app runtime.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /probe
COPY GatewayProbe.java .
COPY quarkus-app /gateway
RUN mkdir -p /probe/classes \
    && javac -cp "/gateway/app/*:/gateway/lib/main/*:/gateway/lib/boot/*" -d /probe/classes GatewayProbe.java

FROM eclipse-temurin:21-jre
WORKDIR /probe
COPY --from=build /gateway /gateway
COPY --from=build /probe/classes /probe/classes
ENTRYPOINT ["sleep", "infinity"]
