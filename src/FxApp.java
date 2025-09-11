import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Currency;
import java.util.Locale;
import java.text.NumberFormat;

public class FxApp extends Application {
    private static final String STORAGE_PATH = "data/expenses.csv";

    private ExpenseTracker tracker;
    private ObservableList<Expense> expensesObservable;
    private TableView<Expense> tableView;
    private BarChart<String, Number> monthlyBarChart;
    private PieChart categoryPieChart;
    private ComboBox<String> monthSelector;
    private ComboBox<String> categoryComboBox;
    private ComboBox<String> tableMonthFilter;
    private NumberFormat currencyFormatter;

    @Override
    public void start(Stage stage) {
        tracker = new ExpenseTracker(100, STORAGE_PATH);
        try {
            tracker.loadFromDisk();
        } catch (IOException e) {
            showError("Failed to load data: " + e.getMessage());
        }

        // Initialize currency formatter
        currencyFormatter = NumberFormat.getCurrencyInstance(Locale.getDefault());

        expensesObservable = FXCollections.observableArrayList(tracker.getAllExpenses());

        TabPane tabPane = new TabPane();
        Tab expensesTab = new Tab("Expenses", createExpensesPane());
        expensesTab.setClosable(false);
        Tab chartsTab = new Tab("Monthly Chart", createChartsPane());
        chartsTab.setClosable(false);
        Tab categoryTab = new Tab("Category Breakdown", createCategoryPane());
        categoryTab.setClosable(false);
        tabPane.getTabs().addAll(expensesTab, chartsTab, categoryTab);

        BorderPane root = new BorderPane(tabPane);
        Scene scene = new Scene(root, 900, 600);
        stage.setTitle("Expense Tracker");
        stage.setScene(scene);
        stage.setOnCloseRequest(evt -> {
            try {
                tracker.saveToDisk();
            } catch (IOException e) {
                showError("Failed to save: " + e.getMessage());
            }
            Platform.exit();
        });
        stage.show();
        refreshCharts();
        populateMonthSelector();
        refreshCategoryChart();
    }

