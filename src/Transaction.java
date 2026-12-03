import java.math.BigDecimal;
import java.sql.Date;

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
