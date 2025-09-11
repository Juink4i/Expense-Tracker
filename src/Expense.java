import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class Expense {
    private long amount;
    private String category;
    private LocalDate date;
    private String description;

    public Expense(long amount, String category, LocalDate date, String description) {
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    public long getAmount() {
        return this.amount;
    }

    public String getCategory() {
        return this.category;
    }

    public LocalDate getDate() {
        return this.date;
    }

    public String getDescription() {
        return this.description;
    }

    public long setAmount(long value) {
        return this.amount = value;
    }

    public String setCategory(String category) {
        return this.category = category;
    }

    public LocalDate setDate(LocalDate date) {
        return this.date = date;
    }

    public String setDescription(String desc) {
        return this.description = desc;
    }

    // region CSV serialization helpers
    private static final DateTimeFormatter CSV_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    public String toCsvLine() {
        // Escape commas by wrapping fields that can contain commas in quotes and
        // escaping quotes
        String safeDescription = escapeCsv(description);
        String safeCategory = escapeCsv(category);
        return amount + "," + safeCategory + "," + date.format(CSV_DATE_FORMATTER) + "," + safeDescription;
    }

    public static Expense fromCsvLine(String line) {
        // Minimal CSV parser for 4 columns: amount, category, date, description
        String[] parts = parseCsvLine(line, 4);
        long amount = Long.parseLong(parts[0]);
        String category = unescapeCsv(parts[1]);
        LocalDate date = LocalDate.parse(parts[2], CSV_DATE_FORMATTER);
        String description = unescapeCsv(parts[3]);
        return new Expense(amount, category, date, description);
    }

    private static String escapeCsv(String value) {
        if (value == null)
            return "";
        boolean needsQuoting = value.contains(",") || value.contains("\n") || value.contains("\"");
        String escaped = value.replace("\"", "\"\"");
        return needsQuoting ? "\"" + escaped + "\"" : escaped;
    }

    private static String unescapeCsv(String value) {
        if (value == null)
            return "";
        String trimmed = value.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            String inner = trimmed.substring(1, trimmed.length() - 1);
            return inner.replace("\"\"", "\"");
        }
        return trimmed;
    }

    private static String[] parseCsvLine(String line, int expectedParts) {
        StringBuilder current = new StringBuilder();
        java.util.List<String> parts = new java.util.ArrayList<>();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '\"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '\"') {
                        current.append('\"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == ',') {
                    parts.add(current.toString());
                    current.setLength(0);
                } else if (c == '\"') {
                    inQuotes = true;
                } else {
                    current.append(c);
                }
            }
        }
        parts.add(current.toString());
        if (parts.size() < expectedParts) {
            throw new IllegalArgumentException("Invalid CSV line: " + line);
        }
        return parts.toArray(new String[0]);
    }
    // endregion
}
