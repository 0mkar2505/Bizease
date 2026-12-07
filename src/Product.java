import java.awt.Dimension;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

class Product implements CRUDOperations {
    private final int id;
    private final String name;
    private final BigDecimal costPrice;
    private final BigDecimal sellingPrice;
    private final int quantity;

    Product() {
        this(0, "", BigDecimal.ZERO, BigDecimal.ZERO, 0);
    }

    private Product(int id, String name, BigDecimal costPrice, BigDecimal sellingPrice, int quantity) {
        this.id = id;
        this.name = name;
        this.costPrice = costPrice;
        this.sellingPrice = sellingPrice;
        this.quantity = quantity;
    }

    String getName() { return name; }
    BigDecimal getCostPrice() { return costPrice; }
    BigDecimal getSellingPrice() { return sellingPrice; }
    int getQuantity() { return quantity; }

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
        BizEase.deleteRecord("Product", "DELETE FROM products WHERE product_id = ?");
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
                "Selling price", priceField, "Stock quantity", stockField)) {
            return null;
        }

        String productName = BizEase.requiredText(nameField.getText(), "Product name", 100);
        BigDecimal cost = BizEase.money(costField.getText(), "Cost price", false);
        BigDecimal price = BizEase.money(priceField.getText(), "Selling price", false);
        int stock = BizEase.wholeNumber(stockField.getText(), "Stock quantity", 0);
        return new Product(id, productName, cost, price, stock);
    }

    private void setFields(PreparedStatement ps) throws SQLException {
        ps.setString(1, name);
        ps.setBigDecimal(2, costPrice);
        ps.setBigDecimal(3, sellingPrice);
        ps.setInt(4, quantity);
    }
}

interface CRUDOperations {
    void add() throws SQLException;
    void view() throws SQLException;
    void update() throws SQLException;
    void delete() throws SQLException;
}
