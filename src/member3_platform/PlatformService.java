package member3_platform;

import member1_items.*;
import member2_borrowing.*;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Coordinates platform managers, CSV persistence, background threads, and Member 1's JdbcConnection.
 */
public class PlatformService {
    @FunctionalInterface
    private interface SqlTask { void run(Connection conn) throws SQLException; }

    private final AuthManager authManager = new AuthManager();
    private final ItemCatalog catalog = new ItemCatalog();
    private final BorrowManager borrowManager = new BorrowManager();
    private final ReviewManager reviewManager = new ReviewManager();
    private final IssueManager issueManager = new IssueManager();
    private final FeedbackManager feedbackManager = new FeedbackManager();

    private final JdbcConnection jdbc = new JdbcConnection();
    private final ItemDao itemDao = new ItemDao();
    private final BorrowDao borrowDao = new BorrowDao();

    private final ItemStorage itemStorage = new ItemStorage("data/items.csv");
    private final BorrowStorage borrowStorage = new BorrowStorage("data/requests.csv", "data/transactions.csv");
    private final PlatformStorage platformStorage = new PlatformStorage("data/users.csv", "data/reviews.csv", "data/issues.csv", "data/feedback.csv");

    private OverdueMonitorThread overdueTask;
    private Thread overdueThread, notificationThread;
    private NotificationDispatcherThread notificationTask;

    public void start() {
        loadInitialData();
        notificationTask = new NotificationDispatcherThread(borrowManager.getNotificationBuffer());
        notificationThread = new Thread(notificationTask, "UniShare-Notifications");
        notificationThread.setDaemon(true);
        notificationThread.start();

        overdueTask = new OverdueMonitorThread(borrowManager);
        overdueThread = new Thread(overdueTask, "UniShare-OverdueMonitor");
        overdueThread.setDaemon(true);
        overdueThread.start();
        platformStorage.startAutoSave(this::saveCsvSilently);
    }

    public void shutdown() {
        saveCsvSilently();
        if (overdueTask != null) overdueTask.stopMonitoring();
        if (overdueThread != null) overdueThread.interrupt();
        if (notificationTask != null) notificationTask.stopDispatcher();
        if (notificationThread != null) notificationThread.interrupt();
        platformStorage.stopAutoSave();
    }

    private void loadInitialData() {
        if (jdbc.isEnabled()) {
            jdbc.inspectConnection();
            try (Connection conn = jdbc.getConnection()) {
                ensureTables(conn);
                List<Item> dbItems = itemDao.findAll(conn);
                if (!dbItems.isEmpty()) {
                    loadFromDatabase(conn, dbItems);
                    saveCsvSilently();
                    return;
                }
            } catch (SQLException e) {
                jdbc.setStatusMessage("CSV Fallback (" + e.getMessage() + ")");
            }
        }
        loadCsvOrDefaults();
        if (jdbc.isEnabled()) syncAllToDatabase();
    }

    private void loadCsvOrDefaults() {
        try {
            platformStorage.loadAll(authManager, reviewManager, issueManager, feedbackManager);
            if (!itemStorage.exists() || itemStorage.loadItems(catalog) == 0) {
                seedDefaults();
                saveCsvSilently();
            } else borrowStorage.loadAll(borrowManager);
        } catch (IOException e) {
            if (authManager.getAllUsers().isEmpty()) authManager.seedDefaultUsers();
            if (catalog.getAllItems().isEmpty()) seedDefaults();
        }
    }

