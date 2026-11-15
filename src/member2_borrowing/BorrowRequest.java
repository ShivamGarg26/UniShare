package member2_borrowing;

public class BorrowRequest {
    private int requestId;
    private int itemId;
    private String itemTitle;
    private int borrowDays;
    private RequestStatus status;
    private double lateFee;

    public BorrowRequest(int requestId, int itemId, String itemTitle, int borrowDays) {
        this.requestId = requestId;
        this.itemId = itemId;
        this.itemTitle = itemTitle;
        this.borrowDays = borrowDays;
        this.status = RequestStatus.PENDING;
        this.lateFee = 0.0;
    }

    public int getRequestId() { return requestId; }
    public int getItemId() { return itemId; }
    public String getItemTitle() { return itemTitle; }
    public int getBorrowDays() { return borrowDays; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public double getLateFee() { return lateFee; }
    public void setLateFee(double lateFee) { this.lateFee = lateFee; }

    @Override
    public String toString() {
        return "Request #" + requestId + " | Item: " + itemTitle +
                " | Duration: " + borrowDays + " days | Status: " + status +
                (lateFee > 0 ? " | Late Fee: Rs." + lateFee : "");
    }
}
