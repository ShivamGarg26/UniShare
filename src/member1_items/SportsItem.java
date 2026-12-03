package member1_items;

import java.time.LocalDate;

public class SportsItem extends LendItem {
    private final String sportType;

    public SportsItem(int id, String title, double dailyRate, double deposit, String sportType) {
        this(id, title, "campus", dailyRate, deposit, sportType, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public SportsItem(int id, String title, String ownerUsername, double dailyRate, double deposit,
                      String sportType, ItemStatus status, LocalDate listedDate) {
        super(id, title, ItemCategory.SPORTS, ownerUsername, dailyRate, deposit, status, listedDate);
        this.sportType = (sportType == null || sportType.trim().isEmpty()) ? "General Sport" : sportType.trim();
    }

    public String getSportType() { return sportType; }

    @Override
    public String getDetails() { return super.getDetails() + " | Sport: " + sportType; }
}
