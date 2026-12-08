package member2_borrowing;

public class InvalidBorrowDurationException extends BorrowException {
    public InvalidBorrowDurationException(int days) {
        super("Invalid borrow duration: " + days + " days. Duration must be between 1 and 90 days.");
    }
}
