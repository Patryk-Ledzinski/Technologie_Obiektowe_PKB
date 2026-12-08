package pl.edu.agh.pkb.csv;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * RFC 4180-compliant CSV reader and writer supporting quoting, embedded commas,
 * escaped double quotes, and multi-line values using UTF-8 encoding.
 */
public final class CsvCodec {

    private CsvCodec() {
    }

    public static void writeCsv(Path file, List<String> header, List<List<String>> rows) {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(formatRow(header));
            writer.write("\n");
            for (List<String> row : rows) {
                writer.write(formatRow(row));
                writer.write("\n");
            }
        } catch (IOException e) {
            throw new CsvException("Failed to write CSV file: " + file, e);
        }
    }

    public static List<List<String>> readCsv(Path file, List<String> expectedHeader) {
        if (!Files.exists(file)) {
            throw new CsvException("Missing required CSV file: " + file);
        }

        List<List<String>> allRows = parseAllRows(file);
        if (allRows.isEmpty()) {
            throw new CsvException("CSV file is empty (missing header): " + file.getFileName());
        }

        List<String> actualHeader = new ArrayList<>(allRows.get(0));
        if (!actualHeader.isEmpty() && actualHeader.get(0).startsWith("\uFEFF")) {
            actualHeader.set(0, actualHeader.get(0).substring(1));
        }

        if (!actualHeader.equals(expectedHeader)) {
            throw new CsvException(
                    "Invalid CSV header in " + file.getFileName()
                            + ". Expected " + expectedHeader + " but got " + actualHeader);
        }

        List<List<String>> dataRows = new ArrayList<>();
        for (int i = 1; i < allRows.size(); i++) {
            List<String> row = allRows.get(i);
            if (row.size() == 1 && row.get(0).isEmpty()) {
                continue;
            }
            if (row.size() != expectedHeader.size()) {
                throw new CsvException(
                        "Invalid column count in " + file.getFileName()
                                + " at data row " + i
                                + ". Expected " + expectedHeader.size() + " but got " + row.size());
            }
            dataRows.add(row);
        }
        return dataRows;
    }

    public static String formatRow(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeField(fields.get(i)));
        }
        return sb.toString();
    }

    public static String escapeField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == ',' || c == '"' || c == '\n' || c == '\r') {
                needsQuotes = true;
                break;
            }
        }
        if (!needsQuotes) {
            return value;
        }
        StringBuilder sb = new StringBuilder(value.length() + 4);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"') {
                sb.append("\"\"");
            } else {
                sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static List<List<String>> parseAllRows(Path file) {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<String> currentRow = new ArrayList<>();
            StringBuilder currentField = new StringBuilder();
            boolean inQuotes = false;
            boolean fieldStarted = false;

            int ch;
            while ((ch = reader.read()) != -1) {
                char c = (char) ch;
                if (inQuotes) {
                    if (c == '"') {
                        reader.mark(1);
                        int next = reader.read();
                        if (next == '"') {
                            currentField.append('"');
                        } else {
                            inQuotes = false;
                            if (next != -1) {
                                reader.reset();
                            }
                        }
                    } else {
                        currentField.append(c);
                    }
                } else {
                    if (c == '"' && !fieldStarted) {
                        inQuotes = true;
                        fieldStarted = true;
                    } else if (c == ',') {
                        currentRow.add(currentField.toString());
                        currentField.setLength(0);
                        fieldStarted = false;
                    } else if (c == '\r') {
                        reader.mark(1);
                        int next = reader.read();
                        if (next != '\n' && next != -1) {
                            reader.reset();
                        }
                        currentRow.add(currentField.toString());
                        rows.add(currentRow);
                        currentRow = new ArrayList<>();
                        currentField.setLength(0);
                        fieldStarted = false;
                    } else if (c == '\n') {
                        currentRow.add(currentField.toString());
                        rows.add(currentRow);
                        currentRow = new ArrayList<>();
                        currentField.setLength(0);
                        fieldStarted = false;
                    } else {
                        currentField.append(c);
                        fieldStarted = true;
                    }
                }
            }

            if (inQuotes) {
                throw new CsvException("Unterminated quoted field in CSV file: " + file.getFileName());
            }

            if (fieldStarted || !currentRow.isEmpty()) {
                currentRow.add(currentField.toString());
                rows.add(currentRow);
            }
        } catch (IOException e) {
            throw new CsvException("Failed to read CSV file: " + file, e);
        }
        return rows;
    }
}
