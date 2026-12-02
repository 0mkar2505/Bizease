import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

interface CRUDOperations {
    void add() throws SQLException;
    void view() throws SQLException;
    void update() throws SQLException;
    void delete() throws SQLException;
}

class DBConnection {
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/bizease_db",
                    "root", "");
            return con;
        } catch (ClassNotFoundException e) {
            throw new SQLException("Add MySQL Connector/J to the classpath.", "08001", e);
        } catch (SQLException e) {
            String message = "Could not connect to the database. Check XAMPP and the DBConnection settings.";
            if (e.getErrorCode() == 1049) {
                message = "The database is missing. Import database.sql in phpMyAdmin.";
            }
            throw new SQLException(message, "08001", e);
        }
    }
}

class Product implements CRUDOperations {
    private final int id;
    private final String name;
    private final BigDecimal costPrice;
    private final BigDecimal sellingPrice;
    private int quantity;

    Product() {
        this(0, "", BigDecimal.ZERO, BigDecimal.ZERO, 0);
    }

    private Product(int id, String name, BigDecimal costPrice, BigDecimal sellingPrice, int quantity) {
        this.id = id;
        this.name = name;
        this.costPrice = costPrice;
        this.sellingPrice = sellingPrice;
        setQuantity(quantity);
    }

    String getName() { return name; }
    BigDecimal getCostPrice() { return costPrice; }
    BigDecimal getSellingPrice() { return sellingPrice; }
    int getQuantity() { return quantity; }

    void setQuantity(int quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Stock cannot be negative.");
        this.quantity = quantity;
    }

    @Override
    public void add() throws SQLException {
        Product product = readForm("Add Product");
        if (product == null) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO products (product_name, cost_price, selling_price, quantity) VALUES (?, ?, ?, ?)")) {
            product.setFields(ps);
            ps.executeUpdate();
        }
        BizEase.message("Product added.");
    }

    @Override
    public void view() throws SQLException {
        showProducts("All Products", "SELECT * FROM products ORDER BY product_id", null);
    }

    @Override
    public void update() throws SQLException {
        Integer productId = BizEase.askId("Product ID");
        if (productId == null) return;
        Product product = find(productId).readForm("Update Product");
        if (product == null) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE products SET product_name = ?, cost_price = ?, selling_price = ?, quantity = ? WHERE product_id = ?")) {
            product.setFields(ps);
            ps.setInt(5, productId);
            if (ps.executeUpdate() == 0) {
                throw new IllegalArgumentException("Product ID was not found.");
            }
        }
        BizEase.message("Product updated.");
    }

    @Override
    public void delete() throws SQLException {
        try {
            BizEase.deleteRecord("Product", "DELETE FROM products WHERE product_id = ?");
        } catch (SQLException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("This product has recorded sales and cannot be deleted.");
            }
            throw e;
        }
    }

    void search(int id) throws SQLException {
        showProducts("Product Search", "SELECT * FROM products WHERE product_id = ?", id);
    }

    void search(String name) throws SQLException {
        String sql = "SELECT * FROM products WHERE LOCATE(?, product_name) > 0 ORDER BY product_name, product_id";
        showProducts("Product Search", sql, name);
    }

    static void showProducts(String title, String sql, Object parameter) throws SQLException {
        String[] columns = {"ID", "Product", "Cost price", "Selling price", "Stock"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter != null) ps.setObject(1, parameter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product product = fromRow(rs);
                    model.addRow(new Object[]{product.id, product.name, product.costPrice, product.sellingPrice, product.quantity});
                }
            }
        }
        if (model.getRowCount() == 0) {
            BizEase.show(title, "No products found.");
            return;
        }
        JTable table = new JTable(model);
        table.setDefaultEditor(Object.class, null);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.setPreferredScrollableViewportSize(new Dimension(640, 240));
        BizEase.show(title, new JScrollPane(table));
    }

    static Product find(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return find(con, id, false);
        }
    }

    static Product find(Connection con, int id, boolean lockRow) throws SQLException {
        String sql = "SELECT * FROM products WHERE product_id = ?";
        if (lockRow) sql += " FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return fromRow(rs);
                throw new IllegalArgumentException("Product ID was not found.");
            }
        }
    }

    private static Product fromRow(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("product_id"), rs.getString("product_name"), rs.getBigDecimal("cost_price"),
                rs.getBigDecimal("selling_price"), rs.getInt("quantity"));
    }

    private Product readForm(String title) {
        JTextField nameField = new JTextField(name, 18);
        JTextField costField = new JTextField(costPrice.toPlainString());
        JTextField priceField = new JTextField(sellingPrice.toPlainString());
        JTextField stockField = new JTextField(String.valueOf(quantity));
        if (!BizEase.form(title, "Product name", nameField, "Cost price", costField,
                "Selling price", priceField, "Stock quantity", stockField)) return null;
        return new Product(id, BizEase.requiredText(nameField.getText(), "Product name", 100),
                BizEase.money(costField.getText(), "Cost price", false),
                BizEase.money(priceField.getText(), "Selling price", false),
                BizEase.wholeNumber(stockField.getText(), "Stock quantity", 0));
    }

    private void setFields(PreparedStatement ps) throws SQLException {
        ps.setString(1, name);
        ps.setBigDecimal(2, costPrice);
        ps.setBigDecimal(3, sellingPrice);
        ps.setInt(4, quantity);
    }
}

