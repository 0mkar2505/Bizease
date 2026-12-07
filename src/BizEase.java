import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.swing.*;

public class BizEase {
    private static JFrame window;
    private static final Product products = new Product();
    private static final Report report = new Report();
    private static final String BACK = "Back to Main Menu";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> showWindow());
    }

    private static void showWindow() {
        window = new JFrame("BizEase");
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        window.setSize(756, 420);
        window.setMinimumSize(new Dimension(360, 420));
        showMainMenu();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private static void showMainMenu() {
        showMenu("BizEase", "Small Business Management", "Manage Products", "Record Sales", "Expenses", "Reports", "Exit");
    }

    private static void showMenu(String title, String subtitle, String... options) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(new Color(242, 242, 242));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 10, 8, 10));

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.setOpaque(false);
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 23f));
        header.add(heading);
        if (subtitle != null) {
            JLabel description = new JLabel(subtitle, SwingConstants.CENTER);
            description.setFont(description.getFont().deriveFont(Font.PLAIN, 13f));
            header.add(description);
        }
        panel.add(header, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 10));
        buttons.setOpaque(false);
        for (String option : options) {
            JButton button = new JButton(option);
            button.setFont(button.getFont().deriveFont(Font.PLAIN, 15f));
            button.setPreferredSize(new Dimension(0, 44));
            button.setBackground(new Color(227, 227, 227));
            button.setBorder(BorderFactory.createLineBorder(new Color(170, 170, 170)));
            button.addActionListener(event -> chooseAction(option));
            buttons.add(button);
        }
        JPanel menu = new JPanel(new BorderLayout());
        menu.setOpaque(false);
        menu.add(buttons, BorderLayout.NORTH);
        panel.add(menu, BorderLayout.CENTER);

        window.setContentPane(panel);
        window.revalidate();
        window.repaint();
    }

    private static void chooseAction(String choice) {
        try {
            switch (choice) {
                case "Manage Products":
                case "Back to Manage Products":
                    showMenu("Manage Products", null, "Add Product", "View All Products", "Update Product",
                            "Delete Product", "Search Product", BACK);
                    break;
                case "Record Sales":
                    showMenu(choice, null, "Record Sale", "View Sales History", BACK);
                    break;
                case "Expenses":
                    showMenu(choice, null, "Add Expense", "View All Expenses", "Delete Expense", BACK);
                    break;
                case "Reports":
                    showMenu(choice, null, "View Business Summary", "View Low Stock Products", "Export Business Report", BACK);
                    break;
                case BACK:
                    showMainMenu();
                    break;
                case "Exit":
                    window.dispose();
                    break;
                case "Add Product":
                    products.add();
                    break;
                case "View All Products":
                    products.view();
                    break;
                case "Update Product":
                    products.update();
                    break;
                case "Delete Product":
                    products.delete();
                    break;
                case "Search Product":
                    showMenu(choice, null, "Search by ID", "Search by Name", "Back to Manage Products");
                    break;
                case "Search by ID":
                    Integer id = askId("Product ID");
                    if (id != null) products.search(id);
                    break;
                case "Search by Name":
                    String name = ask("Enter all or part of the product name:");
                    if (name != null) products.search(requiredText(name, "Search text", 100));
                    break;
                case "Record Sale":
                    Sale.record();
                    break;
                case "View Sales History":
                    Sale.history();
                    break;
                case "Add Expense":
                    Expense.add();
                    break;
                case "View All Expenses":
                    Expense.view();
                    break;
                case "Delete Expense":
                    Expense.delete();
                    break;
                case "View Business Summary":
                    showRecords("Business Summary", report.summary(), "");
                    break;
                case "View Low Stock Products":
                    Report.lowStock();
                    break;
                case "Export Business Report":
                    report.export();
                    break;
            }
        } catch (IllegalArgumentException | Sale.InsufficientStockException e) {
            error(e.getMessage());
        } catch (SQLException e) {
            error(databaseError(e));
        }
    }

    static String ask(String prompt) { return JOptionPane.showInputDialog(window, prompt); }

    static Integer askId(String label) {
        String input = ask(label);
        if (input == null) return null;
        return wholeNumber(input, label, 1);
    }

    static boolean form(String title, Object... fields) {
        return JOptionPane.showConfirmDialog(window, fields, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static void deleteRecord(String recordName, String sql) throws SQLException {
        Integer id = askId(recordName + " ID");
        if (id == null) return;
        int answer = JOptionPane.showConfirmDialog(window, "Delete " + recordName + " #" + id + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException(recordName + " ID was not found.");
        }
        message(recordName + " deleted.");
    }

    static String requiredText(String input, String label, int maxLength) {
        String value = input.trim();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > maxLength) {
            throw new IllegalArgumentException(label + " must contain 1 to " + maxLength + " characters.");
        }
        return value;
    }

    static int wholeNumber(String input, String label, int minimum) {
        String message = label + " must be a whole number from " + minimum + " to " + Integer.MAX_VALUE + ".";
        int value;
        try {
            value = Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(message);
        }
        if (value < minimum) throw new IllegalArgumentException(message);
        return value;
    }

    static BigDecimal money(String input, String label, boolean positive) {
        String text = input.trim();
        if (!text.matches("[0-9]{1,8}(\\.[0-9]{1,2})?|\\.[0-9]{1,2}")) {
            throw new IllegalArgumentException(label + " must be between 0 and 99999999.99 with up to two decimal places.");
        }
        BigDecimal value = new BigDecimal(text).setScale(2);
        if (positive && value.signum() == 0) throw new IllegalArgumentException(label + " must be greater than zero.");
        return value;
    }

    static void showRecords(String title, CharSequence records, String emptyMessage) {
        if (records.length() == 0) {
            show(title, emptyMessage);
            return;
        }
        JTextArea area = new JTextArea(records.toString(), 12, 52);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);
        show(title, new JScrollPane(area));
    }

    static void show(String title, Object contents) {
        JOptionPane.showMessageDialog(window, contents, title, JOptionPane.INFORMATION_MESSAGE);
    }

    static void message(String text) { show("BizEase", text); }

    static void error(String text) { JOptionPane.showMessageDialog(window, text, "BizEase", JOptionPane.ERROR_MESSAGE); }

    static String databaseError(SQLException e) {
        if (e.getErrorCode() == 1451) {
            return "This product has recorded sales and cannot be deleted.";
        }
        return e.getMessage();
    }
}

