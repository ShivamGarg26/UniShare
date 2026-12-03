package member1_items;

import java.time.LocalDate;

public class StationeryItem extends DonationItem {
    private final String condition;

    public StationeryItem(int id, String title, String pickupLocation, String condition) {
        this(id, title, "campus", pickupLocation, condition, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public StationeryItem(int id, String title, String ownerUsername, String pickupLocation, String condition,
                          ItemStatus status, LocalDate listedDate) {
        super(id, title, ItemCategory.STATIONERY, ownerUsername, pickupLocation, status, listedDate);
        this.condition = (condition == null || condition.trim().isEmpty()) ? "Good" : condition.trim();
    }

    public String getCondition() { return condition; }

    @Override
    public String getDetails() { return super.getDetails() + " | Condition: " + condition; }
}
