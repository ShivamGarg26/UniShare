package member3_platform;

import member1_items.*;
import member2_borrowing.BorrowManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class PlatformSummary {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void printSummary(List<Item> items, int totalReviews, int totalReports) {
        System.out.println(buildSummaryReport(items, null, totalReviews, totalReports, 0));
    }

    public static String buildSummaryReport(List<Item> items, BorrowManager borrowManager,
                                            int totalReviews, int totalReports, int totalFeedback) {
        Map<Boolean, List<Item>> byType = items.stream().collect(Collectors.partitioningBy(LendItem.class::isInstance));
        long avail = items.stream().filter(i -> i.getStatus() == ItemStatus.AVAILABLE).count();
        long req = items.stream().filter(i -> i.getStatus() == ItemStatus.REQUESTED).count();
        long bor = items.stream().filter(i -> i.getStatus() == ItemStatus.BORROWED).count();

        Map<ItemCategory, Long> catMap = items.stream()
                .collect(Collectors.groupingBy(Item::getCategory, TreeMap::new, Collectors.counting()));
        DoubleSummaryStatistics rateStats = byType.getOrDefault(true, List.of()).stream()
                .map(LendItem.class::cast).collect(Collectors.summarizingDouble(LendItem::getDailyRate));
        String cats = catMap.entrySet().stream().map(e -> e.getKey().name() + "=" + e.getValue()).collect(Collectors.joining(", "));

        StringBuilder sb = new StringBuilder("\n--- Campus Platform Analytics ---\n");
        sb.append("Generated : ").append(LocalDateTime.now().format(FMT)).append('\n');
        sb.append(String.format("Items     : %d (Avail:%d, Req:%d, Bor:%d) | Lend/Donate: %d/%d%n",
                items.size(), avail, req, bor, byType.getOrDefault(true, List.of()).size(), byType.getOrDefault(false, List.of()).size()));
        sb.append("Categories: ").append(cats.isEmpty() ? "None" : cats).append('\n');
        if (rateStats.getCount() > 0) {
            sb.append(String.format("Rates     : Min=Rs.%.2f | Avg=Rs.%.2f | Max=Rs.%.2f%n",
                    rateStats.getMin(), rateStats.getAverage(), rateStats.getMax()));
        }
        if (borrowManager != null) {
            sb.append("Requests  : ").append(borrowManager.getAllRequests().size()).append(" ").append(borrowManager.getRequestCountsByStatus()).append('\n');
            sb.append(String.format("Revenue   : Rs.%.2f | Late Fees: Rs.%.2f%n",
                    borrowManager.calculateTotalRentalRevenue(), borrowManager.calculateTotalLateFees()));
        }
        sb.append("Community : Reviews=").append(totalReviews).append(", Issues=").append(totalReports).append(", Feedback=").append(totalFeedback);
        return sb.toString();
    }
}
