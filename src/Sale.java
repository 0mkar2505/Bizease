import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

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
                int stock = product.getQuantity();
                if (count > stock) {
                    throw new InsufficientStockException(stock);
                }

                int remainingStock = stock - count;
                BigDecimal units = BigDecimal.valueOf(count);
                BigDecimal amount = product.getSellingPrice().multiply(units);
                BigDecimal cost = product.getCostPrice().multiply(units);
                if (amount.compareTo(MAX_TOTAL) > 0 || cost.compareTo(MAX_TOTAL) > 0) {
                    throw new IllegalArgumentException("Sale total or cost is too large. Enter a smaller quantity.");
                }

                try (PreparedStatement insertSale = con.prepareStatement(
                             "INSERT INTO sales (product_id, quantity, total_amount, total_cost) VALUES (?, ?, ?, ?)");
                     PreparedStatement updateStock = con.prepareStatement(
                             "UPDATE products SET quantity = ? WHERE product_id = ?")) {
                    insertSale.setInt(1, id);
                    insertSale.setInt(2, count);
                    insertSale.setBigDecimal(3, amount);
                    insertSale.setBigDecimal(4, cost);
                    insertSale.executeUpdate();

                    updateStock.setInt(1, remainingStock);
                    updateStock.setInt(2, id);
                    if (updateStock.executeUpdate() != 1) {
                        throw new SQLException("Could not update product stock.");
                    }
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

    static class InsufficientStockException extends Exception {
        private static final long serialVersionUID = 1L;

        InsufficientStockException(int available) {
            super("Insufficient stock. Available quantity: " + available + ".");
        }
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
