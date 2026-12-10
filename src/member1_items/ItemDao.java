package member1_items;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * JDBC DAO for catalog items (PreparedStatement CRUD, ResultSet mapping, ResultSetMetaData).
 */
public class ItemDao {

    public void createTableIfNotExists(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS items (
                        id INT PRIMARY KEY, item_class VARCHAR(40) NOT NULL, title VARCHAR(150) NOT NULL,
                        category VARCHAR(30) NOT NULL, owner_username VARCHAR(60) NOT NULL,
                        status VARCHAR(20) NOT NULL, listed_date DATE NOT NULL,
                        daily_rate DOUBLE NOT NULL DEFAULT 0, security_deposit DOUBLE NOT NULL DEFAULT 0,
                        pickup_location VARCHAR(150), extra_info VARCHAR(150)
                    )""");
        }
    }

    public void upsertItem(Connection conn, Item item) throws SQLException {
        String sql = """
                INSERT INTO items (id, item_class, title, category, owner_username, status, listed_date, daily_rate, security_deposit, pickup_location, extra_info)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status = VALUES(status), daily_rate = VALUES(daily_rate),
                    security_deposit = VALUES(security_deposit), pickup_location = VALUES(pickup_location), extra_info = VALUES(extra_info)""";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, item.getId());
            ps.setString(2, item.getClass().getSimpleName());
            ps.setString(3, item.getTitle());
            ps.setString(4, item.getCategory().name());
            ps.setString(5, item.getOwnerUsername());
            ps.setString(6, item.getStatus().name());
            ps.setDate(7, java.sql.Date.valueOf(item.getListedDate()));
            ps.setDouble(8, (item instanceof LendItem l) ? l.getDailyRate() : 0.0);
            ps.setDouble(9, (item instanceof LendItem l) ? l.getSecurityDeposit() : 0.0);
            ps.setString(10, (item instanceof DonationItem d) ? d.getPickupLocation() : "");
            ps.setString(11, ItemStorage.extractExtraInfo(item));
            ps.executeUpdate();
        }
    }

    public int deleteById(Connection conn, int itemId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM items WHERE id = ?")) {
            ps.setInt(1, itemId);
            return ps.executeUpdate();
        }
    }

    public List<Item> findAll(Connection conn) throws SQLException {
        List<Item> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM items ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.sql.Date d = rs.getDate("listed_date");
                list.add(ItemStorage.buildItem(
                        rs.getString("item_class"), rs.getInt("id"), rs.getString("title"),
                        ItemCategory.valueOf(rs.getString("category")), rs.getString("owner_username"),
                        ItemStatus.valueOf(rs.getString("status")), d != null ? d.toLocalDate() : LocalDate.now(),
                        rs.getDouble("daily_rate"), rs.getDouble("security_deposit"),
                        Objects.toString(rs.getString("pickup_location"), ""),
                        Objects.toString(rs.getString("extra_info"), "")));
            }
        }
        return list;
    }

    public String inspectTableMetadata(Connection conn) throws SQLException {
        StringBuilder sb = new StringBuilder();
        try (PreparedStatement ps = conn.prepareStatement("SELECT id, item_class, title, category, status, daily_rate FROM items LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            sb.append("items(").append(meta.getColumnCount()).append(" cols): ");
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                if (i > 1) sb.append(", ");
                sb.append(meta.getColumnName(i)).append(":").append(meta.getColumnTypeName(i));
            }
        }
        return sb.toString();
    }
}
