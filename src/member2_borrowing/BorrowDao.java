package member2_borrowing;

import member1_items.ItemStatus;
import member1_items.JdbcConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * JDBC DAO for borrow_requests and transactions with atomic commit/rollback updates.
 */
public class BorrowDao {

    public void createTablesIfNotExists(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS borrow_requests (
                        request_id INT PRIMARY KEY, item_id INT NOT NULL, item_title VARCHAR(150) NOT NULL,
                        borrower_name VARCHAR(100) NOT NULL, borrow_days INT NOT NULL, request_date DATE NOT NULL,
                        due_date DATE NOT NULL, status VARCHAR(20) NOT NULL, late_fee DOUBLE NOT NULL DEFAULT 0,
                        CONSTRAINT fk_borrow_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS transactions (
                        tx_id INT PRIMARY KEY, tx_type VARCHAR(20) NOT NULL, request_id INT NOT NULL,
                        daily_rate DOUBLE NOT NULL DEFAULT 0, days INT NOT NULL DEFAULT 0,
                        total_cost DOUBLE NOT NULL DEFAULT 0, pickup_location VARCHAR(150), tx_date DATE NOT NULL,
                        CONSTRAINT fk_tx_request FOREIGN KEY (request_id) REFERENCES borrow_requests(request_id) ON DELETE CASCADE
                    )""");
        }
    }

    public void upsertRequest(Connection conn, BorrowRequest req) throws SQLException {
        String sql = """
                INSERT INTO borrow_requests (request_id, item_id, item_title, borrower_name, borrow_days, request_date, due_date, status, late_fee)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE status = VALUES(status), late_fee = VALUES(late_fee)""";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, req.getRequestId());
            ps.setInt(2, req.getItemId());
            ps.setString(3, req.getItemTitle());
            ps.setString(4, req.getBorrowerName());
            ps.setInt(5, req.getBorrowDays());
            ps.setDate(6, java.sql.Date.valueOf(req.getRequestDate()));
            ps.setDate(7, java.sql.Date.valueOf(req.getDueDate()));
            ps.setString(8, req.getStatus().name());
            ps.setDouble(9, req.getLateFee());
            ps.executeUpdate();
        }
    }

    public void upsertRentalTransaction(Connection conn, RentalTransaction tx) throws SQLException {
        String sql = "INSERT INTO transactions (tx_id, tx_type, request_id, daily_rate, days, total_cost, pickup_location, tx_date) VALUES (?, 'RENTAL', ?, ?, ?, ?, '', ?) ON DUPLICATE KEY UPDATE total_cost = VALUES(total_cost)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tx.getTransactionId());
            ps.setInt(2, tx.getRequestId());
            ps.setDouble(3, tx.getDailyRate());
            ps.setInt(4, tx.getDays());
            ps.setDouble(5, tx.getTotalRentalCost());
            ps.setDate(6, java.sql.Date.valueOf(tx.getTransactionDate()));
            ps.executeUpdate();
        }
    }

    public void upsertDonationTransaction(Connection conn, DonationTransaction tx) throws SQLException {
        String sql = "INSERT INTO transactions (tx_id, tx_type, request_id, daily_rate, days, total_cost, pickup_location, tx_date) VALUES (?, 'DONATION', ?, 0, 0, 0, ?, ?) ON DUPLICATE KEY UPDATE pickup_location = VALUES(pickup_location)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tx.getDonationId());
            ps.setInt(2, tx.getRequestId());
            ps.setString(3, tx.getPickupLocation());
            ps.setDate(4, java.sql.Date.valueOf(tx.getHandoverDate()));
            ps.executeUpdate();
        }
    }

    public void updateBorrowAndItemStatusAtomic(Connection conn, BorrowRequest req, ItemStatus itemStatus) throws SQLException {
        boolean prev = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            upsertRequest(conn, req);
            try (PreparedStatement ps = conn.prepareStatement("UPDATE items SET status = ? WHERE id = ?")) {
                ps.setString(1, itemStatus.name());
                ps.setInt(2, req.getItemId());
                ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException rb) { e.addSuppressed(rb); }
            throw e;
        } finally {
            conn.setAutoCommit(prev);
        }
    }

    public void syncBorrowState(JdbcConnection jdbc, BorrowRequest req, ItemStatus itemStatus, BorrowManager manager) throws SQLException {
        if (jdbc == null || !jdbc.isEnabled() || req == null) return;
        try (Connection conn = jdbc.getConnection()) {
            createTablesIfNotExists(conn);
            updateBorrowAndItemStatusAtomic(conn, req, itemStatus);
            if (manager != null) {
                for (RentalTransaction tx : manager.getRentalTransactions()) if (tx.getRequestId() == req.getRequestId()) upsertRentalTransaction(conn, tx);
                for (DonationTransaction dt : manager.getDonationTransactions()) if (dt.getRequestId() == req.getRequestId()) upsertDonationTransaction(conn, dt);
            }
        }
    }

    public List<BorrowRequest> findAllRequests(Connection conn) throws SQLException {
        List<BorrowRequest> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM borrow_requests ORDER BY request_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.sql.Date rd = rs.getDate("request_date"), dd = rs.getDate("due_date");
                list.add(new BorrowRequest(
                        rs.getInt("request_id"), rs.getInt("item_id"), rs.getString("item_title"),
                        rs.getString("borrower_name"), rs.getInt("borrow_days"),
                        rd != null ? rd.toLocalDate() : LocalDate.now(), dd != null ? dd.toLocalDate() : LocalDate.now(),
                        RequestStatus.valueOf(rs.getString("status")), rs.getDouble("late_fee")));
            }
        }
        return list;
    }
}
