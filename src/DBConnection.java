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
import java.util.jar.JarFile;

class DBConnection {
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
                File jar = findConnectorJar();
                URL[] jars = {jar.toURI().toURL()};
                URLClassLoader loader = new URLClassLoader(jars);
                localDriver = (Driver) Class.forName("com.mysql.cj.jdbc.Driver", true, loader)
                        .getDeclaredConstructor().newInstance();
            } catch (IOException | ReflectiveOperationException | URISyntaxException e) {
                throw new SQLException("Could not load MySQL Connector/J. Place the connector jar in src.", e);
            }
        }
        return localDriver;
    }

    private static File findConnectorJar() throws IOException, URISyntaxException, SQLException {
        URL classLocation = DBConnection.class.getProtectionDomain().getCodeSource().getLocation();
        File classesFolder = new File(classLocation.toURI());
        File projectFolder = classesFolder.getParentFile();
        File[] folders = {new File("src"), new File(projectFolder, "src"), new File(projectFolder, "lib")};

        for (File folder : folders) {
            File[] jars = folder.listFiles((dir, name) -> name.endsWith(".jar"));
            if (jars == null) continue;
            for (File jar : jars) {
                try (JarFile archive = new JarFile(jar)) {
                    if (archive.getJarEntry("com/mysql/cj/jdbc/Driver.class") != null) return jar;
                }
            }
        }
        throw new SQLException("MySQL Connector/J was not found. Place the connector jar in src.");
    }
}