    private void seedDefaults() {
        catalog.addItem(new TextbookItem(1, "CLRS Algorithms Textbook", 15.0, 200.0, "Cormen"));
        catalog.addItem(new ElectronicsItem(2, "Casio FX-991EX Calculator", 20.0, 500.0, "1 Year"));
        catalog.addItem(new LabEquipmentItem(3, "White Lab Coat (Size L)", "Chemistry Lab 204", "Organic Chem Lab"));
        catalog.addItem(new ElectronicsItem(4, "Arduino Uno Starter Kit", 25.0, 400.0, "6 Months"));
        catalog.addItem(new StationeryItem(5, "Engineering Drawing Drafter", "Library Locker 12", "Good Condition"));
        catalog.addItem(new SportsItem(6, "Badminton Racket Set", 10.0, 150.0, "Badminton"));
        reviewManager.addReview(new Review(1, 5, "Excellent condition!"));
        issueManager.addReport(new IssueReport(1, 4, IssueType.MISSING_PARTS, "One jumper wire missing"));
        feedbackManager.addFeedback("Fast pickup near Library Locker 12!");
    }

    public Item addItem(boolean lend, String title, ItemCategory cat, double rate, double dep, String locOrExtra) throws InvalidItemException {
        String owner = authManager.getCurrentUser().getUsername();
        int id = catalog.getNextId();
        Item item = lend ? switch (cat) {
            case TEXTBOOKS -> new TextbookItem(id, title, owner, rate, dep, locOrExtra, ItemStatus.AVAILABLE, LocalDate.now());
            case ELECTRONICS -> new ElectronicsItem(id, title, owner, rate, dep, locOrExtra, ItemStatus.AVAILABLE, LocalDate.now());
            case SPORTS -> new SportsItem(id, title, owner, rate, dep, locOrExtra, ItemStatus.AVAILABLE, LocalDate.now());
            default -> new LendItem(id, title, cat, owner, rate, dep, ItemStatus.AVAILABLE, LocalDate.now());
        } : switch (cat) {
            case LAB -> new LabEquipmentItem(id, title, owner, locOrExtra, "Campus Lab", ItemStatus.AVAILABLE, LocalDate.now());
            case STATIONERY -> new StationeryItem(id, title, owner, locOrExtra, "Good", ItemStatus.AVAILABLE, LocalDate.now());
            default -> new DonationItem(id, title, cat, owner, locOrExtra, ItemStatus.AVAILABLE, LocalDate.now());
        };
        catalog.addItemChecked(item);
        runDb(c -> itemDao.upsertItem(c, item));
        return item;
    }

    public void removeItem(int id) throws ItemException {
        Item target = catalog.findById(id);
        if (!authManager.isAdmin() && !target.getOwnerUsername().equals(authManager.getCurrentUser().getUsername())) {
            throw new ItemException("Only owner or Admin can remove this item.");
        }
        if (catalog.removeItem(id)) runDb(c -> itemDao.deleteById(c, id));
    }

    public BorrowRequest borrowItem(int itemId, int days) throws ItemException, BorrowException {
        Item item = catalog.findById(itemId);
        BorrowRequest req = borrowManager.createRequest(item, authManager.getCurrentUser().getFullName(), days);
        syncBorrow(req, item.getStatus());
        return req;
    }

    public void processRequest(int reqId, boolean approve) throws ItemException, BorrowException {
        BorrowRequest req = borrowManager.findRequestOptional(reqId).orElseThrow(() -> new RequestNotFoundException(reqId));
        Item item = catalog.findById(req.getItemId());
        if (approve) borrowManager.approveRequest(reqId, item);
        else borrowManager.rejectRequest(reqId, item);
        syncBorrow(req, item.getStatus());
    }

    public double returnBorrow(int reqId, int daysLate) throws ItemException, BorrowException {
        BorrowRequest req = borrowManager.findRequestOptional(reqId).orElseThrow(() -> new RequestNotFoundException(reqId));
        Item item = catalog.findById(req.getItemId());
        double fee = borrowManager.returnItem(reqId, item, daysLate);
        syncBorrow(req, item.getStatus());
        return fee;
    }

    public void persistUser(User u) { runDb(c -> upsertUser(c, u)); }
    public void persistReview(Review r) { runDb(c -> insertReview(c, r)); }
    public void persistIssue(IssueReport r) { runDb(c -> upsertIssue(c, r)); }
    public void persistFeedback(UserFeedback f) { runDb(c -> upsertFeedback(c, f)); }

