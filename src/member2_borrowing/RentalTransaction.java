package member2_borrowing;

import java.time.LocalDate;

public class RentalTransaction {
    private final int transactionId;
    private final int requestId;
    private final double dailyRate;
    private final int days;
    private final double totalRentalCost;
    private final LocalDate transactionDate;

    public RentalTransaction(int transactionId, int requestId, double dailyRate, int days) {
        this(transactionId, requestId, dailyRate, days, LocalDate.now());
    }

    public RentalTransaction(int transactionId, int requestId, double dailyRate, int days, LocalDate transactionDate) {
        this.transactionId = transactionId;
        this.requestId = requestId;
        this.dailyRate = dailyRate;
        this.days = days;
        this.totalRentalCost = dailyRate * days;
        this.transactionDate = transactionDate == null ? LocalDate.now() : transactionDate;
    }

    public int getTransactionId() { return transactionId; }
    public int getRequestId() { return requestId; }
    public double getDailyRate() { return dailyRate; }
    public int getDays() { return days; }
    public double getTotalRentalCost() { return totalRentalCost; }
    public LocalDate getTransactionDate() { return transactionDate; }

    public String generateReceipt() {
        return new StringBuilder()
                .append("Rental Receipt #").append(transactionId)
                .append(" | Request #").append(requestId)
                .append(" | ").append(days).append(" days @ Rs.").append(String.format("%.2f", dailyRate))
                .append("/day | Total: Rs.").append(String.format("%.2f", totalRentalCost))
                .append(" | Date: ").append(transactionDate)
                .toString();
    }

    @Override
    public String toString() { return generateReceipt(); }
}
