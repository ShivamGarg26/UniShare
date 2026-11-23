package member3_platform;

import member1_items.*;
import member2_borrowing.*;

import java.util.Collections;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static Scanner scanner = new Scanner(System.in);
    private static ItemCatalog catalog = new ItemCatalog();
    private static BorrowManager borrowManager = new BorrowManager();
    private static ReviewManager reviewManager = new ReviewManager();
    private static IssueManager issueManager = new IssueManager();
    private static FeedbackManager feedbackManager = new FeedbackManager();
    private static Thread backgroundThread;
    private static OverdueMonitorThread overdueTask;

    public static void main(String[] args) {
        loadDefaultItems();

        overdueTask = new OverdueMonitorThread(borrowManager);
        backgroundThread = new Thread(overdueTask);
        backgroundThread.setDaemon(true);
        backgroundThread.start();

        ConsolePrinter.printHeader("UNISHARE: Campus Peer-to-Peer Sharing Network");

        boolean running = true;
        while (running) {
            printMenu();
            String choice = InputReader.readString(scanner, "Enter choice (1-11): ");

            try {
                switch (choice) {
                    case "1" -> showAvailableItems();
                    case "2" -> searchByCategory();
                    case "3" -> searchByTitle();
                    case "4" -> sortItemsByPrice();
                    case "5" -> listNewItem();
                    case "6" -> requestItem();
                    case "7" -> viewAndApproveRequests();
                    case "8" -> returnItem();
                    case "9" -> addReview();
                    case "10" -> showPlatformSummary();
                    case "11" -> {
                        overdueTask.stopMonitoring();
                        System.out.println("\nThank you for using UniShare. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("Invalid choice. Please enter a number between 1 and 11.");
                }
            } catch (ItemException | BorrowException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Notice: " + e.getMessage());
            }
        }
    }

    private static void loadDefaultItems() {
        catalog.addItem(new TextbookItem(1, "CLRS Algorithms Textbook", 15.0, 200.0, "Cormen"));
        catalog.addItem(new ElectronicsItem(2, "Casio FX-991EX Calculator", 20.0, 500.0, "1 Year"));
        catalog.addItem(new LabEquipmentItem(3, "White Lab Coat (Size L)", "Chemistry Lab 204", "Organic Chem Lab"));
        catalog.addItem(new ElectronicsItem(4, "Arduino Uno Starter Kit", 25.0, 400.0, "6 Months"));
        catalog.addItem(new StationeryItem(5, "Engineering Drawing Drafter", "Library Locker 12", "Good Condition"));
        catalog.addItem(new SportsItem(6, "Badminton Racket Set", 10.0, 150.0, "Badminton"));

        reviewManager.addReview(new Review(1, 5, "Excellent condition!"));
        issueManager.addReport(new IssueReport(1, 4, IssueType.MISSING_PARTS, "One jumper wire missing"));
    }

    private static void printMenu() {
        System.out.println("\n--------------------------------------------------");
        System.out.println("1. View Available Items");
        System.out.println("2. Search Items by Category");
        System.out.println("3. Search Items by Title Keyword");
        System.out.println("4. Sort Items by Rental Price (Comparator)");
        System.out.println("5. List a New Item (Lend or Donate)");
        System.out.println("6. Request to Borrow an Item");
        System.out.println("7. View & Approve Requests");
        System.out.println("8. Return an Item (Calculate Late Fee)");
        System.out.println("9. Add Review & Rating");
        System.out.println("10. Campus Platform Summary");
        System.out.println("11. Exit");
        System.out.println("--------------------------------------------------");
    }

    private static void showAvailableItems() {
        System.out.println("\n--- Available Campus Items ---");
        List<Item> all = catalog.getAllItems();
        boolean found = false;
        for (Item item : all) {
            if (item.getStatus() == ItemStatus.AVAILABLE) {
                System.out.println(item);
                found = true;
            }
        }
        if (!found) {
            System.out.println("No items currently available.");
        }
    }

    private static void searchByCategory() {
        String cat = InputReader.readString(scanner, "\nEnter category (TEXTBOOKS, ELECTRONICS, LAB, STATIONERY, SPORTS): ");
        List<Item> results = CategoryFilter.filterByCategory(catalog.getAllItems(), cat);
        System.out.println("\n--- Items in " + cat.toUpperCase() + " ---");
        ConsolePrinter.printItemsList(results);
    }

    private static void searchByTitle() {
        String kw = InputReader.readString(scanner, "\nEnter search keyword: ");
        List<Item> results = ItemSearcher.searchByKeyword(catalog.getAllItems(), kw);
        System.out.println("\n--- Matching Items ---");
        ConsolePrinter.printItemsList(results);
    }

    private static void sortItemsByPrice() {
        System.out.println("\n--- Items Sorted by Rental Price (Lowest First) ---");
        List<Item> sorted = new java.util.ArrayList<>(catalog.getAllItems());
        Collections.sort(sorted, new ItemPriceComparator());
        ConsolePrinter.printItemsList(sorted);
    }

    private static void listNewItem() {
        System.out.println("\n--- List a New Item ---");
        System.out.println("1. Lend Item (Rent at daily fee)");
        System.out.println("2. Donate Item (Free for students)");
        String type = InputReader.readString(scanner, "Select type (1 or 2): ");

        String title = InputReader.readString(scanner, "Item Title: ");
        String catStr = InputReader.readString(scanner, "Category (TEXTBOOKS, ELECTRONICS, LAB, STATIONERY, SPORTS): ");
        ItemCategory category;
        try {
            category = ItemCategory.valueOf(catStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            category = ItemCategory.TEXTBOOKS;
        }

        int id = catalog.getNextId();

        if ("1".equals(type)) {
            double rate = InputReader.readDouble(scanner, "Daily Rental Rate (Rs.): ");
            double deposit = InputReader.readDouble(scanner, "Security Deposit (Rs.): ");
            catalog.addItem(new LendItem(id, title, category, rate, deposit));
            System.out.println("Lend item added with ID #" + id);
        } else {
            String loc = InputReader.readString(scanner, "Campus Pickup Location: ");
            catalog.addItem(new DonationItem(id, title, category, loc));
            System.out.println("Donation item added with ID #" + id);
        }
    }

    private static void requestItem() throws ItemException, BorrowException {
        int id = InputReader.readInt(scanner, "\nEnter Item ID to borrow: ");
        Item selected = catalog.findById(id);

        int days = InputReader.readInt(scanner, "Enter duration (days): ");
        BorrowRequest req = borrowManager.createRequest(selected, days);
        System.out.println("Request submitted: " + req);
    }

    private static void viewAndApproveRequests() throws ItemException, BorrowException {
        System.out.println("\n--- Borrow Requests ---");
        List<BorrowRequest> list = borrowManager.getAllRequests();
        if (list.isEmpty()) {
            System.out.println("No requests found.");
            return;
        }

        for (BorrowRequest r : list) {
            System.out.println(r);
        }

        int reqId = InputReader.readInt(scanner, "\nEnter Request ID to approve (or 0 to cancel): ");
        if (reqId == 0) return;

        BorrowRequest req = borrowManager.getRequestById(reqId);
        if (req != null) {
            Item target = catalog.findById(req.getItemId());
            borrowManager.approveRequest(reqId, target);
            System.out.println("Request #" + reqId + " is now APPROVED.");
        } else {
            System.out.println("Request ID not found.");
        }
    }

    private static void returnItem() throws ItemException, BorrowException {
        System.out.println("\n--- Return an Item ---");
        int reqId = InputReader.readInt(scanner, "Enter Request ID: ");

        BorrowRequest req = borrowManager.getRequestById(reqId);
        if (req == null) {
            System.out.println("Request not found.");
            return;
        }

        Item target = catalog.findById(req.getItemId());
        int daysLate = InputReader.readInt(scanner, "How many days late is this return? (0 if on time): ");

        double fee = borrowManager.returnItem(reqId, target, daysLate);
        System.out.println("Item successfully returned!");
        if (fee > 0) {
            System.out.println("Late fee charged: Rs." + fee);
        } else {
            System.out.println("Returned on time. No late fee!");
        }
    }

    private static void addReview() {
        System.out.println("\n--- Add a Review ---");
        int id = InputReader.readInt(scanner, "Enter Item ID: ");
        int stars = InputReader.readInt(scanner, "Enter Rating (1 to 5 Stars): ");
        String comment = InputReader.readString(scanner, "Write a comment: ");

        Review rev = new Review(id, stars, comment);
        reviewManager.addReview(rev);
        System.out.println("Review recorded: " + rev);
    }

    private static void showPlatformSummary() {
        PlatformSummary.printSummary(catalog.getAllItems(), reviewManager.getAllReviews().size(), issueManager.getAllReports().size());
    }
}
