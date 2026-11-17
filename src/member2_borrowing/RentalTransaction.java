package member2_borrowing;

public class RentalTransaction {
    private int transactionId;
    private int requestId;
    private double dailyRate;
    private int days;
    private double totalRentalCost;

    public RentalTransaction(int transactionId, int requestId, double dailyRate, int days) {
        this.transactionId = transactionId;
        this.requestId = requestId;
        this.dailyRate = dailyRate;
        this.days = days;
        this.totalRentalCost = dailyRate * days;
    }

    public int getTransactionId() { return transactionId; }
    public int getRequestId() { return requestId; }
    public double getTotalRentalCost() { return totalRentalCost; }

    @Override
    public String toString() {
        return "Transaction #" + transactionId + " for Request #" + requestId + " | Total Cost: Rs." + totalRentalCost;
    }
}
