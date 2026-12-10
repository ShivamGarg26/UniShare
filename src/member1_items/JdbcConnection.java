package member1_items;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

/**
 * Member 1 JDBC Connection provider (DriverManager, Connection, DatabaseMetaData) with CSV fallback.
 */
public class JdbcConnection {
    private boolean enabled;
    private String url;
    private String username;
    private String password;
    private String statusMessage = "Local CSV Storage";

    public JdbcConnection() { loadConfig("config/db.properties"); }
    public JdbcConnection(String configPath) { loadConfig(configPath); }

    public final void loadConfig(String configPath) {
        Properties props = new Properties();
        Path path = Paths.get(configPath);
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) { props.load(in); }
            catch (IOException e) { statusMessage = "CSV Fallback (" + e.getMessage() + ")"; }
        }
        String envEnabled = System.getenv("UNISHARE_DB_ENABLED");
        String envUrl = System.getenv("UNISHARE_DB_URL");
        String envUser = System.getenv("UNISHARE_DB_USER");
        String envPass = System.getenv("UNISHARE_DB_PASS");
        this.enabled = envEnabled != null ? Boolean.parseBoolean(envEnabled)
                : Boolean.parseBoolean(props.getProperty("db.enabled", "false"));
        this.url = envUrl != null ? envUrl : props.getProperty("db.url",
                "jdbc:mysql://localhost:3306/unishare_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        this.username = envUser != null ? envUser : props.getProperty("db.username", "root");
        this.password = envPass != null ? envPass : props.getProperty("db.password", "");
        if (!enabled) statusMessage = "Local CSV Storage (enable JDBC in config/db.properties)";
    }

    public boolean isEnabled() { return enabled; }
    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String msg) { this.statusMessage = msg; }

    public Connection getConnection() throws SQLException {
        if (!enabled) throw new SQLException("JDBC disabled in config/db.properties.");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver missing from classpath (add JAR to lib/).", e);
        }
        return DriverManager.getConnection(url, username, password);
    }

    public String inspectConnection() {
        if (!enabled) return "JDBC Disabled (" + statusMessage + ")";
        try (Connection conn = getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            statusMessage = "Connected to " + meta.getDatabaseProductName() + " "
                    + meta.getDatabaseProductVersion() + " (" + meta.getDriverName() + ")";
        } catch (SQLException e) {
            statusMessage = "CSV Fallback (SQLState=" + e.getSQLState() + ": " + e.getMessage() + ")";
        }
        return statusMessage;
    }
}
