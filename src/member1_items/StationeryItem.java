package member1_items;

public class StationeryItem extends DonationItem {
    private String condition;

    public StationeryItem(int id, String title, String pickupLocation, String condition) {
        super(id, title, ItemCategory.STATIONERY, pickupLocation);
        this.condition = condition;
    }

    public String getCondition() { return condition; }

    @Override
    public String getDetails() {
        return super.getDetails() + " | Condition: " + condition;
    }
}
