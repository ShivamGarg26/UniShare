package member1_items;

public class ElectronicsItem extends LendItem {
    private String warrantyInfo;

    public ElectronicsItem(int id, String title, double dailyRate, double deposit, String warrantyInfo) {
        super(id, title, ItemCategory.ELECTRONICS, dailyRate, deposit);
        this.warrantyInfo = warrantyInfo;
    }

    public String getWarrantyInfo() { return warrantyInfo; }

    @Override
    public String getDetails() {
        return super.getDetails() + " | Warranty: " + warrantyInfo;
    }
}
