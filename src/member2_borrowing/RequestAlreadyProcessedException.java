package member2_borrowing;

public class RequestAlreadyProcessedException extends BorrowException {
    public RequestAlreadyProcessedException(int reqId, RequestStatus status) {
        super("Request #" + reqId + " has already been processed with status: " + status);
    }
}
