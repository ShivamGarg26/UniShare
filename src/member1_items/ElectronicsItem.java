package member1_items;

import java.time.LocalDate;

public class ElectronicsItem extends LendItem {
    private final String warrantyInfo;

    public ElectronicsItem(int id, String title, double dailyRate, double deposit, String warrantyInfo) {
        this(id, title, "campus", dailyRate, deposit, warrantyInfo, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public ElectronicsItem(int id, String title, String ownerUsername, double dailyRate, double deposit,
                           String warrantyInfo, ItemStatus status, LocalDate listedDate) {
        super(id, title, ItemCategory.ELECTRONICS, ownerUsername, dailyRate, deposit, status, listedDate);
        this.warrantyInfo = (warrantyInfo == null || warrantyInfo.trim().isEmpty()) ? "Standard" : warrantyInfo.trim();
    }

    public String getWarrantyInfo() { return warrantyInfo; }

    @Override
    public String getDetails() { return super.getDetails() + " | Warranty: " + warrantyInfo; }
}
