package ai;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/** Small JSON codec for the Ollama HTTP boundary. No library installation is needed. */
final class Json {
    private final String source;
    private int cursor;

    private Json(String source) { this.source = source; }

    static Map<?, ?> object(String input) throws IOException {
        Json reader = new Json(input);
        Object value = reader.value();
        reader.spaces();
        if (reader.cursor != input.length() || !(value instanceof Map<?, ?> result)) {
            throw reader.invalid();
        }
        return result;
    }

    static String write(Object value) {
        if (value == null) return "null";
        if (value instanceof String string) return quote(string);
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?> map) {
            StringJoiner parts = new StringJoiner(",", "{", "}");
            map.forEach((key, item) -> parts.add(quote((String) key) + ":" + write(item)));
            return parts.toString();
        }
        if (value instanceof List<?> list) {
            StringJoiner parts = new StringJoiner(",", "[", "]");
            list.forEach(item -> parts.add(write(item)));
            return parts.toString();
        }
        throw new IllegalArgumentException("지원하지 않는 JSON 값");
    }

    private static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        return b.append('"').toString();
    }

    private void spaces() {
        while (cursor < source.length() && " \r\n\t".indexOf(source.charAt(cursor)) >= 0) cursor++;
    }

    private boolean take(char c) {
        spaces();
        if (cursor >= source.length() || source.charAt(cursor) != c) return false;
        cursor++;
        return true;
    }

    private IOException invalid() { return new IOException("Ollama의 JSON 응답을 읽지 못했습니다."); }

    private Object value() throws IOException {
        spaces();
        if (cursor >= source.length()) throw invalid();
        if (take('"')) return string();
        if (take('{')) {
            Map<String, Object> fields = new LinkedHashMap<>();
            if (take('}')) return fields;
            do {
                if (!take('"')) throw invalid();
                String key = string();
                if (!take(':')) throw invalid();
                fields.put(key, value());
            } while (take(','));
            if (!take('}')) throw invalid();
            return fields;
        }
        if (take('[')) {
            List<Object> items = new ArrayList<>();
            if (take(']')) return items;
            do { items.add(value()); } while (take(','));
            if (!take(']')) throw invalid();
            return items;
        }
        int start = cursor;
        while (cursor < source.length() && ",]} \r\n\t".indexOf(source.charAt(cursor)) < 0) cursor++;
        String token = source.substring(start, cursor);
        return switch (token) {
            case "null" -> null;
            case "true" -> true;
            case "false" -> false;
            default -> {
                try { yield new BigDecimal(token); }
                catch (NumberFormatException e) { throw invalid(); }
            }
        };
    }

    private String string() throws IOException {
        StringBuilder text = new StringBuilder();
        while (cursor < source.length()) {
            char c = source.charAt(cursor++);
            if (c == '"') return text.toString();
            if (c < 0x20) throw invalid();
            if (c != '\\') { text.append(c); continue; }
            if (cursor >= source.length()) throw invalid();
            char escape = source.charAt(cursor++);
            switch (escape) {
                case '"', '\\', '/' -> text.append(escape);
                case 'b' -> text.append('\b');
                case 'f' -> text.append('\f');
                case 'n' -> text.append('\n');
                case 'r' -> text.append('\r');
                case 't' -> text.append('\t');
                case 'u' -> {
                    if (cursor + 4 > source.length()) throw invalid();
                    try { text.append((char) Integer.parseInt(source.substring(cursor, cursor + 4), 16)); }
                    catch (NumberFormatException e) { throw invalid(); }
                    cursor += 4;
                }
                default -> throw invalid();
            }
        }
        throw invalid();
    }
}
