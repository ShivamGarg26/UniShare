package tests;

import member1_items.*;
import member2_borrowing.*;
import member3_platform.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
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
            testPlatformIntegrationAndDao(tempDir);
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
        check(catalog.filterItems(i -> i instanceof LendItem).size() == 3, "Predicate filterItems failed");
        check(catalog.findOptionalById(2).isPresent(), "findOptionalById failed");
        check(catalog.getRentalRateStats().getCount() == 3, "Rental rate stats failed");
        check(catalog.getActiveCategories().size() == 5, "Active categories TreeSet failed");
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

        JdbcConnection disabledJdbc = new JdbcConnection("", "", "");
        check(!disabledJdbc.isEnabled(), "Blank JDBC URL should default to CSV mode");
        check(disabledJdbc.inspectConnection().startsWith("JDBC Disabled"), "Disabled status mismatch");

        JdbcConnection unreachableJdbc = new JdbcConnection("jdbc:mysql://localhost:3306/unishare_db", "root", "wrong_pass_test");
        check(unreachableJdbc.inspectConnection().startsWith("CSV Fallback"), "Bad credentials should fall back to CSV");

        JdbcConnection liveJdbc = new JdbcConnection();
        String status = liveJdbc.inspectConnection();
        if (status.startsWith("Connected to")) {
            try (Connection conn = liveJdbc.getConnection()) {
                ItemDao dao = new ItemDao();
                dao.createTableIfNotExists(conn);
                check(dao.inspectTableMetadata(conn).contains("items("), "ResultSetMetaData failed");
            }
            pass("Member 1: Live MySQL JdbcConnection & ItemDao ResultSetMetaData");
        } else {
            check(status.startsWith("CSV Fallback"), "Unexpected JDBC fallback status: " + status);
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
        check(monitor.getLastScanSummary().contains("Overdue: 1"), "OverdueMonitorThread summary mismatch");
        check(manager.runParallelSettlementReport().contains("Rental Revenue: Rs.200.00"), "Parallel settlement failed");
        pass("Member 2: wait/notifyAll dispatcher, OverdueMonitor & ExecutorService");

        BorrowStorage storage = new BorrowStorage(tempDir.resolve("req.csv").toString(), tempDir.resolve("tx.csv").toString());
        storage.saveAll(manager);
        BorrowManager reloaded = new BorrowManager();
        check(storage.loadAll(reloaded) == manager.getAllRequests().size(), "Reloaded request count mismatch");
        check(reloaded.getRentalTransactions().size() == 1, "Reloaded RentalTransaction count mismatch");

        RequestQueue rq = new RequestQueue();
        rq.enqueue(new BorrowRequest(1, 1, "A", 10));
        rq.enqueue(new BorrowRequest(2, 2, "B", 2));
        check(rq.size() == 2 && !rq.isEmpty() && rq.peek().getRequestId() == 1, "RequestQueue FIFO failed");
        check(rq.getPrioritizedByDueDate().get(0).getRequestId() == 2 && rq.dequeue().getRequestId() == 1, "RequestQueue PriorityQueue failed");
        TransactionLedger<RentalTransaction> ledger = new TransactionLedger<>();
        ledger.record(new RentalTransaction(1, 1, 20.0, 5));
        check(ledger.size() == 1 && ledger.filter(t -> t.getTotalRentalCost() == 100.0).size() == 1, "TransactionLedger filter failed");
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
        check(reviews.getReviewsForItem(1).size() == 2, "getReviewsForItem failed");
        check(reviews.getAverageRatingForItem(1).orElse(0) == 4.0, "Average rating failed");
        check(reviews.getRecentReviewsFirst().get(0).getRating() == 3, "ListIterator reverse failed");
        issues.createReportValidated(1, IssueType.DAMAGED, "Cover torn");
        check(issues.getReportsByType(IssueType.DAMAGED).size() == 1, "getReportsByType failed");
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

    private static void testPlatformIntegrationAndDao(Path tempDir) throws Exception {
        Path svcDir = tempDir.resolve("svc_data");
        PlatformService svc = new PlatformService(new JdbcConnection("", "", ""), svcDir.toString());
        svc.start();
        try {
            svc.getAuthManager().login("shivam", "pass123");
            Item owned = svc.addItem(true, "Shivam Calc", ItemCategory.ELECTRONICS, 15.0, 100.0, "1Y");

            boolean selfBorrowBlocked = false;
            try { svc.borrowItem(owned.getId(), 3); }
            catch (BorrowException e) { selfBorrowBlocked = true; }
            check(selfBorrowBlocked, "Owner must not borrow their own item");

            boolean longTitleBlocked = false;
            try { svc.addItem(true, "T".repeat(151), ItemCategory.TEXTBOOKS, 10.0, 50.0, "Author"); }
            catch (InvalidItemException e) { longTitleBlocked = true; }
            check(longTitleBlocked, "Title > 150 chars must throw InvalidItemException");

            boolean longCommentBlocked = false;
            try { svc.getReviewManager().addReviewValidated(1, 5, "C".repeat(301)); }
            catch (PlatformException e) { longCommentBlocked = true; }
            check(longCommentBlocked, "Review > 300 chars must throw PlatformException");

            svc.getAuthManager().login("rahi", "pass123");
            BorrowRequest req = svc.borrowItem(owned.getId(), 5);
            check("rahi".equals(req.getBorrowerName()), "BorrowRequest should store borrower username");

            boolean nonAdminApproveBlocked = false;
            try { svc.processRequest(req.getRequestId(), true); }
            catch (BorrowException e) { nonAdminApproveBlocked = true; }
            check(nonAdminApproveBlocked, "Student must not approve borrow requests");

            svc.getAuthManager().login("admin", "admin123");
            svc.processRequest(req.getRequestId(), true);

            svc.getAuthManager().login("leeladhar", "pass123");
            boolean thirdPartyReturnBlocked = false;
            try { svc.returnBorrow(req.getRequestId(), 0); }
            catch (BorrowException e) { thirdPartyReturnBlocked = true; }
            check(thirdPartyReturnBlocked, "Unrelated user must not return another user's borrow");

            svc.getAuthManager().login("rahi", "pass123");
            svc.returnBorrow(req.getRequestId(), 0);

            svc.getAuthManager().login("shivam", "pass123");
            svc.removeItem(owned.getId());
            check(svc.getBorrowManager().findRequestOptional(req.getRequestId()).isEmpty(),
                    "Removing item should clean up its historical borrow requests");
            check(svc.getBorrowManager().getRentalTransactions().stream()
                    .noneMatch(tx -> tx.getRequestId() == req.getRequestId()),
                    "Removing item should clean up its transactions");
        } finally {
            svc.shutdown();
        }
        pass("Integration: Access control, SQL length bounds & item-delete cascade cleanup");

        // Verify partial CSV reload does not duplicate existing reviews/issues/feedback
        Path partialDir = tempDir.resolve("partial_data");
        PlatformStorage seedReviews = new PlatformStorage(
                partialDir.resolve("users.csv").toString(),
                partialDir.resolve("reviews.csv").toString(),
                partialDir.resolve("issues.csv").toString(),
                partialDir.resolve("feedback.csv").toString());
        AuthManager a = new AuthManager(); a.seedDefaultUsers();
        ReviewManager rm = new ReviewManager(); rm.addReview(new Review(1, 4, "Existing review"));
        IssueManager im = new IssueManager(); im.addReport(new IssueReport(1, 1, IssueType.OTHER, "Existing issue"));
        FeedbackManager fm = new FeedbackManager(); fm.addFeedback("Existing feedback");
        seedReviews.saveAll(a, rm, im, fm);

        PlatformService partialSvc = new PlatformService(new JdbcConnection("", "", ""), partialDir.toString());
        partialSvc.start();
        try {
            check(partialSvc.getCatalog().getAllItems().size() == 6, "Missing items.csv should seed 6 defaults");
            check(partialSvc.getReviewManager().getAllReviews().size() == 1, "Existing reviews.csv must not duplicate");
            check(partialSvc.getIssueManager().getAllReports().size() == 1, "Existing issues.csv must not duplicate");
            check(partialSvc.getFeedbackManager().getAllFeedback().size() == 1, "Existing feedback.csv must not duplicate");
        } finally {
            partialSvc.shutdown();
        }
        pass("Integration: Partial CSV reload preserves existing community data");

        // Live isolated MySQL CRUD, transaction rollback, and PlatformService sync test (when MySQL is reachable)
        String testDbUrl = "jdbc:mysql://localhost:3306/unishare_test_db?createDatabaseIfNotExist=true";
        JdbcConnection testJdbc = new JdbcConnection(testDbUrl, JdbcConnection.USERNAME, JdbcConnection.PASSWORD);
        if (testJdbc.inspectConnection().startsWith("Connected to")) {
            Path dbCsvDir = tempDir.resolve("db_csv");
            try {
                try (Connection conn = testJdbc.getConnection()) {
                    ItemDao itemDao = new ItemDao();
                    BorrowDao borrowDao = new BorrowDao();
                    itemDao.createTableIfNotExists(conn);
                    borrowDao.createTablesIfNotExists(conn);

                    TextbookItem t = new TextbookItem(1, "Test Book", "shivam", 12.0, 100.0, "Author", ItemStatus.AVAILABLE, LocalDate.now());
                    itemDao.upsertItem(conn, t);
                    check(itemDao.findAll(conn).size() == 1, "ItemDao findAll mismatch");

                    BorrowRequest br = new BorrowRequest(101, 1, "Test Book", "rahi", 5);
                    borrowDao.updateBorrowAndItemStatusAtomic(conn, br, ItemStatus.REQUESTED);
                    check(borrowDao.findAllRequests(conn).size() == 1, "BorrowDao atomic commit failed");

                    boolean rollbackTriggered = false;
                    try {
                        borrowDao.updateBorrowAndItemStatusAtomic(conn,
                                new BorrowRequest(102, 9999, "Missing", "rahi", 2), ItemStatus.REQUESTED);
                    } catch (SQLException e) {
                        rollbackTriggered = true;
                    }
                    check(rollbackTriggered, "FK constraint should trigger rollback");
                    check(borrowDao.findAllRequests(conn).size() == 1, "Rollback should preserve prior rows");

                    itemDao.deleteById(conn, 1);
                    check(itemDao.findAll(conn).isEmpty(), "ItemDao deleteById failed");
                    check(borrowDao.findAllRequests(conn).isEmpty(), "FK cascade delete should clear borrow_requests");
                }

                PlatformService dbSvc = new PlatformService(testJdbc, dbCsvDir.toString());
                dbSvc.start();
                try {
                    dbSvc.getAuthManager().login("admin", "admin123");
                    dbSvc.getReviewManager().addReviewValidated(1, 5, "Offline sync test review");
                    check("Synced to MySQL (6 items)".equals(dbSvc.syncAllToDatabase()), "syncAllToDatabase failed");
                    dbSvc.syncAllToDatabase(); // second call must not duplicate reviews
                } finally {
                    dbSvc.shutdown();
                }

                PlatformService reloadSvc = new PlatformService(testJdbc, dbCsvDir.toString());
                reloadSvc.start();
                try {
                    check(reloadSvc.getReviewManager().getAllReviews().size() == 2,
                            "Offline review sync should persist once without duplicates");
                } finally {
                    reloadSvc.shutdown();
                }
                pass("Integration: Live MySQL ItemDao/BorrowDao CRUD, FK cascade, rollback & review sync");
            } finally {
                try (Connection conn = testJdbc.getConnection(); Statement st = conn.createStatement()) {
                    st.execute("DROP DATABASE IF EXISTS unishare_test_db");
                } catch (SQLException ignored) {}
            }
        }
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
