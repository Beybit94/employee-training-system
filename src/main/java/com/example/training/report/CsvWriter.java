package com.example.training.report;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** CSV для Excel: разделитель «;», UTF-8 с BOM, кавычки по необходимости. */
public final class CsvWriter {

    private static final String BOM = "﻿";

    private CsvWriter() {
    }

    public static byte[] write(List<String> header, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder(BOM);
        appendRow(sb, header.stream().map(h -> (Object) h).toList());
        rows.forEach(r -> appendRow(sb, r));
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder sb, List<Object> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(escape(values.get(i)));
        }
        sb.append("\r\n");
    }

    static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();
        // Защита от CSV-инъекций формул в Excel.
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        if (s.contains(";") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
