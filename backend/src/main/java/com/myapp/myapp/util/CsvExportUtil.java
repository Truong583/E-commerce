package com.myapp.myapp.util;

import java.util.List;

public final class CsvExportUtil {

    private CsvExportUtil() {
    }

    public static String escapeText(String raw) {
        if (raw == null) {
            return "";
        }
        String sanitized = raw;
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                sanitized = "'" + sanitized;
            }
        }
        boolean needsQuotes = sanitized.indexOf(',') >= 0
                || sanitized.indexOf('"') >= 0
                || sanitized.indexOf('\n') >= 0
                || sanitized.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }

    public static String formatNumeric(Object number) {
        return number == null ? "0" : number.toString();
    }

    public static String joinRow(List<String> cells) {
        return String.join(",", cells);
    }
}

