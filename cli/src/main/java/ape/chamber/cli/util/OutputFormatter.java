package ape.chamber.cli.util;

import ape.chamber.util.JsonUtil;

import java.util.List;

public final class OutputFormatter {

    private OutputFormatter() {}

    public static void printTable(List<String[]> rows, String... headers) {
        int cols = headers.length;
        int[] widths = new int[cols];

        for (int i = 0; i < cols; i++) {
            widths[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < cols && i < row.length; i++) {
                String val = row[i] != null ? row[i] : "";
                widths[i] = Math.max(widths[i], val.length());
            }
        }

        StringBuilder separator = new StringBuilder("+");
        for (int w : widths) {
            separator.append("-".repeat(w + 2)).append("+");
        }
        String sep = separator.toString();

        System.out.println(sep);
        StringBuilder headerLine = new StringBuilder("|");
        for (int i = 0; i < cols; i++) {
            headerLine.append(" ").append(pad(headers[i], widths[i])).append(" |");
        }
        System.out.println(headerLine);
        System.out.println(sep);

        for (String[] row : rows) {
            StringBuilder line = new StringBuilder("|");
            for (int i = 0; i < cols; i++) {
                String val = (i < row.length && row[i] != null) ? row[i] : "";
                line.append(" ").append(pad(val, widths[i])).append(" |");
            }
            System.out.println(line);
        }
        System.out.println(sep);
    }

    public static void printJson(Object obj) {
        System.out.println(JsonUtil.toJson(obj));
    }

    public static void printPlain(String text) {
        System.out.println(text);
    }

    private static String pad(String value, int width) {
        if (value.length() >= width) {
            return value;
        }
        return value + " ".repeat(width - value.length());
    }
}
