import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExpenseTracker {
    private static ArrayList<Expense> listOfExpenses;
    private final File storageFile;

    // constructor for expense-tracker
    public ExpenseTracker(int initialCapacity, String storagePath) {
        listOfExpenses = new ArrayList<Expense>();
        this.storageFile = new File(storagePath);
    }

    public int getEntries() {
        return listOfExpenses.size();
    }

    // method1: add expense to the arraylist
    public void addToExpenses(Expense expense) {
        listOfExpenses.add(expense);
    }

    // method 2: remove expense from arraylist
    public void removeFromExpenses(Expense expense) {
        listOfExpenses.remove(expense);
    }

    // method3 = calc total expenditure
    public long totalExpenditure() {
        long sum = 0;
        for (Expense expense : listOfExpenses) {
            sum += expense.getAmount();
        }
        return sum;
    }

    // method 4: sort by category
    public ArrayList<Expense> sortByCategory(String Category) {
        ArrayList<Expense> categorisedExpense = new ArrayList<>();
        for (Expense expense : listOfExpenses) {
            if (expense.getCategory().equalsIgnoreCase(Category)) {
                categorisedExpense.add(expense);
            }
        }
        categorisedExpense.sort(Comparator.comparing(Expense::getDate));
        return categorisedExpense;
    }

    // method 5: Display all expenses
    public ArrayList<Expense> getAllExpenses() {
        return listOfExpenses;
    }

    // region persistence
    public void loadFromDisk() throws IOException {
        if (!storageFile.exists()) {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            storageFile.createNewFile();
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(storageFile))) {
            String line;
            listOfExpenses.clear();
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#"))
                    continue;
                try {
                    Expense expense = Expense.fromCsvLine(line);
                    listOfExpenses.add(expense);
                } catch (Exception e) {
                    // skip malformed lines
                }
            }
        }
    }

    public void saveToDisk() throws IOException {
        File parent = storageFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(storageFile))) {
            writer.write("# amount,category,date,description\n");
            for (Expense expense : listOfExpenses) {
                writer.write(expense.toCsvLine());
                writer.newLine();
            }
        }
    }
    // endregion

    // region analytics
    public Map<YearMonth, Long> monthlyTotals() {
        Map<YearMonth, Long> totals = new HashMap<>();
        for (Expense e : listOfExpenses) {
            YearMonth ym = YearMonth.from(e.getDate());
            totals.put(ym, totals.getOrDefault(ym, 0L) + e.getAmount());
        }
        return totals;
    }

    public Map<String, Long> totalsByCategoryForMonth(YearMonth month) {
        Map<String, Long> totals = new HashMap<>();
        for (Expense e : listOfExpenses) {
            if (YearMonth.from(e.getDate()).equals(month)) {
                String key = e.getCategory();
                totals.put(key, totals.getOrDefault(key, 0L) + e.getAmount());
            }
        }
        return totals;
    }

    public List<Expense> expensesForMonth(YearMonth month) {
        List<Expense> result = new ArrayList<>();
        for (Expense e : listOfExpenses) {
            if (YearMonth.from(e.getDate()).equals(month)) {
                result.add(e);
            }
        }
        result.sort(Comparator.comparing(Expense::getDate));
        return result;
    }
    // endregion
}