    private void upsertUser(Connection c, User u) throws SQLException { exec(c, "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE full_name = VALUES(full_name)", u.getUsername(), u.getPasswordHash(), u.getFullName(), u.getRole().name()); }
    private void insertReview(Connection c, Review r) throws SQLException { exec(c, "INSERT INTO reviews (item_id, rating, comment, created_at) VALUES (?, ?, ?, ?)", r.getItemId(), r.getRating(), r.getComment(), Timestamp.valueOf(r.getCreatedAt())); }
    private void upsertIssue(Connection c, IssueReport r) throws SQLException { exec(c, "INSERT INTO issue_reports (report_id, item_id, issue_type, description, reported_at) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE description = VALUES(description)", r.getReportId(), r.getItemId(), r.getIssueType().name(), r.getDescription(), Timestamp.valueOf(r.getReportedAt())); }
    private void upsertFeedback(Connection c, UserFeedback f) throws SQLException { exec(c, "INSERT INTO user_feedback (feedback_id, feedback_text, submitted_at) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE feedback_text = VALUES(feedback_text)", f.getId(), f.getFeedbackText(), Timestamp.valueOf(f.getSubmittedAt())); }

    private void syncBorrow(BorrowRequest req, ItemStatus status) {
        saveCsvSilently();
        try { borrowDao.syncBorrowState(jdbc, req, status, borrowManager); } catch (SQLException ignored) {}
    }

    private void runDb(SqlTask task) {
        saveCsvSilently();
        if (!jdbc.isEnabled()) return;
        try (Connection conn = jdbc.getConnection()) { task.run(conn); } catch (SQLException ignored) {}
    }

