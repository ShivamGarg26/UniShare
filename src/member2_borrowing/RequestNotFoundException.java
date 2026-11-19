package member2_borrowing;

public class RequestNotFoundException extends BorrowException {
    public RequestNotFoundException(int reqId) {
        super("Borrow request #" + reqId + " was not found.");
    }
}
