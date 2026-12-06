package com.vn9melody.openerp.plugins.doctpl.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Built-in merge formatters: numbers-in-words, currency/date, VietQR and barcodes. */
@ApplicationScoped
public class FormatterService {

    private static final String[] VI_ONES = {
        "không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"
    };
    private static final String[] EN_ONES = {
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen",
        "eighteen", "nineteen"
    };
    private static final String[] EN_TENS = {
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    };

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public String apply(String formatter, Object value) {
        if (value == null) {
            return "";
        }
        String name = formatter == null || formatter.isBlank() ? "text" : formatter.trim().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "num2words_vi", "numwords_vi", "numbertovietnamese" -> num2wordsVi(value);
            case "num2words_en", "numwords_en", "numbertoenglish" -> num2wordsEn(value);
            case "formatcurrency", "currency" -> currency(value);
            case "formatdate", "date" -> date(value);
            case "formatdatetime", "datetime" -> dateTime(value);
            case "formatnumber", "number" -> number(value);
            case "formatbytes", "bytes" -> bytes(value);
            case "uppercase", "upper" -> String.valueOf(value).toUpperCase(Locale.ROOT);
            case "lowercase", "lower" -> String.valueOf(value).toLowerCase(Locale.ROOT);
            case "vietqr" -> vietQr(value.toString());
            default -> String.valueOf(value);
        };
    }

    public String currency(Object value) {
        BigDecimal amount = decimal(value);
        DecimalFormat format = new DecimalFormat("#,##0.##", new DecimalFormatSymbols(new Locale("vi", "VN")));
        return format.format(amount);
    }

    public String number(Object value) {
        return currency(value);
    }

    public String date(Object value) {
        LocalDate date = toLocalDate(value);
        return date == null ? "" : DATE.format(date);
    }

    public String dateTime(Object value) {
        LocalDateTime time = toLocalDateTime(value);
        return time == null ? "" : DATETIME.format(time);
    }

    public String bytes(Object value) {
        BigDecimal amount = decimal(value);
        if (amount.doubleValue() < 1024) {
            return amount.setScale(0, RoundingMode.HALF_UP) + " B";
        }
        if (amount.doubleValue() < 1024 * 1024) {
            return amount.divide(BigDecimal.valueOf(1024), 1, RoundingMode.HALF_UP)
                    .toPlainString().replace('.', ',') + " KB";
        }
        return amount.divide(BigDecimal.valueOf(1024 * 1024), 1, RoundingMode.HALF_UP)
                .toPlainString().replace('.', ',') + " MB";
    }

    /** Dynamic VietQR image URL (bank code + account + amount + content). */
    public String vietQr(String value) {
        Map<String, String> parts = parseQuery(value);
        String bank = parts.getOrDefault("bank", parts.getOrDefault("bank_code", ""));
        String account = parts.getOrDefault("account", parts.getOrDefault("account_no", ""));
        String amount = parts.getOrDefault("amount", "0");
        String content = parts.getOrDefault("content", parts.getOrDefault("addInfo", ""));
        if (bank.isBlank() || account.isBlank()) {
            return "https://img.vietqr.io/image/970436-" + encode(account) + "-compact2.png?amount="
                    + encode(amount) + "&addInfo=" + encode(content);
        }
        return "https://img.vietqr.io/image/" + encode(bank) + "-" + encode(account)
                + "-compact2.png?amount=" + encode(amount) + "&addInfo=" + encode(content);
    }

    public byte[] qrPng(String content, int size) {
        return barcode(content, BarcodeFormat.QR_CODE, size, size);
    }

    public byte[] barcodePng(String content, String symbology, int width, int height) {
        BarcodeFormat format = switch ((symbology == null ? "" : symbology).toUpperCase(Locale.ROOT)) {
            case "QR", "QR_CODE", "VIETQR" -> BarcodeFormat.QR_CODE;
            case "CODE_39" -> BarcodeFormat.CODE_39;
            case "EAN_13" -> BarcodeFormat.EAN_13;
            default -> BarcodeFormat.CODE_128;
        };
        return barcode(content, format, Math.max(width, 60), Math.max(height, 40));
    }

    private byte[] barcode(String content, BarcodeFormat format, int width, int height) {
        if (content == null || content.isBlank()) {
            return new byte[0];
        }
        try {
            Map<EncodeHintType, Object> hints = new LinkedHashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            BitMatrix matrix = new MultiFormatWriter().encode(content, format, width, height, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    // --------------------------------------------------------- number words

    public String num2wordsVi(Object value) {
        BigDecimal amount = decimal(value);
        long integer = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        StringBuilder builder = new StringBuilder(readVi(integer));
        BigDecimal fraction = amount.subtract(BigDecimal.valueOf(integer)).abs();
        if (fraction.compareTo(BigDecimal.ZERO) > 0) {
            int cents = fraction.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
            builder.append(" phẩy ").append(readVi(cents));
        }
        String text = builder.toString();
        return text.isEmpty() ? "không" : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public String num2wordsEn(Object value) {
        BigDecimal amount = decimal(value);
        long integer = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        return readEn(integer);
    }

    private String readVi(long number) {
        if (number == 0) {
            return "không";
        }
        boolean negative = number < 0;
        long value = Math.abs(number);
        String[] units = {"", " nghìn", " triệu", " tỷ", " nghìn tỷ", " triệu tỷ", " tỷ tỷ"};
        java.util.List<Integer> chunks = new java.util.ArrayList<>();
        while (value > 0) {
            chunks.add((int) (value % 1000));
            value /= 1000;
        }
        StringBuilder builder = new StringBuilder();
        boolean higherNonZero = false;
        for (int i = chunks.size() - 1; i >= 0; i--) {
            int chunk = chunks.get(i);
            if (chunk == 0) {
                continue;
            }
            String text = readViGroup(chunk, higherNonZero);
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(text).append(units[Math.min(i, units.length - 1)]);
            higherNonZero = true;
        }
        String result = builder.toString().trim().replaceAll("\s+", " ");
        return negative ? "âm " + result : result;
    }

    private String readViGroup(int number, boolean hasHigher) {
        int hundreds = number / 100;
        int tens = (number % 100) / 10;
        int ones = number % 10;
        StringBuilder builder = new StringBuilder();
        if (hundreds > 0 || hasHigher) {
            builder.append(VI_ONES[hundreds]).append(" trăm");
        }
        if (tens > 1) {
            if (!builder.isEmpty()) builder.append(" ");
            builder.append(VI_ONES[tens]).append(" mươi");
            if (ones == 1) builder.append(" mốt");
            else if (ones == 5) builder.append(" lăm");
            else if (ones > 0) builder.append(" ").append(VI_ONES[ones]);
        } else if (tens == 1) {
            if (!builder.isEmpty()) builder.append(" ");
            builder.append("mười");
            if (ones == 5) builder.append(" lăm");
            else if (ones > 0) builder.append(" ").append(VI_ONES[ones]);
        } else if (ones > 0) {
            if (!builder.isEmpty()) builder.append(" linh ");
            builder.append(VI_ONES[ones]);
        }
        return builder.toString().trim();
    }

    private String readEn(long number) {
        if (number == 0) {
            return "zero";
        }
        if (number < 0) {
            return "minus " + readEn(-number);
        }
        if (number < 20) {
            return EN_ONES[(int) number];
        }
        if (number < 100) {
            int tens = (int) (number / 10);
            int ones = (int) (number % 10);
            return EN_TENS[tens] + (ones > 0 ? "-" + EN_ONES[ones] : "");
        }
        if (number < 1000) {
            return readEn(number / 100) + " hundred"
                    + (number % 100 > 0 ? " and " + readEn(number % 100) : "");
        }
        String[] units = {"", " thousand", " million", " billion", " trillion"};
        int group = 0;
        long value = number;
        StringBuilder builder = new StringBuilder();
        while (value > 0) {
            int chunk = (int) (value % 1000);
            if (chunk > 0) {
                String text = readEn(chunk) + units[group];
                builder.insert(0, text + (builder.isEmpty() ? "" : " "));
            }
            value /= 1000;
            group++;
        }
        return builder.toString().trim();
    }

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        String text = String.valueOf(value == null ? "0" : value)
                .replace(" ", "").replace(".", "").replace(",", ".");
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof OffsetDateTime time) {
            return time.toLocalDate();
        }
        if (value instanceof LocalDateTime time) {
            return time.toLocalDate();
        }
        String text = String.valueOf(value);
        try {
            return LocalDate.parse(text.substring(0, Math.min(10, text.length())));
        } catch (Exception e) {
            try {
                return OffsetDateTime.parse(text).toLocalDate();
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime time) {
            return time;
        }
        if (value instanceof OffsetDateTime time) {
            return time.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        try {
            return OffsetDateTime.parse(String.valueOf(value))
                    .atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        } catch (Exception e) {
            LocalDate date = toLocalDate(value);
            return date == null ? null : date.atStartOfDay();
        }
    }

    private static Map<String, String> parseQuery(String value) {
        Map<String, String> map = new LinkedHashMap<>();
        if (value == null) {
            return map;
        }
        for (String part : value.split("[&;]")) {
            int index = part.indexOf('=');
            if (index > 0) {
                map.put(part.substring(0, index).trim(), part.substring(index + 1).trim());
            }
        }
        return map;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
