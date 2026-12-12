package member3_platform;

import member1_items.*;
import member2_borrowing.*;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);
    private static final PlatformService app = new PlatformService();

    public static void main(String[] args) {
        app.start();
        ConsolePrinter.printHeader("UNISHARE: Campus Peer-to-Peer Sharing Network");
        System.out.println("Storage: " + app.getJdbc().getStatusMessage());
        while (true) {
            if (app.getAuthManager().getCurrentUser() == null && !loginLoop()) break;
            if (!menuLoop()) break;
        }
        app.shutdown();
        System.out.println("Goodbye! All data saved.");
    }

    private static boolean loginLoop() {
        while (app.getAuthManager().getCurrentUser() == null) {
            System.out.println("\nDemo -> Admin: admin/admin123 | Students: shivam/pass123, rahi/pass123, leeladhar/pass123");
            String c = InputReader.readChoice(scanner, "Login", "Register Student", "Exit");
            try {
                if ("1".equals(c)) {
                    System.out.println("Welcome, " + app.getAuthManager().login(
                            InputReader.readNonEmptyString(scanner, "Username: "), InputReader.readNonEmptyString(scanner, "Password: ")) + "!");
                    return true;
                } else if ("2".equals(c)) {
                    User u = app.getAuthManager().registerStudent(InputReader.readNonEmptyString(scanner, "Username: "),
                            InputReader.readNonEmptyString(scanner, "Password: "), InputReader.readNonEmptyString(scanner, "Full Name: "));
                    app.persistUser(u);
                    System.out.println("Registered @" + u.getUsername() + ". Please login.");
                } else if ("3".equals(c)) return false;
            } catch (PlatformException e) { System.out.println("Auth Error: " + e.getMessage()); }
        }
        return true;
    }

    private static boolean menuLoop() {
        while (app.getAuthManager().getCurrentUser() != null) {
            System.out.printf("%n[%s | Alerts:%d | Items:%d]%n",
                    app.getAuthManager().getCurrentUser(), app.getNotificationTask().getAlertCount(), app.getCatalog().getAllItems().size());
            System.out.print("""
                    1. View / Sort Items
                    2. Search / Filter Items
                    3. Add / Remove Item
                    4. Request to Borrow Item
                    5. Approve / Reject Requests [Admin]
                    6. Return Borrowed Item
                    7. Transactions & History
                    8. Reviews, Issues & Feedback
                    9. Analytics, Monitor & JDBC
                    10. Logout
                    0. Save & Exit
                    """);
            try {
                switch (InputReader.readString(scanner, "Choice: ")) {
                    case "1" -> ConsolePrinter.printItemsList(switch (InputReader.readChoice(scanner, "Available Items", "Sort by Price", "Sort by Title", "Sort by ID")) {
                        case "2" -> ItemSearcher.sortCopy(app.getCatalog().getAllItems(), new ItemPriceComparator());
                        case "3" -> ItemSearcher.sortCopy(app.getCatalog().getAllItems(), new ItemTitleComparator());
                        case "4" -> app.getCatalog().getSortedById();
                        default -> app.getCatalog().getAvailableItems();
                    });
                    case "2" -> ConsolePrinter.printItemsList("1".equals(InputReader.readChoice(scanner, "By Category", "By Keyword"))
                            ? CategoryFilter.filterByCategory(app.getCatalog().getAllItems(), InputReader.readCategory(scanner, "Category: ").name())
                            : ItemSearcher.searchByKeyword(app.getCatalog().getAllItems(), InputReader.readNonEmptyString(scanner, "Keyword: ")));
                    case "3" -> manageItem();
                    case "4" -> { ConsolePrinter.printItemsList(app.getCatalog().getAvailableItems()); System.out.println("Submitted: " + app.borrowItem(InputReader.readInt(scanner, "Item ID: "), InputReader.readInt(scanner, "Days (1-90): "))); }
                    case "5" -> processRequests();
                    case "6" -> {
                        List<BorrowRequest> active = app.getBorrowManager().getRequestsByStatus(RequestStatus.APPROVED);
                        ConsolePrinter.printList("No active borrowed items.", active);
                        if (!active.isEmpty()) System.out.printf("Returned! Late fee: Rs.%.2f%n", app.returnBorrow(InputReader.readInt(scanner, "Request ID: "), InputReader.readInt(scanner, "Days late (0 if on time): ")));
                    }
                    case "7" -> { ConsolePrinter.printList("No rental tx.", app.getBorrowManager().getRentalTransactions()); ConsolePrinter.printList("No donation tx.", app.getBorrowManager().getDonationTransactions()); ConsolePrinter.printList("No active requests.", app.getBorrowManager().getRequestsSortedByDueDate()); }
                    case "8" -> communityMenu();
                    case "9" -> analyticsAndMonitor();
                    case "10" -> { app.getAuthManager().logout(); return true; }
                    case "0" -> { return false; }
                    default -> System.out.println("Enter 0-10.");
                }
            } catch (Exception e) { System.out.println("Error: " + e.getMessage()); }
        }
        return true;
    }

    private static void manageItem() throws ItemException {
        String opt = InputReader.readChoice(scanner, "Add Lend Item", "Add Donation Item", "Remove Item");
        if ("3".equals(opt)) { app.removeItem(InputReader.readInt(scanner, "Item ID: ")); System.out.println("Item removed."); return; }
        boolean lend = "1".equals(opt);
        System.out.println("Added: " + app.addItem(lend, InputReader.readNonEmptyString(scanner, "Title: "),
                InputReader.readCategory(scanner, "Category (TEXTBOOKS/ELECTRONICS/LAB/STATIONERY/SPORTS): "),
                lend ? InputReader.readPositiveDouble(scanner, "Daily Rate: ") : 0,
                lend ? InputReader.readNonNegativeDouble(scanner, "Deposit: ") : 0,
                InputReader.readNonEmptyString(scanner, lend ? "Detail (Author/Warranty/Sport): " : "Pickup Location: ")));
    }

    private static void processRequests() throws ItemException, BorrowException {
        List<BorrowRequest> pending = app.getBorrowManager().getPendingQueueSnapshot();
        ConsolePrinter.printList("No pending requests.", pending);
        if (pending.isEmpty() || !app.getAuthManager().isAdmin()) return;
        int reqId = InputReader.readInt(scanner, "Request ID (0 cancel): ");
        if (reqId == 0) return;
        boolean approve = "1".equals(InputReader.readChoice(scanner, "Approve", "Reject"));
        app.processRequest(reqId, approve);
        System.out.println("Request #" + reqId + (approve ? " APPROVED." : " REJECTED."));
    }

    private static void communityMenu() throws ItemException, PlatformException {
        switch (InputReader.readChoice(scanner, "Add Review", "Filter Reviews", "Report Issue", "View Issues", "Submit Feedback")) {
            case "1" -> { int id = InputReader.readInt(scanner, "Item ID: "); app.getCatalog().findById(id); Review r = app.getReviewManager().addReviewValidated(id, InputReader.readIntInRange(scanner, "Stars (1-5): ", 1, 5), InputReader.readNonEmptyString(scanner, "Comment: ")); app.persistReview(r); System.out.println("Saved: " + r); }
            case "2" -> ConsolePrinter.printList("No matching reviews.", RatingFilter.filterByMinRating(app.getReviewManager().getAllReviews(), InputReader.readIntInRange(scanner, "Min Stars (1-5): ", 1, 5)));
            case "3" -> { int id = InputReader.readInt(scanner, "Item ID: "); app.getCatalog().findById(id); IssueReport rep = app.getIssueManager().createReportValidated(id, InputReader.readIssueType(scanner, "Type (DAMAGED/MISSING_PARTS/WRONG_ITEM/OTHER): "), InputReader.readNonEmptyString(scanner, "Description: ")); app.persistIssue(rep); System.out.println("Logged: " + rep); }
            case "4" -> ConsolePrinter.printList("No issues.", app.getIssueManager().getAllReports());
            case "5" -> { UserFeedback fb = app.getFeedbackManager().addFeedbackValidated(InputReader.readNonEmptyString(scanner, "Feedback: ")); app.persistFeedback(fb); System.out.println("Saved: " + fb); }
        }
    }

    private static void analyticsAndMonitor() throws Exception {
        String report = PlatformSummary.buildSummaryReport(app.getCatalog().getAllItems(), app.getBorrowManager(),
                app.getReviewManager().getAllReviews().size(), app.getIssueManager().getAllReports().size(), app.getFeedbackManager().getAllFeedback().size());
        System.out.println(report);
        System.out.println("\n" + app.getBorrowManager().runParallelSettlementReport());
        System.out.println(app.getCatalog().runAuditTask());
        app.getOverdueTask().scanOnce();
        System.out.println("Threads -> Overdue:" + app.getOverdueThread().getState() + " | Notify:" + app.getNotificationThread().getState());
        System.out.println("JDBC    -> " + app.inspectJdbcStatus());
        app.getPlatformStorage().exportTextReport("data/platform_report.txt", report);
        ConsolePrinter.printList("No alerts yet.", app.getNotificationTask().getDeliveredAlerts());
    }
}
