
//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final String STORAGE_PATH = "data/expenses.csv";

    public static void main(String[] args) {
        ExpenseTracker tracker = new ExpenseTracker(100, STORAGE_PATH);
        try {
            tracker.loadFromDisk();
        } catch (IOException e) {
            System.out.println("Failed to load existing data: " + e.getMessage());
        }

        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\nExpense Tracker - Choose an option:");
            System.out.println("1) Add expense");
            System.out.println("2) List all expenses");
            System.out.println("3) Monthly totals");
            System.out.println("4) Monthly category breakdown");
            System.out.println("5) Save");
            System.out.println("6) Exit");
            System.out.print("Selection: ");
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    addExpense(scanner, tracker);
                    break;
                case "2":
                    listAll(tracker);
                    break;
                case "3":
                    showMonthlyTotals(tracker);
                    break;
                case "4":
                    showMonthlyCategoryBreakdown(scanner, tracker);
                    break;
                case "5":
                    try {
                        tracker.saveToDisk();
                        System.out.println("Saved.");
                    } catch (IOException e) {
                        System.out.println("Save failed: " + e.getMessage());
                    }
                    break;
                case "6":
                    try {
                        tracker.saveToDisk();
                        System.out.println("Saved. Bye!");
                    } catch (IOException e) {
                        System.out.println("Save failed: " + e.getMessage());
                    }
                    running = false;
                    break;
                default:
                    System.out.println("Invalid selection.");
            }
        }
    }

    private static void addExpense(Scanner scanner, ExpenseTracker tracker) {
        try {
            System.out.print("Amount (in cents or smallest unit): ");
            long amount = Long.parseLong(scanner.nextLine().trim());
            System.out.print("Category (e.g., Transport, Food): ");
            String category = scanner.nextLine().trim();
            System.out.print("Date (YYYY-MM-DD, empty for today): ");
            String dateStr = scanner.nextLine().trim();
            LocalDate date = dateStr.isEmpty() ? LocalDate.now() : LocalDate.parse(dateStr);
            System.out.print("Description: ");
            String description = scanner.nextLine();
            tracker.addToExpenses(new Expense(amount, category, date, description));
            System.out.println("Added.");
        } catch (Exception e) {
            System.out.println("Failed to add expense: " + e.getMessage());
        }
    }

    private static void listAll(ExpenseTracker tracker) {
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        long total = 0;
        for (Expense e : tracker.getAllExpenses()) {
            total += e.getAmount();
            System.out.println(e.getDate().format(fmt) + " | " + e.getCategory() + " | " + e.getAmount() + " | "
                    + e.getDescription());
        }
        System.out.println("Total: " + total);
    }

    private static void showMonthlyTotals(ExpenseTracker tracker) {
        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        YearMonth[] months = totals.keySet().toArray(new YearMonth[0]);
        java.util.Arrays.sort(months);
        for (YearMonth ym : months) {
            long value = totals.get(ym);
            System.out.println(ym + " | " + value);
            System.out.println(renderBar(value));
        }
    }

    private static void showMonthlyCategoryBreakdown(Scanner scanner, ExpenseTracker tracker) {
        try {
            System.out.print("Enter month (YYYY-MM): ");
            YearMonth ym = YearMonth.parse(scanner.nextLine().trim());
            Map<String, Long> byCat = tracker.totalsByCategoryForMonth(ym);
            String[] cats = byCat.keySet().toArray(new String[0]);
            java.util.Arrays.sort(cats);
            for (String c : cats) {
                long value = byCat.get(c);
                System.out.println(c + " | " + value);
                System.out.println(renderBar(value));
            }
        } catch (Exception e) {
            System.out.println("Invalid month.");
        }
    }

    private static String renderBar(long value) {
        int blocks = (int) Math.max(1, Math.min(60, value == 0 ? 0 : ((value + 99) / 100))); // 1 block per 100 units
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < blocks; i++)
            sb.append('#');
        return sb.toString();
    }
}