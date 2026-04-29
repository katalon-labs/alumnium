package ai.alumnium.client;

import java.util.ArrayList;
import java.util.List;

/**
 * Mirror of {@code typecasting.py:loosely_typecast}. Coerces server-returned strings into
 * Java primitives where possible. Returns one of: {@code null}, {@link Integer}, {@link
 * Double}, {@link Boolean}, {@link String}, or {@code List} thereof.
 */
public final class Typecasting {

    private Typecasting() {}

    public static Object looselyTypecast(Object value) {
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            for (Object item : list) {
                out.add(looselyTypecast(item));
            }
            return out;
        }
        if (!(value instanceof String s)) {
            return value;
        }
        String trimmed = s.strip();

        if (trimmed.equalsIgnoreCase("NOOP")) {
            return null;
        }
        if (isAllDigits(trimmed)) {
            return Integer.valueOf(trimmed);
        }
        if (isFloat(trimmed)) {
            return Double.valueOf(trimmed);
        }
        if (trimmed.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (trimmed.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        return stripQuotesAndWhitespace(trimmed);
    }

    private static boolean isAllDigits(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    private static boolean isFloat(String s) {
        // Matches Python's `value.replace(".", "", 1).isdigit()` — at most one dot.
        int dot = s.indexOf('.');
        if (dot < 0) return false;
        if (s.indexOf('.', dot + 1) >= 0) return false;
        String stripped = s.substring(0, dot) + s.substring(dot + 1);
        return isAllDigits(stripped);
    }

    private static String stripQuotesAndWhitespace(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && isStripChar(s.charAt(start))) start++;
        while (end > start && isStripChar(s.charAt(end - 1))) end--;
        return s.substring(start, end);
    }

    private static boolean isStripChar(char c) {
        // Python's `whitespace + '\'"'`
        return Character.isWhitespace(c) || c == '\'' || c == '"';
    }
}
