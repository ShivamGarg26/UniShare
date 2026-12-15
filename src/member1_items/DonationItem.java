package member1_items;

import java.time.LocalDate;

public class DonationItem extends Item implements Donatable {
    private final String pickupLocation;

    public DonationItem(int id, String title, ItemCategory category, String pickupLocation) {
        this(id, title, category, "campus", pickupLocation, ItemStatus.AVAILABLE, LocalDate.now());
    }

    public DonationItem(int id, String title, ItemCategory category, String ownerUsername,
                        String pickupLocation, ItemStatus status, LocalDate listedDate) {
        super(id, title, category, ownerUsername, status, listedDate);
        if (pickupLocation == null || pickupLocation.trim().isEmpty()) {
            throw new IllegalArgumentException("Pickup location cannot be empty.");
        }
        this.pickupLocation = normalizeText(pickupLocation, "", 150, "Pickup location");
    }

    @Override
    public String getItemType() { return "DONATION"; }

    @Override
    public String getDetails() { return "Free Donation! Pickup at: " + pickupLocation; }

    @Override
    public double calculateLateFee(int daysLate) { return 0.0; }

    @Override
    public String getPickupLocation() { return pickupLocation; }
}
