package member1_items;

public class DonationItem extends Item implements Donatable {
    private String pickupLocation;

    public DonationItem(int id, String title, ItemCategory category, String pickupLocation) {
        super(id, title, category);
        this.pickupLocation = pickupLocation;
    }

    @Override
    public String getItemType() {
        return "DONATION";
    }

    @Override
    public String getDetails() {
        return "Free Donation! Pickup at: " + pickupLocation;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        return 0.0;
    }

    @Override
    public String getPickupLocation() { return pickupLocation; }
}
