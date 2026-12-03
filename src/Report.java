import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.swing.SwingUtilities;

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
