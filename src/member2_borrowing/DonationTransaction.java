package member2_borrowing;

import java.time.LocalDate;

public class DonationTransaction {
    private final int donationId;
    private final int requestId;
    private final String pickupLocation;
    private final LocalDate handoverDate;

    public DonationTransaction(int donationId, int requestId, String pickupLocation) {
        this(donationId, requestId, pickupLocation, LocalDate.now());
    }

    public DonationTransaction(int donationId, int requestId, String pickupLocation, LocalDate handoverDate) {
        this.donationId = donationId;
        this.requestId = requestId;
        this.pickupLocation = pickupLocation;
        this.handoverDate = handoverDate == null ? LocalDate.now() : handoverDate;
    }

    public int getDonationId() { return donationId; }
    public int getRequestId() { return requestId; }
    public String getPickupLocation() { return pickupLocation; }
    public LocalDate getHandoverDate() { return handoverDate; }

    public String generateReceipt() {
        return new StringBuilder()
                .append("Donation Handover #").append(donationId)
                .append(" | Request #").append(requestId)
                .append(" | Pickup: ").append(pickupLocation)
                .append(" | Date: ").append(handoverDate)
                .toString();
    }

    @Override
    public String toString() { return generateReceipt(); }
}
