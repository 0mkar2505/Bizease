import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

class DBConnection {
    private static final String CONNECTOR_PATH = "lib/mysql-connector-j-8.0.32.jar";
    private static Driver localDriver;

    public static Connection getConnection() throws SQLException {
        String url = "jdbc:mysql://localhost:3306/bizease_db";
        String user = "root";
        String password = "";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            Properties login = new Properties();
            login.setProperty("user", user);
            login.setProperty("password", password);
            return loadLocalDriver().connect(url, login);
        }

        Connection con = DriverManager.getConnection(url, user, password);
        return con;
    }

    private static synchronized Driver loadLocalDriver() throws SQLException {
        if (localDriver == null) {
            try {
                File jar = new File(CONNECTOR_PATH);
                if (!jar.isFile()) {
                    // The compiled classes are in out, next to the lib folder.
                    URL classLocation = DBConnection.class.getProtectionDomain().getCodeSource().getLocation();
                    File classesFolder = new File(classLocation.toURI());
                    jar = new File(classesFolder.getParentFile(), CONNECTOR_PATH);
                }
                URL[] jars = {jar.toURI().toURL()};
                URLClassLoader loader = new URLClassLoader(jars);
                localDriver = (Driver) Class.forName("com.mysql.cj.jdbc.Driver", true, loader)
                        .getDeclaredConstructor().newInstance();
            } catch (IOException | ReflectiveOperationException | URISyntaxException e) {
                throw new SQLException("Could not load MySQL Connector/J. Keep " + CONNECTOR_PATH + " in the BizEase project.", e);
            }
        }
        return localDriver;
    }
}