abstract class Transaction {
    private final int id;
    private final BigDecimal amount;
    private final Date date;

    Transaction(int id, BigDecimal amount, Date date) {
        this.id = id;
        this.amount = amount;
        this.date = date;
    }

    int getId() { return id; }
    BigDecimal getAmount() { return amount; }
    Date getDate() { return date; }

    public abstract String displayDetails();
}

class Sale extends Transaction {
    private static final BigDecimal MAX_TOTAL = new BigDecimal("9999999999.99");
    private final int productId;
    private final int quantity;
    private final BigDecimal totalCost;

    Sale(int id, BigDecimal amount, Date date, int productId, int quantity, BigDecimal totalCost) {
        super(id, amount, date);
        this.productId = productId;
        this.quantity = quantity;
        this.totalCost = totalCost;
    }

    static void record() throws SQLException, InsufficientStockException {
        Integer id = BizEase.askId("Product ID");
        if (id == null) return;
        Product product = Product.find(id);
        String input = BizEase.ask(product.getName() + "\nAvailable stock: " + product.getQuantity()
                + "\nSelling price: " + product.getSellingPrice() + "\nQuantity to sell:");
        if (input == null) return;
        int count = BizEase.wholeNumber(input, "Sale quantity", 1);
        BigDecimal total = save(id, count);
        BizEase.message("Sale recorded. Total: " + total.toPlainString() + ". Stock updated.");
    }

    private static BigDecimal save(int id, int count) throws SQLException, InsufficientStockException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Product product = Product.find(con, id, true);
                if (count > product.getQuantity()) throw new InsufficientStockException(product.getQuantity());
                BigDecimal units = BigDecimal.valueOf(count);
                BigDecimal amount = product.getSellingPrice().multiply(units);
                BigDecimal cost = product.getCostPrice().multiply(units);
                if (amount.compareTo(MAX_TOTAL) > 0 || cost.compareTo(MAX_TOTAL) > 0) {
                    throw new IllegalArgumentException("Sale total or cost is too large. Enter a smaller quantity.");
                }
                product.setQuantity(product.getQuantity() - count);
                try (PreparedStatement insertSale = con.prepareStatement(
                             "INSERT INTO sales (product_id, quantity, total_amount, total_cost) VALUES (?, ?, ?, ?)");
                     PreparedStatement updateStock = con.prepareStatement(
                             "UPDATE products SET quantity = ? WHERE product_id = ?")) {
                    insertSale.setInt(1, id);
                    insertSale.setInt(2, count);
                    insertSale.setBigDecimal(3, amount);
                    insertSale.setBigDecimal(4, cost);
                    insertSale.executeUpdate();

                    updateStock.setInt(1, product.getQuantity());
                    updateStock.setInt(2, id);
                    if (updateStock.executeUpdate() != 1) throw new SQLException("Could not update product stock.");
                }
                con.commit();
                return amount;
            } catch (SQLException | InsufficientStockException | IllegalArgumentException e) {
                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    static void history() throws SQLException {
        StringBuilder details = new StringBuilder();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM sales ORDER BY sale_id DESC")) {
            while (rs.next()) {
                Transaction sale = new Sale(rs.getInt("sale_id"), rs.getBigDecimal("total_amount"),
                        rs.getDate("sale_date"), rs.getInt("product_id"), rs.getInt("quantity"),
                        rs.getBigDecimal("total_cost"));
                details.append(sale.displayDetails()).append("\n\n");
            }
        }
        BizEase.showRecords("Sales History", details, "No sales recorded.");
    }

    @Override
    public String displayDetails() {
        return "Sale #" + getId() + " | " + getDate() + " | Product #" + productId + " | Quantity: " + quantity
                + "\nTotal: " + getAmount() + " | Cost: " + totalCost + " | Gross profit: " + getAmount().subtract(totalCost);
    }
}

class Expense extends Transaction {
    private final String description;

    Expense(int id, BigDecimal amount, Date date, String description) {
        super(id, amount, date);
        this.description = description;
    }

