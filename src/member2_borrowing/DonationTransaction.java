package member2_borrowing;

public class DonationTransaction {
    private int donationId;
    private int requestId;
    private String pickupLocation;

    public DonationTransaction(int donationId, int requestId, String pickupLocation) {
        this.donationId = donationId;
        this.requestId = requestId;
        this.pickupLocation = pickupLocation;
    }

    public int getDonationId() { return donationId; }
    public int getRequestId() { return requestId; }
    public String getPickupLocation() { return pickupLocation; }

    @Override
    public String toString() {
        return "Donation Handover #" + donationId + " | Pickup: " + pickupLocation;
    }
}
