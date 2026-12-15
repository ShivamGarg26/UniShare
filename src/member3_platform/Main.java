package member3_platform;

import member1_items.*;
import member2_borrowing.*;
import java.util.List;
import java.util.NoSuchElementException;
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
            try {
                String c = InputReader.readChoice(scanner, "Login", "Register Student", "Exit");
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
                else System.out.println("Enter 1-3.");
            } catch (NoSuchElementException e) { return false; }
            catch (PlatformException e) { System.out.println("Auth Error: " + e.getMessage()); }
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
                    case "1" -> {
                        switch (InputReader.readChoice(scanner, "Available Items", "Sort by Price", "Sort by Title", "Sort by ID")) {
                            case "1" -> ConsolePrinter.printItemsList(app.getCatalog().getAvailableItems());
                            case "2" -> ConsolePrinter.printItemsList(ItemSearcher.sortCopy(app.getCatalog().getAllItems(), new ItemPriceComparator()));
                            case "3" -> ConsolePrinter.printItemsList(ItemSearcher.sortCopy(app.getCatalog().getAllItems(), new ItemTitleComparator()));
                            case "4" -> ConsolePrinter.printItemsList(app.getCatalog().getSortedById());
                            default -> System.out.println("Enter 1-4.");
                        }
                    }
                    case "2" -> {
                        String opt = InputReader.readChoice(scanner, "By Category", "By Keyword");
                        if ("1".equals(opt)) ConsolePrinter.printItemsList(CategoryFilter.filterByCategory(app.getCatalog().getAllItems(), InputReader.readCategory(scanner, "Category: ").name()));
                        else if ("2".equals(opt)) ConsolePrinter.printItemsList(ItemSearcher.searchByKeyword(app.getCatalog().getAllItems(), InputReader.readNonEmptyString(scanner, "Keyword: ")));
                        else System.out.println("Enter 1-2.");
                    }
                    case "3" -> manageItem();
                    case "4" -> { ConsolePrinter.printItemsList(app.getCatalog().getAvailableItems()); System.out.println("Submitted: " + app.borrowItem(InputReader.readInt(scanner, "Item ID: "), InputReader.readInt(scanner, "Days (1-90): "))); }
                    case "5" -> processRequests();
                    case "6" -> {
                        List<BorrowRequest> active = app.getReturnableRequests();
                        ConsolePrinter.printList("No returnable active borrows found.", active);
                        if (!active.isEmpty()) System.out.printf("Returned! Late fee: Rs.%.2f%n", app.returnBorrow(InputReader.readInt(scanner, "Request ID: "), InputReader.readNonNegativeInt(scanner, "Days late (0 if on time): ")));
                    }
                    case "7" -> { ConsolePrinter.printList("No rental tx.", app.getBorrowManager().getRentalTransactions()); ConsolePrinter.printList("No donation tx.", app.getBorrowManager().getDonationTransactions()); ConsolePrinter.printList("No active requests.", app.getBorrowManager().getRequestsSortedByDueDate()); }
                    case "8" -> communityMenu();
                    case "9" -> analyticsAndMonitor();
                    case "10" -> { app.getAuthManager().logout(); return true; }
                    case "0" -> { return false; }
                    default -> System.out.println("Enter 0-10.");
                }
            } catch (NoSuchElementException e) { return false; }
            catch (Exception e) { System.out.println("Error: " + e.getMessage()); }
        }
        return true;
    }

    private static void manageItem() throws ItemException {
        String opt = InputReader.readChoice(scanner, "Add Lend Item", "Add Donation Item", "Remove Item");
        if ("3".equals(opt)) { app.removeItem(InputReader.readInt(scanner, "Item ID: ")); System.out.println("Item removed."); return; }
        if (!"1".equals(opt) && !"2".equals(opt)) { System.out.println("Enter 1-3."); return; }
        boolean lend = "1".equals(opt);
        String title = InputReader.readNonEmptyString(scanner, "Title: ");
        ItemCategory cat = InputReader.readCategory(scanner, "Category (TEXTBOOKS/ELECTRONICS/LAB/STATIONERY/SPORTS): ");
        double rate = lend ? InputReader.readPositiveDouble(scanner, "Daily Rate: ") : 0;
        double dep = lend ? InputReader.readNonNegativeDouble(scanner, "Deposit: ") : 0;
        String detail = switch (lend ? cat.name() : "DONATE") {
            case "DONATE" -> InputReader.readNonEmptyString(scanner, "Pickup Location: ");
            case "TEXTBOOKS" -> InputReader.readNonEmptyString(scanner, "Author: ");
            case "ELECTRONICS" -> InputReader.readNonEmptyString(scanner, "Warranty Info: ");
            case "SPORTS" -> InputReader.readNonEmptyString(scanner, "Sport Type: ");
            default -> "";
        };
        System.out.println("Added: " + app.addItem(lend, title, cat, rate, dep, detail));
    }

    private static void processRequests() throws ItemException, BorrowException {
        if (!app.getAuthManager().isAdmin()) { System.out.println("Admin access required to approve or reject requests."); return; }
        List<BorrowRequest> pending = app.getBorrowManager().getPendingQueueSnapshot();
        ConsolePrinter.printList("No pending requests.", pending);
        if (pending.isEmpty()) return;
        int reqId = InputReader.readInt(scanner, "Request ID (0 cancel): ");
        if (reqId == 0) return;
        String decision = InputReader.readChoice(scanner, "Approve", "Reject");
        if (!"1".equals(decision) && !"2".equals(decision)) { System.out.println("Enter 1 or 2."); return; }
        boolean approve = "1".equals(decision);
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
            default -> System.out.println("Enter 1-5.");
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