    private void exec(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        }
    }

    public synchronized void saveCsvSilently() {
        try {
            itemStorage.saveItems(catalog.getAllItems());
            borrowStorage.saveAll(borrowManager);
            platformStorage.saveAll(authManager, reviewManager, issueManager, feedbackManager);
        } catch (IOException ignored) {}
    }

    public String syncAllToDatabase() {
        if (!jdbc.isEnabled()) return "JDBC disabled (CSV mode active).";
        try (Connection conn = jdbc.getConnection()) {
            ensureTables(conn);
            for (User u : authManager.getAllUsers()) upsertUser(conn, u);
            for (Item i : catalog.getAllItems()) itemDao.upsertItem(conn, i);
            for (BorrowRequest r : borrowManager.getAllRequests()) borrowDao.upsertRequest(conn, r);
            for (RentalTransaction tx : borrowManager.getRentalTransactions()) borrowDao.upsertRentalTransaction(conn, tx);
            for (DonationTransaction dt : borrowManager.getDonationTransactions()) borrowDao.upsertDonationTransaction(conn, dt);
            for (IssueReport ir : issueManager.getAllReports()) upsertIssue(conn, ir);
            for (UserFeedback fb : feedbackManager.getAllFeedback()) upsertFeedback(conn, fb);
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM reviews")) {
                if (rs.next() && rs.getInt(1) == 0) for (Review r : reviewManager.getAllReviews()) insertReview(conn, r);
            }
            jdbc.setStatusMessage("Synced to MySQL (" + catalog.getAllItems().size() + " items)");
            return jdbc.getStatusMessage();
        } catch (SQLException e) { return "JDBC Sync Error: " + e.getMessage(); }
    }

    public String inspectJdbcStatus() {
        if (!jdbc.isEnabled()) return jdbc.getStatusMessage();
        String base = jdbc.inspectConnection();
        try (Connection conn = jdbc.getConnection()) { return base + "\nSchema: " + itemDao.inspectTableMetadata(conn); }
        catch (SQLException e) { return base; }
    }

    private void ensureTables(Connection c) throws SQLException {
        itemDao.createTableIfNotExists(c);
        borrowDao.createTablesIfNotExists(c);
        try (Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (username VARCHAR(60) PRIMARY KEY, password_hash VARCHAR(64) NOT NULL, full_name VARCHAR(100) NOT NULL, role VARCHAR(20) NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS reviews (review_id INT AUTO_INCREMENT PRIMARY KEY, item_id INT NOT NULL, rating INT NOT NULL, comment VARCHAR(300) NOT NULL, created_at TIMESTAMP NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS issue_reports (report_id INT PRIMARY KEY, item_id INT NOT NULL, issue_type VARCHAR(30) NOT NULL, description VARCHAR(300) NOT NULL, reported_at TIMESTAMP NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS user_feedback (feedback_id INT PRIMARY KEY, feedback_text VARCHAR(300) NOT NULL, submitted_at TIMESTAMP NOT NULL)");
        }
    }

    private void loadFromDatabase(Connection c, List<Item> dbItems) throws SQLException {
        catalog.clear();
        for (Item i : dbItems) try { catalog.addItemChecked(i); } catch (InvalidItemException ignored) {}
        authManager.clear();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT username, password_hash, full_name, role FROM users")) {
            while (rs.next()) authManager.addUser(new User(rs.getString(1), rs.getString(2), rs.getString(3), User.Role.valueOf(rs.getString(4))));
        }
        if (authManager.getAllUsers().isEmpty()) authManager.seedDefaultUsers();
        borrowManager.clearAll();
        for (BorrowRequest req : borrowDao.findAllRequests(c)) borrowManager.addLoadedRequest(req);
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT tx_id, tx_type, request_id, daily_rate, days, pickup_location, tx_date FROM transactions")) {
            while (rs.next()) {
                LocalDate dt = rs.getDate("tx_date") != null ? rs.getDate("tx_date").toLocalDate() : LocalDate.now();
                if ("RENTAL".equals(rs.getString("tx_type"))) borrowManager.addLoadedRentalTransaction(new RentalTransaction(rs.getInt("tx_id"), rs.getInt("request_id"), rs.getDouble("daily_rate"), rs.getInt("days"), dt));
                else borrowManager.addLoadedDonationTransaction(new DonationTransaction(rs.getInt("tx_id"), rs.getInt("request_id"), rs.getString("pickup_location"), dt));
            }
        }
        reviewManager.clear();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT item_id, rating, comment, created_at FROM reviews ORDER BY review_id")) {
            while (rs.next()) reviewManager.addReview(new Review(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getTimestamp(4) != null ? rs.getTimestamp(4).toLocalDateTime() : null));
        }
        issueManager.clear();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT report_id, item_id, issue_type, description, reported_at FROM issue_reports ORDER BY report_id")) {
            while (rs.next()) issueManager.addReport(new IssueReport(rs.getInt(1), rs.getInt(2), IssueType.valueOf(rs.getString(3)), rs.getString(4), rs.getTimestamp(5) != null ? rs.getTimestamp(5).toLocalDateTime() : null));
        }
        feedbackManager.clear();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT feedback_id, feedback_text, submitted_at FROM user_feedback ORDER BY feedback_id")) {
            while (rs.next()) feedbackManager.addLoadedFeedback(new UserFeedback(rs.getInt(1), rs.getString(2), rs.getTimestamp(3) != null ? rs.getTimestamp(3).toLocalDateTime() : null));
        }
    }

    public AuthManager getAuthManager() { return authManager; }
    public ItemCatalog getCatalog() { return catalog; }
    public BorrowManager getBorrowManager() { return borrowManager; }
    public ReviewManager getReviewManager() { return reviewManager; }
    public IssueManager getIssueManager() { return issueManager; }
    public FeedbackManager getFeedbackManager() { return feedbackManager; }
    public PlatformStorage getPlatformStorage() { return platformStorage; }
    public JdbcConnection getJdbc() { return jdbc; }
    public OverdueMonitorThread getOverdueTask() { return overdueTask; }
    public Thread getOverdueThread() { return overdueThread; }
    public NotificationDispatcherThread getNotificationTask() { return notificationTask; }
    public Thread getNotificationThread() { return notificationThread; }
}