class Report {
    private boolean exporting;

    static void lowStock() throws SQLException {
        Product.showProducts("Low Stock Products", "SELECT * FROM products WHERE quantity < 5 ORDER BY quantity, product_id", null);
    }

    String summary() throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM products) AS product_count,"
                + " (SELECT COALESCE(SUM(quantity), 0) FROM products) AS stock,"
                + " (SELECT COALESCE(SUM(amount), 0) FROM expenses) AS expenses,"
                + " COUNT(*) AS sale_count, COALESCE(SUM(total_amount), 0) AS revenue,"
                + " COALESCE(SUM(total_cost), 0) AS cost FROM sales";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            BigDecimal revenue = rs.getBigDecimal("revenue").setScale(2);
            BigDecimal cost = rs.getBigDecimal("cost").setScale(2);
            BigDecimal expenses = rs.getBigDecimal("expenses").setScale(2);
            BigDecimal grossProfit = revenue.subtract(cost);
            BigDecimal netProfit = grossProfit.subtract(expenses);
            return "BizEase Business Summary\n\nTotal number of products: " + rs.getLong("product_count")
                    + "\nTotal available stock: " + rs.getLong("stock")
                    + "\nTotal sales transactions: " + rs.getLong("sale_count")
                    + "\nTotal sales revenue: " + revenue + "\nTotal cost of goods sold: " + cost
                    + "\nGross profit: " + grossProfit + "\nTotal business expenses: " + expenses
                    + "\nEstimated net profit: " + netProfit + "\n";
        }
    }

    void export() {
        if (exporting) {
            BizEase.message("A report export is already in progress.");
            return;
        }
        exporting = true;
        Thread worker = new Thread(() -> {
            File file = new File("BusinessReport.txt");
            try {
                String report = summary();
                try (FileWriter fw = new FileWriter(file)) {
                    fw.write(report);
                }
                finishExport("Report saved to " + file.getAbsolutePath(), false);
            } catch (SQLException e) {
                finishExport(BizEase.databaseError(e), true);
            } catch (IOException e) {
                finishExport("Could not write BusinessReport.txt. Check that the project folder is writable.", true);
            }
        }, "BizEase Report Export");
        worker.start();
    }

    private void finishExport(String text, boolean failed) {
        SwingUtilities.invokeLater(() -> {
            exporting = false;
            if (failed) BizEase.error(text);
            else BizEase.message(text);
        });
    }
}
