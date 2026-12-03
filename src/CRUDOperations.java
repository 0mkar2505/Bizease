import java.sql.SQLException;

interface CRUDOperations {
    void add() throws SQLException;
    void view() throws SQLException;
    void update() throws SQLException;
    void delete() throws SQLException;
}
