package com.promoit.otp.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Минимальные JSON-хелперы для разбора запросов и сериализации ответов.
 */
public final class JsonUtils {
    private JsonUtils() {
    }

    public static Map<String, String> parseObject(String json) {
        if (json == null) {
            return Map.of();
        }

        String trimmed = json.trim();
        if (trimmed.isEmpty() || "{}".equals(trimmed)) {
            return Map.of();
        }
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new IllegalArgumentException("Invalid JSON object");
        }

        Map<String, String> result = new LinkedHashMap<>();
        int index = 1;
        while (index < trimmed.length() - 1) {
            index = skipWhitespace(trimmed, index);
            if (index >= trimmed.length() - 1) {
                break;
            }
            if (trimmed.charAt(index) == ',') {
                index++;
                continue;
            }
            if (trimmed.charAt(index) != '"') {
                throw new IllegalArgumentException("Expected string key");
            }
            ParseResult key = readString(trimmed, index);
            index = skipWhitespace(trimmed, key.nextIndex);
            if (trimmed.charAt(index) != ':') {
                throw new IllegalArgumentException("Expected colon after key");
            }
            index = skipWhitespace(trimmed, index + 1);
            ParseResult value = readValue(trimmed, index);
            result.put(key.value, value.value);
            index = skipWhitespace(trimmed, value.nextIndex);
            if (index < trimmed.length() - 1 && trimmed.charAt(index) == ',') {
                index++;
            }
        }
        return result;
    }

    public static String toJson(Map<String, ?> map) {
        StringBuilder builder = new StringBuilder();
        builder.append('{');
        boolean first = true;
        for (Map.Entry<String, ?> entry : map.entrySet()) {
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append('"').append(escape(entry.getKey())).append('"').append(':');
            appendValue(builder, entry.getValue());
        }
        builder.append('}');
        return builder.toString();
    }

    public static String toJsonArray(List<? extends Map<String, ?>> items) {
        StringBuilder builder = new StringBuilder();
        builder.append('[');
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(toJson(items.get(i)));
        }
        builder.append(']');
        return builder.toString();
    }

    public static List<String> splitCsv(String value) {
        if (Strings.isBlank(value)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String part : value.split(",")) {
            if (!Strings.isBlank(part)) {
                result.add(part.trim());
            }
        }
        return result;
    }

    private static void appendValue(StringBuilder builder, Object value) {
        if (value == null) {
            builder.append("null");
        } else if (value instanceof Number || value instanceof Boolean) {
            builder.append(value);
        } else {
            builder.append('"').append(escape(String.valueOf(value))).append('"');
        }
    }

    private static int skipWhitespace(String text, int index) {
        while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index;
    }

    private static ParseResult readString(String text, int start) {
        StringBuilder builder = new StringBuilder();
        int index = start + 1;
        while (index < text.length()) {
            char c = text.charAt(index);
            if (c == '\\') {
                if (index + 1 >= text.length()) {
                    throw new IllegalArgumentException("Invalid escape sequence");
                }
                char escaped = text.charAt(index + 1);
                switch (escaped) {
                    case '"':
                    case '\\':
                    case '/':
                        builder.append(escaped);
                        break;
                    case 'b':
                        builder.append('\b');
                        break;
                    case 'f':
                        builder.append('\f');
                        break;
                    case 'n':
                        builder.append('\n');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case 't':
                        builder.append('\t');
                        break;
                    default:
                        throw new IllegalArgumentException("Unsupported escape sequence");
                }
                index += 2;
                continue;
            }
            if (c == '"') {
                return new ParseResult(builder.toString(), index + 1);
            }
            builder.append(c);
            index++;
        }
        throw new IllegalArgumentException("Unterminated string");
    }

    private static ParseResult readValue(String text, int start) {
        char c = text.charAt(start);
        if (c == '"') {
            return readString(text, start);
        }
        int index = start;
        StringBuilder builder = new StringBuilder();
        while (index < text.length()) {
            char current = text.charAt(index);
            if (current == ',' || current == '}' || Character.isWhitespace(current)) {
                break;
            }
            builder.append(current);
            index++;
        }
        String raw = builder.toString().trim();
        return new ParseResult(raw, index);
    }

    private static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private record ParseResult(String value, int nextIndex) {
    }
}
