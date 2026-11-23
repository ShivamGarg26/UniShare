package member2_borrowing;

import member1_items.Item;
import member1_items.ItemStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BorrowManager {
    private List<BorrowRequest> requestList = new ArrayList<>();
    private Map<Integer, BorrowRequest> activeMap = new HashMap<>();
    private RequestQueue pendingQueue = new RequestQueue();
    private NotificationBuffer notificationBuffer = new NotificationBuffer();
    private int nextId = 101;

    public synchronized BorrowRequest createRequest(Item item, int days) throws BorrowException {
        if (days <= 0) {
            throw new InvalidBorrowDurationException(days);
        }
        if (item.getStatus() != ItemStatus.AVAILABLE) {
            throw new BorrowException("Item #" + item.getId() + " is not available.");
        }

        BorrowRequest req = new BorrowRequest(nextId++, item.getId(), item.getTitle(), days);
        requestList.add(req);
        pendingQueue.enqueue(req);
        activeMap.put(req.getRequestId(), req);

        item.setStatus(ItemStatus.REQUESTED);

        notificationBuffer.sendNotification("New request created for item: " + item.getTitle());

        return req;
    }

    public synchronized void approveRequest(int requestId, Item item) throws BorrowException {
        BorrowRequest req = activeMap.get(requestId);
        if (req == null) {
            throw new RequestNotFoundException(requestId);
        }
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new RequestAlreadyProcessedException(requestId, req.getStatus());
        }

        req.setStatus(RequestStatus.APPROVED);
        item.setStatus(ItemStatus.BORROWED);
    }

    public synchronized double returnItem(int requestId, Item item, int daysLate) throws BorrowException {
        BorrowRequest req = activeMap.get(requestId);
        if (req == null) {
            throw new RequestNotFoundException(requestId);
        }
        if (req.getStatus() != RequestStatus.APPROVED) {
            throw new BorrowException("Cannot return request #" + requestId + " because it is not currently APPROVED.");
        }

        double fee = item.calculateLateFee(daysLate);
        req.setLateFee(fee);
        req.setStatus(RequestStatus.RETURNED);
        activeMap.remove(requestId);

        item.setStatus(ItemStatus.AVAILABLE);
        return fee;
    }

    public List<BorrowRequest> getAllRequests() {
        return requestList;
    }

    public BorrowRequest getRequestById(int id) {
        return activeMap.get(id);
    }

    public NotificationBuffer getNotificationBuffer() {
        return notificationBuffer;
    }
}
