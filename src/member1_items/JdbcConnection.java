package member1_items;

import java.sql.*;

/**
 * Member 1 JDBC Connection provider (DriverManager, Connection, DatabaseMetaData) with CSV fallback.
 * Edit URL, USERNAME, and PASSWORD below to point to your MySQL database.
 */
public class JdbcConnection {
    // Write your SQL link/URL, username, and password here:
    public static final String URL = "jdbc:mysql://localhost:3306/unishare_db?createDatabaseIfNotExist=true";
    public static final String USERNAME = "root";
    public static final String PASSWORD = "DBMS";

    private final String url;
    private final String username;
    private final String password;
    private final boolean enabled;
    private String statusMessage = "Local CSV Storage";

    public JdbcConnection() {
        this(URL, USERNAME, PASSWORD);
    }

    public JdbcConnection(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.enabled = url != null && !url.isBlank();
        if (!enabled) statusMessage = "Local CSV Storage (JDBC URL is empty)";
    }

    public boolean isEnabled() { return enabled; }
    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String msg) { this.statusMessage = msg; }

    public Connection getConnection() throws SQLException {
        if (!enabled) throw new SQLException("JDBC URL is empty.");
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
            return inspectConnection(conn);
        } catch (SQLException e) {
            statusMessage = "CSV Fallback (SQLState=" + e.getSQLState() + ": " + e.getMessage() + ")";
            return statusMessage;
        }
    }

    public String inspectConnection(Connection conn) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        statusMessage = "Connected to " + meta.getDatabaseProductName() + " "
                + meta.getDatabaseProductVersion() + " (" + meta.getDriverName() + ")";
        return statusMessage;
    }
}
