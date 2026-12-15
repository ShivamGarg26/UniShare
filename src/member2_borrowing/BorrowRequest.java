package member2_borrowing;

import java.time.LocalDate;

public class BorrowRequest implements Comparable<BorrowRequest> {
    private final int requestId;
    private final int itemId;
    private final String itemTitle;
    private final String borrowerName;
    private final int borrowDays;
    private final LocalDate requestDate;
    private final LocalDate dueDate;
    private RequestStatus status;
    private double lateFee;

    public BorrowRequest(int requestId, int itemId, String itemTitle, int borrowDays) {
        this(requestId, itemId, itemTitle, "Campus Student", borrowDays);
    }

    public BorrowRequest(int requestId, int itemId, String itemTitle, String borrowerName, int borrowDays) {
        this(requestId, itemId, itemTitle, borrowerName, borrowDays,
                LocalDate.now(), LocalDate.now().plusDays(Math.max(1, borrowDays)), RequestStatus.PENDING, 0.0);
    }

    public BorrowRequest(int requestId, int itemId, String itemTitle, String borrowerName, int borrowDays,
                         LocalDate requestDate, LocalDate dueDate, RequestStatus status, double lateFee) {
        this.requestId = requestId;
        this.itemId = itemId;
        String cleanTitle = (itemTitle == null || itemTitle.trim().isEmpty()) ? "Item #" + itemId : itemTitle.trim();
        this.itemTitle = cleanTitle.length() > 150 ? cleanTitle.substring(0, 150) : cleanTitle;
        String cleanBorrower = (borrowerName == null || borrowerName.trim().isEmpty()) ? "Campus Student" : borrowerName.trim();
        if (cleanBorrower.length() > 100) throw new IllegalArgumentException("Borrower name must be at most 100 characters.");
        this.borrowerName = cleanBorrower;
        this.borrowDays = borrowDays;
        this.requestDate = requestDate == null ? LocalDate.now() : requestDate;
        this.dueDate = dueDate == null ? this.requestDate.plusDays(Math.max(1, borrowDays)) : dueDate;
        this.status = status == null ? RequestStatus.PENDING : status;
        this.lateFee = Math.max(0.0, lateFee);
    }

    public int getRequestId() { return requestId; }
    public int getItemId() { return itemId; }
    public String getItemTitle() { return itemTitle; }
    public String getBorrowerName() { return borrowerName; }
    public int getBorrowDays() { return borrowDays; }
    public LocalDate getRequestDate() { return requestDate; }
    public LocalDate getDueDate() { return dueDate; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public double getLateFee() { return lateFee; }
    public void setLateFee(double lateFee) { this.lateFee = lateFee; }
    public boolean isOverdue() { return status == RequestStatus.APPROVED && LocalDate.now().isAfter(dueDate); }

    @Override
    public int compareTo(BorrowRequest other) {
        int cmp = this.dueDate.compareTo(other.dueDate);
        return cmp != 0 ? cmp : Integer.compare(this.requestId, other.requestId);
    }

    @Override
    public String toString() {
        String base = String.format("Request #%d | Item #%d (%s) | %s | %d days | Due: %s | %s",
                requestId, itemId, itemTitle, borrowerName, borrowDays, dueDate, status);
        if (isOverdue()) base += " [OVERDUE]";
        if (lateFee > 0) base += String.format(" | Late Fee: Rs.%.2f", lateFee);
        return base;
    }
}
