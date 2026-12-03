import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.swing.JTextField;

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