    static void add() throws SQLException {
        JTextField description = new JTextField(18);
        JTextField amount = new JTextField();
        if (!BizEase.form("Add Expense", "Description", description, "Amount", amount)) return;
        String text = BizEase.requiredText(description.getText(), "Description", 200);
        BigDecimal value = BizEase.money(amount.getText(), "Expense amount", true);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO expenses (description, amount) VALUES (?, ?)")) {
            ps.setString(1, text);
            ps.setBigDecimal(2, value);
            ps.executeUpdate();
        }
        BizEase.message("Expense added.");
    }

    static void view() throws SQLException {
        StringBuilder details = new StringBuilder();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM expenses ORDER BY expense_id DESC")) {
            while (rs.next()) {
                Transaction expense = new Expense(rs.getInt("expense_id"), rs.getBigDecimal("amount"),
                        rs.getDate("expense_date"), rs.getString("description"));
                details.append(expense.displayDetails()).append("\n\n");
            }
        }
        BizEase.showRecords("All Expenses", details, "No expenses recorded.");
    }

    static void delete() throws SQLException {
        BizEase.deleteRecord("Expense", "DELETE FROM expenses WHERE expense_id = ?");
    }

    @Override
    public String displayDetails() {
        return "Expense #" + getId() + " | " + getDate() + " | Amount: " + getAmount() + "\n" + description;
    }
}

class InsufficientStockException extends Exception {
    private static final long serialVersionUID = 1L;

    InsufficientStockException(int available) {
        super("Insufficient stock. Available quantity: " + available + ".");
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
            return "BizEase Business Summary\n\nTotal number of products: " + rs.getLong("product_count")
                    + "\nTotal available stock: " + rs.getLong("stock")
                    + "\nTotal sales transactions: " + rs.getLong("sale_count")
                    + "\nTotal sales revenue: " + revenue + "\nTotal cost of goods sold: " + cost
                    + "\nGross profit: " + grossProfit + "\nTotal business expenses: " + expenses
                    + "\nEstimated net profit: " + grossProfit.subtract(expenses) + "\n";
        }
    }

    void export() {
        if (exporting) {
            BizEase.message("A report export is already in progress.");
            return;
        }
        exporting = true;
        Thread worker = new Thread("BizEase Report Export") {
            @Override
            public void run() {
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
            }
        };
        worker.start();
    }

    private void finishExport(final String text, final boolean failed) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                exporting = false;
                if (failed) BizEase.error(text);
                else BizEase.message(text);
            }
        });
    }
}

public class BizEase {
    private static JFrame window;
    private static final Product products = new Product();
    private static final Report report = new Report();
    private static final String BACK = "Back to Main Menu";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() { showWindow(); }
        });
    }

    private static void showWindow() {
        window = new JFrame("BizEase");
        window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 20, 16, 20));
        panel.add(new JLabel("BizEase", SwingConstants.CENTER));
        panel.add(new JLabel("Small Business Management", SwingConstants.CENTER));
        addMenuButton(panel, "Manage Products", "Add Product", "View All Products", "Update Product",
                "Delete Product", "Search Product", BACK);
        addMenuButton(panel, "Record Sales", "Record Sale", "View Sales History", BACK);
        addMenuButton(panel, "Expenses", "Add Expense", "View All Expenses", "Delete Expense", BACK);
        addMenuButton(panel, "Reports", "View Business Summary", "View Low Stock Products", "Export Business Report", BACK);
        JButton exit = new JButton("Exit");
        exit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) { window.dispose(); }
        });
        panel.add(exit);
        window.add(panel);
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private static void addMenuButton(JPanel panel, String title, String... options) {
        JButton button = new JButton(title);
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) { showMenu(title, options); }
        });
        panel.add(button);
    }

    private static void showMenu(String title, String... options) {
        while (true) {
            String choice = (String) JOptionPane.showInputDialog(window, "Choose an action", title,
                    JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice == null || choice.equals(BACK)) return;
            try {
                switch (choice) {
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
                        searchProducts();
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
                        return;
                }
            } catch (IllegalArgumentException | InsufficientStockException e) {
                error(e.getMessage());
            } catch (SQLException e) {
                error(databaseError(e));
            }
        }
    }

    private static void searchProducts() throws SQLException {
        String[] modes = {"Product ID", "Product Name"};
        int mode = JOptionPane.showOptionDialog(window, "Search by", "Search Product", JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, modes, modes[0]);
        if (mode == 0) {
            Integer id = askId("Product ID");
            if (id != null) products.search(id);
        } else if (mode == 1) {
            String name = ask("Enter all or part of the product name:");
            if (name != null) products.search(requiredText(name, "Search text", 100));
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
        if ("08001".equals(e.getSQLState())) return e.getMessage();
        if (e.getErrorCode() == 1146) return "A database table is missing. Import database.sql in phpMyAdmin.";
        return "The database operation failed. Check the database and try again.";
    }
}
