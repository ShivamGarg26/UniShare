package member3_platform;

import member1_items.DonationItem;
import member1_items.Item;
import member1_items.ItemStatus;
import member1_items.LendItem;
import java.util.List;

public class PlatformSummary {
    public static void printSummary(List<Item> items, int totalReviews, int totalReports) {
        int total = items.size();
        int available = 0;
        int lendCount = 0;
        int donateCount = 0;

        for (Item item : items) {
            if (item.getStatus() == ItemStatus.AVAILABLE) {
                available++;
            }
            if (item instanceof LendItem) {
                lendCount++;
            } else if (item instanceof DonationItem) {
                donateCount++;
            }
        }

        System.out.println("\n--- Campus Platform Summary ---");
        System.out.println("Total Catalog Items: " + total);
        System.out.println("Available for Borrowing: " + available);
        System.out.println("Lend Items (Rental): " + lendCount);
        System.out.println("Donation Items (Free): " + donateCount);
        System.out.println("Total Student Reviews: " + totalReviews);
        System.out.println("Reported Issues: " + totalReports);
    }
}
