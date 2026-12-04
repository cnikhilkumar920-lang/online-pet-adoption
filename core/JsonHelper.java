package core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JsonHelper {

    private JsonHelper() {}

    public static String escape(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String petToJson(Pet p) {
        return "{\"id\":" + p.getId()
                + ",\"name\":\"" + escape(p.getName()) + "\""
                + ",\"species\":\"" + escape(p.getType()) + "\""
                + ",\"status\":\"" + escape(p.getStatus()) + "\""
                + ",\"applicantEmail\":\"" + escape(p.getApplicantEmail()) + "\"}";
    }

    public static String petsToJson(List<Pet> pets) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pets.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(petToJson(pets.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }

    public static String userToJson(User u) {
        if (u == null) return "null";
        return "{\"name\":\"" + escape(u.getName()) + "\""
                + ",\"email\":\"" + escape(u.getEmail()) + "\""
                + ",\"role\":\"" + escape(u.getRole()) + "\"}";
    }

    public static String stringsToJson(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(escape(items.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

    public static String messageJson(boolean success, String message) {
        return "{\"success\":" + success + ",\"message\":\"" + escape(message) + "\"}";
    }

    public static Map<String, String> parsePayload(String body) {
        Map<String, String> map = new HashMap<>();
        if (body == null || body.trim().isEmpty()) return map;
        String trimmed = body.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            String inner = trimmed.substring(1, trimmed.length() - 1).trim();
            if (inner.isEmpty()) return map;
            int i = 0;
            while (i < inner.length()) {
                while (i < inner.length() && (Character.isWhitespace(inner.charAt(i)) || inner.charAt(i) == ',')) i++;
                if (i >= inner.length()) break;
                String key = readJsonToken(inner, i);
                i = advanceAfterToken(inner, i);
                while (i < inner.length() && (Character.isWhitespace(inner.charAt(i)) || inner.charAt(i) == ':')) i++;
                String val = readJsonToken(inner, i);
                i = advanceAfterToken(inner, i);
                if (!key.isEmpty()) map.put(key, val);
            }
        } else {
            for (String pair : trimmed.split("&")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    map.put(urlDecode(pair.substring(0, eq)), urlDecode(pair.substring(eq + 1)));
                }
            }
        }
        return map;
    }

    private static String readJsonToken(String s, int start) {
        if (start >= s.length()) return "";
        if (s.charAt(start) == '"') {
            StringBuilder sb = new StringBuilder();
            int i = start + 1;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == '\\' && i + 1 < s.length()) {
                    char next = s.charAt(i + 1);
                    switch (next) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        default: sb.append(next);
                    }
                    i += 2;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                    i++;
                }
            }
            return sb.toString();
        } else {
            int end = start;
            while (end < s.length() && s.charAt(end) != ',' && s.charAt(end) != '}') end++;
            return s.substring(start, end).trim();
        }
    }

    private static int advanceAfterToken(String s, int start) {
        if (start >= s.length()) return start;
        if (s.charAt(start) == '"') {
            int i = start + 1;
            while (i < s.length()) {
                if (s.charAt(i) == '\\') i += 2;
                else if (s.charAt(i) == '"') return i + 1;
                else i++;
            }
            return s.length();
        } else {
            int i = start;
            while (i < s.length() && s.charAt(i) != ',' && s.charAt(i) != ':' && s.charAt(i) != '}') i++;
            return i;
        }
    }

    public static String urlDecode(String s) {
        try { return java.net.URLDecoder.decode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }
}
