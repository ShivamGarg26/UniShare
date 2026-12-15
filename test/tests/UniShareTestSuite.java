package tests;

import member1_items.*;
import member2_borrowing.*;
import member3_platform.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Self-contained unit and integration test suite for all 3 member modules, Login, and Member 1 JDBC.
 * Run with: java -ea -cp "bin;lib/*" tests.UniShareTestSuite
 */
public class UniShareTestSuite {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("unishare_test_");
        try {
            testMember1ItemsAndJdbc(tempDir);
            testMember2Borrowing(tempDir);
            testMember3PlatformAndLogin(tempDir);
            System.out.println("\nALL TESTS PASSED (" + passed + " test cases verified).");
        } finally {
            deleteDirectory(tempDir);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Test failed: " + message);
    }

    private static void pass(String name) {
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void testMember1ItemsAndJdbc(Path tempDir) throws Exception {
        ItemCatalog catalog = new ItemCatalog();
        TextbookItem book = new TextbookItem(1, "CLRS Algorithms, 4th Ed", 15.0, 200.0, "Cormen");
        ElectronicsItem calc = new ElectronicsItem(2, "Casio FX-991EX", 20.0, 500.0, "1 Year");
        LabEquipmentItem coat = new LabEquipmentItem(3, "White Lab Coat", "Chemistry Lab 204", "Chem Lab");
        StationeryItem drafter = new StationeryItem(4, "Drafter", "Locker 12", "Good");
        SportsItem racket = new SportsItem(5, "Badminton Set", 10.0, 150.0, "Badminton");
        catalog.addItemChecked(book);
        catalog.addItemChecked(calc);
        catalog.addItemChecked(coat);
        catalog.addItemChecked(drafter);
        catalog.addItemChecked(racket);

        check(book.calculateLateFee(2) == 45.0, "LendItem late fee should be 1.5x");
        check(coat.calculateLateFee(5) == 0.0, "DonationItem late fee should be 0");
        pass("Member 1: OOP hierarchy, all 5 subclasses & polymorphic late fee");

        boolean dupBlocked = false;
        try {
            catalog.addItemChecked(new TextbookItem(6, "clrs algorithms, 4th ed", 20.0, 100.0, "Cormen"));
        } catch (InvalidItemException e) {
            dupBlocked = true;
        }
        check(dupBlocked, "Duplicate item in same category must throw InvalidItemException");

        coat.setStatus(ItemStatus.BORROWED);
        boolean borrowedBlocked = false;
        try {
            catalog.removeItem(3);
        } catch (ItemAlreadyBorrowedException e) {
            borrowedBlocked = true;
        }
        check(borrowedBlocked, "Cannot remove borrowed item");
        check(catalog.removeItem(5), "Available item should be removed via Iterator");
        coat.setStatus(ItemStatus.AVAILABLE);
        catalog.addItemChecked(racket);
        pass("Member 1: HashSet duplicate guard, ItemAlreadyBorrowedException & Iterator removal");

        Map<ItemCategory, Long> counts = catalog.getCategoryCounts();
        check(counts.get(ItemCategory.TEXTBOOKS) == 1L && counts.get(ItemCategory.LAB) == 1L, "Grouping mismatch");
        check(catalog.getSortedById().get(0).getId() == 1, "Comparable ID sort failed");
        check(catalog.runAuditTask().contains("Total=5"), "ExecutorService audit Future failed");
        pass("Member 1: Streams, Comparable & Callable audit");

        Path csv = tempDir.resolve("items.csv");
        ItemStorage storage = new ItemStorage(csv.toString());
        storage.saveItems(catalog.getAllItems());
        ItemCatalog reloaded = new ItemCatalog();
        check(storage.loadItems(reloaded) == 5, "Should reload 5 items");
        check(reloaded.findById(1) instanceof TextbookItem, "Subclass type should survive CSV reload");
        check(reloaded.findById(1).getTitle().equals("CLRS Algorithms, 4th Ed"), "CSV comma escaping failed");
        pass("Member 1: CSV persistence round-trip");

        JdbcConnection missingJdbc = new JdbcConnection(tempDir.resolve("missing.properties").toString());
        check(!missingJdbc.isEnabled(), "Missing config should default to CSV mode");

        JdbcConnection liveJdbc = new JdbcConnection();
        if (liveJdbc.isEnabled()) {
            String status = liveJdbc.inspectConnection();
            check(status.startsWith("Connected to"), "Live JDBC connection failed: " + status);
            try (Connection conn = liveJdbc.getConnection()) {
                ItemDao dao = new ItemDao();
                dao.createTableIfNotExists(conn);
                check(dao.inspectTableMetadata(conn).contains("items("), "ResultSetMetaData failed");
            }
            pass("Member 1: Live MySQL JdbcConnection & ItemDao ResultSetMetaData");
        } else {
            pass("Member 1: JdbcConnection graceful fallback");
        }
    }

    private static void testMember2Borrowing(Path tempDir) throws Exception {
        ElectronicsItem calc = new ElectronicsItem(1, "Scientific Calculator", 20.0, 300.0, "1Y");
        StationeryItem drafter = new StationeryItem(2, "Drafter", "Block A", "Good");

        BorrowManager manager = new BorrowManager();
        NotificationDispatcherThread dispatcher = new NotificationDispatcherThread(manager.getNotificationBuffer());
        Thread dispThread = new Thread(dispatcher, "Test-Dispatcher");
        dispThread.setDaemon(true);
        dispThread.start();

        boolean badDuration = false;
        try {
            manager.createRequest(calc, "Rahi", 0);
        } catch (InvalidBorrowDurationException e) {
            badDuration = true;
        }
        check(badDuration, "0 days should throw InvalidBorrowDurationException");

        BorrowRequest r1 = manager.createRequest(calc, "Rahi", 10);
        check(calc.getStatus() == ItemStatus.REQUESTED, "Item should be REQUESTED");
        manager.approveRequest(r1.getRequestId(), calc);
        check(calc.getStatus() == ItemStatus.BORROWED, "Item should be BORROWED");
        check(manager.getRentalTransactions().size() == 1, "RentalTransaction missing");

        double fee = manager.returnItem(r1.getRequestId(), calc, 2);
        check(fee == 40.0, "DiscountLateFeeCalculator should charge 40.0 for >=7 days");
        check(calc.getStatus() == ItemStatus.AVAILABLE, "Item should be AVAILABLE");

        boolean doubleReturn = false;
        try {
            manager.returnItem(r1.getRequestId(), calc, 1);
        } catch (RequestAlreadyProcessedException e) {
            doubleReturn = true;
        }
        check(doubleReturn, "Double return must throw RequestAlreadyProcessedException");
        pass("Member 2: Borrow lifecycle, FeeCalculator strategies & exceptions");

        BorrowRequest r2 = manager.createRequest(drafter, "Shivam", 3);
        manager.rejectRequest(r2.getRequestId(), drafter);
        check(r2.getStatus() == RequestStatus.REJECTED && drafter.getStatus() == ItemStatus.AVAILABLE,
                "Reject must restore availability");

        for (int i = 0; i < 20; i++) {
            BorrowRequest burst = manager.createRequest(calc, "User-" + i, 2);
            manager.rejectRequest(burst.getRequestId(), calc);
        }
        Thread.sleep(150);
        check(dispatcher.getAlertCount() >= 20, "NotificationDispatcherThread should drain alerts");

        manager.addLoadedRequest(new BorrowRequest(999, 1, "Scientific Calculator", "Late", 3,
                LocalDate.now().minusDays(10), LocalDate.now().minusDays(4), RequestStatus.APPROVED, 0.0));
        OverdueMonitorThread monitor = new OverdueMonitorThread(manager);
        monitor.scanOnce();
        check(monitor.getOverdueCount() == 1, "OverdueMonitorThread should detect 1 overdue request");
        check(manager.runParallelSettlementReport().contains("Rental Revenue: Rs.200.00"), "Parallel settlement failed");
        pass("Member 2: wait/notifyAll dispatcher, OverdueMonitor & ExecutorService");

        BorrowStorage storage = new BorrowStorage(tempDir.resolve("req.csv").toString(), tempDir.resolve("tx.csv").toString());
        storage.saveAll(manager);
        BorrowManager reloaded = new BorrowManager();
        check(storage.loadAll(reloaded) == manager.getAllRequests().size(), "Reloaded request count mismatch");
        check(reloaded.getRentalTransactions().size() == 1, "Reloaded RentalTransaction count mismatch");
        pass("Member 2: CSV persistence round-trip");

        dispatcher.stopDispatcher();
    }

    private static void testMember3PlatformAndLogin(Path tempDir) throws Exception {
        AuthManager auth = new AuthManager();
        auth.seedDefaultUsers();

        boolean badLogin = false;
        try {
            auth.login("shivam", "wrongpass");
        } catch (PlatformException e) {
            badLogin = true;
        }
        check(badLogin, "Wrong password must throw PlatformException");

        User admin = auth.login("admin", "admin123");
        check(admin.getRole() == User.Role.ADMIN && auth.isAdmin(), "Admin login failed");
        auth.logout();

        User reg = auth.registerStudent("ananya", "secret123", "Ananya Sharma");
        check(auth.login("ananya", "secret123").equals(reg) && !auth.isAdmin(), "Registered student login failed");
        pass("Member 3: Authentication, SHA-256 verification, registration & roles");

        ReviewManager reviews = new ReviewManager();
        IssueManager issues = new IssueManager();
        FeedbackManager feedback = new FeedbackManager();

        boolean badRating = false;
        try {
            reviews.addReviewValidated(1, 6, "Invalid");
        } catch (PlatformException e) {
            badRating = true;
        }
        check(badRating, "Rating > 5 must throw PlatformException");

        reviews.addReviewValidated(1, 5, "Great, very helpful!");
        reviews.addReviewValidated(1, 3, "Okay");
        check(reviews.getAverageRatingForItem(1).orElse(0) == 4.0, "Average rating failed");
        check(reviews.getRecentReviewsFirst().get(0).getRating() == 3, "ListIterator reverse failed");
        issues.createReportValidated(1, IssueType.DAMAGED, "Cover torn");
        feedback.addFeedbackValidated("Smooth workflow!");

        List<Item> items = List.of(
                new TextbookItem(1, "Algorithms", 15.0, 100.0, "CLRS"),
                new ElectronicsItem(2, "Arduino", 25.0, 200.0, "6M"),
                new DonationItem(3, "Lab Apron", ItemCategory.LAB, "Lab 1")
        );
        check(CategoryFilter.filterByCategory(items, "LAB").size() == 1, "CategoryFilter failed");
        check(ItemSearcher.searchByKeyword(items, "algo").size() == 1, "ItemSearcher failed");
        check(RatingFilter.filterByMinRating(reviews.getAllReviews(), 4).size() == 1, "RatingFilter failed");
        check(ItemSearcher.sortCopy(items, new ItemPriceComparator()).get(0).getId() == 3, "ItemPriceComparator failed");
        check(ItemSearcher.sortCopy(items, new ItemTitleComparator()).get(0).getTitle().equals("Algorithms"), "ItemTitleComparator failed");

        String summary = PlatformSummary.buildSummaryReport(items, null, 2, 1, 1);
        check(summary.contains("Lend/Donate: 2/1"), "PlatformSummary partitioning failed");
        pass("Member 3: Managers, generic filters, Comparators & Stream analytics");

        PlatformStorage storage = new PlatformStorage(
                tempDir.resolve("users.csv").toString(),
                tempDir.resolve("rev.csv").toString(),
                tempDir.resolve("iss.csv").toString(),
                tempDir.resolve("fb.csv").toString());
        storage.saveAll(auth, reviews, issues, feedback);
        Path txt = tempDir.resolve("report.txt");
        storage.exportTextReport(txt.toString(), summary);
        check(Files.exists(txt), "Report txt export missing");

        AuthManager auth2 = new AuthManager();
        ReviewManager rev2 = new ReviewManager();
        IssueManager iss2 = new IssueManager();
        FeedbackManager fb2 = new FeedbackManager();
        storage.loadAll(auth2, rev2, iss2, fb2);
        check(auth2.login("ananya", "secret123").getFullName().equals("Ananya Sharma"), "Reloaded user login failed");
        check(rev2.getAllReviews().get(0).getComment().equals("Great, very helpful!"), "CSV comment reload failed");

        storage.startAutoSave(() -> {});
        storage.stopAutoSave();
        pass("Member 3: PlatformStorage CSV/TXT & ScheduledExecutorService lifecycle");
    }

    private static void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        }
    }
}