    private BorderPane createExpensesPane() {
        tableView = new TableView<>(expensesObservable);
        TableColumn<Expense, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().getDate().format(DateTimeFormatter.ISO_LOCAL_DATE)));
        dateCol.setPrefWidth(120);

        TableColumn<Expense, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(new PropertyValueFactory<>("category"));
        categoryCol.setPrefWidth(160);

        TableColumn<Expense, Long> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("amount"));
        amountCol.setCellFactory(column -> new TableCell<Expense, Long>() {
            @Override
            protected void updateItem(Long amount, boolean empty) {
                super.updateItem(amount, empty);
                if (empty || amount == null) {
                    setText(null);
                } else {
                    setText(currencyFormatter.format(amount / 100.0));
                }
            }
        });
        amountCol.setPrefWidth(120);

        TableColumn<Expense, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(new PropertyValueFactory<>("description"));
        descCol.setPrefWidth(450);

        tableView.getColumns().addAll(dateCol, categoryCol, amountCol, descCol);

        // Add monthly filter for table
        HBox tableFilterBox = new HBox(10, new Label("Filter by month:"), createTableMonthFilter());
        tableFilterBox.setPadding(new Insets(5, 10, 5, 10));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.setPadding(new Insets(10));

        DatePicker datePicker = new DatePicker(LocalDate.now());
        categoryComboBox = createCategoryComboBox();
        TextField amountField = new TextField();
        TextField descField = new TextField();

        form.add(new Label("Date"), 0, 0);
        form.add(datePicker, 1, 0);
        form.add(new Label("Category"), 0, 1);
        form.add(categoryComboBox, 1, 1);
        form.add(new Label("Amount"), 0, 2);
        form.add(amountField, 1, 2);
        form.add(new Label("Description"), 0, 3);
        form.add(descField, 1, 3);

        Button addBtn = new Button("Add");
        Button deleteBtn = new Button("Delete Selected");
        Button saveBtn = new Button("Save");

        addBtn.setOnAction(e -> {
            try {
                long amount = Long.parseLong(amountField.getText().trim());
                String category = categoryComboBox.getValue();
                if (category == null || category.trim().isEmpty()) {
                    showError("Please select a category");
                    return;
                }
                LocalDate date = datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue();
                String desc = descField.getText();
                Expense expense = new Expense(amount, category, date, desc);
                expensesObservable.add(expense);
                tracker.addToExpenses(expense);
                clearForm(amountField, descField);
                refreshCharts();
                populateMonthSelector();
                refreshCategoryChart();
                refreshTableFilter();
            } catch (Exception ex) {
                showError("Invalid input: " + ex.getMessage());
            }
        });

        deleteBtn.setOnAction(e -> {
            Expense selected = tableView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                expensesObservable.remove(selected);
                tracker.removeFromExpenses(selected);
                refreshCharts();
                populateMonthSelector();
                refreshCategoryChart();
                refreshTableFilter();
            }
        });

        saveBtn.setOnAction(e -> {
            try {
                tracker.saveToDisk();
                showInfo("Saved.");
            } catch (IOException ex) {
                showError("Failed to save: " + ex.getMessage());
            }
        });

        HBox buttons = new HBox(10, addBtn, deleteBtn, saveBtn);
        buttons.setPadding(new Insets(10));

        BorderPane pane = new BorderPane();
        pane.setTop(tableFilterBox);
        pane.setCenter(tableView);
        BorderPane bottom = new BorderPane();
        bottom.setLeft(form);
        bottom.setRight(buttons);
        pane.setBottom(bottom);
        return pane;
    }

    private BorderPane createChartsPane() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Month");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Amount");
        monthlyBarChart = new BarChart<>(xAxis, yAxis);
        monthlyBarChart.setLegendVisible(false);
        monthlyBarChart.setAnimated(false);
        BorderPane pane = new BorderPane(monthlyBarChart);
        pane.setPadding(new Insets(10));
        return pane;
    }

    private void refreshCharts() {
        if (monthlyBarChart == null)
            return;
        monthlyBarChart.getData().clear();
        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        YearMonth[] months = totals.keySet().toArray(new YearMonth[0]);
        java.util.Arrays.sort(months);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (YearMonth ym : months) {
            String monthLabel = formatMonthLabel(ym);
            series.getData().add(new XYChart.Data<>(monthLabel, totals.get(ym)));
        }
        monthlyBarChart.getData().add(series);
    }
    
    private String formatMonthLabel(YearMonth yearMonth) {
        String[] monthNames = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                              "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        int monthValue = yearMonth.getMonthValue();
        int year = yearMonth.getYear();
        int currentYear = LocalDate.now().getYear();
        
        if (year == currentYear) {
            return monthNames[monthValue - 1];
        } else {
            return monthNames[monthValue - 1] + " " + year;
        }
    }

    private BorderPane createCategoryPane() {
        categoryPieChart = new PieChart();
        categoryPieChart.setLegendVisible(true);
        categoryPieChart.setLabelsVisible(true);

        monthSelector = new ComboBox<>();
        monthSelector.setPromptText("Select month (YYYY-MM)");
        monthSelector.valueProperty().addListener((obs, o, n) -> refreshCategoryChart());

        HBox top = new HBox(10, new Label("Month:"), monthSelector);
        top.setPadding(new Insets(10));

        BorderPane pane = new BorderPane();
        pane.setTop(top);
        pane.setCenter(categoryPieChart);
        pane.setPadding(new Insets(10));
        return pane;
    }

    private void populateMonthSelector() {
        if (monthSelector == null)
            return;
        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        YearMonth[] months = totals.keySet().toArray(new YearMonth[0]);
        java.util.Arrays.sort(months);
        monthSelector.getItems().clear();
        for (YearMonth ym : months) {
            String monthLabel = formatMonthLabel(ym);
            monthSelector.getItems().add(monthLabel);
        }
        if (!monthSelector.getItems().isEmpty()) {
            monthSelector.getSelectionModel().selectLast();
        }
    }

    private void refreshCategoryChart() {
        if (categoryPieChart == null)
            return;
        String selected = monthSelector == null ? null : monthSelector.getValue();
        if (selected == null || selected.isEmpty()) {
            categoryPieChart.setData(FXCollections.observableArrayList());
            return;
        }
        
        // Find the YearMonth that matches the selected label
        YearMonth selectedYearMonth = findYearMonthByLabel(selected);
        if (selectedYearMonth == null) {
            categoryPieChart.setData(FXCollections.observableArrayList());
            return;
        }
        
        Map<String, Long> byCat = tracker.totalsByCategoryForMonth(selectedYearMonth);
        ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        String[] cats = byCat.keySet().toArray(new String[0]);
        java.util.Arrays.sort(cats);
        for (String c : cats) {
            data.add(new PieChart.Data(c, byCat.get(c)));
        }
        categoryPieChart.setData(data);
    }
    
    private YearMonth findYearMonthByLabel(String monthLabel) {
        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        for (YearMonth ym : totals.keySet()) {
            if (formatMonthLabel(ym).equals(monthLabel)) {
                return ym;
            }
        }
        return null;
    }

    private ComboBox<String> createCategoryComboBox() {
        ComboBox<String> comboBox = new ComboBox<>();
        comboBox.setEditable(true);
        comboBox.setPromptText("Select or enter category");

        // Common categories
        String[] commonCategories = { "Food", "Transport", "Bills", "Transfer", "Entertainment", "Shopping",
                "Healthcare", "Education", "Other" };
        comboBox.getItems().addAll(commonCategories);

        // Add custom category option
        comboBox.getItems().add("+ Add New Category");

        // Handle custom category addition
        comboBox.setOnAction(e -> {
            String selected = comboBox.getValue();
            if ("+ Add New Category".equals(selected)) {
                TextInputDialog dialog = new TextInputDialog();
                dialog.setTitle("Add New Category");
                dialog.setHeaderText("Enter new category name:");
                dialog.setContentText("Category:");

                dialog.showAndWait().ifPresent(newCategory -> {
                    if (newCategory != null && !newCategory.trim().isEmpty()) {
                        String trimmed = newCategory.trim();
                        if (!comboBox.getItems().contains(trimmed)) {
                            comboBox.getItems().add(comboBox.getItems().size() - 1, trimmed);
                            comboBox.setValue(trimmed);
                        }
                    }
                });
            }
        });

        return comboBox;
    }

    private ComboBox<String> createTableMonthFilter() {
        tableMonthFilter = new ComboBox<>();
        tableMonthFilter.setPromptText("All months");
        tableMonthFilter.getItems().add("All months");

        // Populate with available months
        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        YearMonth[] months = totals.keySet().toArray(new YearMonth[0]);
        java.util.Arrays.sort(months);
        for (YearMonth ym : months) {
            tableMonthFilter.getItems().add(ym.toString());
        }

        // Filter table when selection changes
        tableMonthFilter.valueProperty().addListener((obs, oldV, newV) -> {
            if (newV == null || "All months".equals(newV)) {
                tableView.setItems(expensesObservable);
            } else {
                YearMonth selectedMonth = YearMonth.parse(newV);
                ObservableList<Expense> filtered = FXCollections.observableArrayList();
                for (Expense expense : expensesObservable) {
                    if (YearMonth.from(expense.getDate()).equals(selectedMonth)) {
                        filtered.add(expense);
                    }
                }
                tableView.setItems(filtered);
            }
        });

        return tableMonthFilter;
    }

    private void refreshTableFilter() {
        if (tableMonthFilter == null)
            return;

        // Refresh available months
        tableMonthFilter.getItems().clear();
        tableMonthFilter.getItems().add("All months");

        Map<YearMonth, Long> totals = tracker.monthlyTotals();
        YearMonth[] months = totals.keySet().toArray(new YearMonth[0]);
        java.util.Arrays.sort(months);
        for (YearMonth ym : months) {
            tableMonthFilter.getItems().add(ym.toString());
        }

        // Reapply current filter
        String currentSelection = tableMonthFilter.getValue();
        if (currentSelection != null && !"All months".equals(currentSelection)) {
            tableMonthFilter.setValue(currentSelection);
        }
    }

    private void clearForm(TextField amountField, TextField descField) {
        amountField.clear();
        descField.clear();
        categoryComboBox.setValue(null);
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
