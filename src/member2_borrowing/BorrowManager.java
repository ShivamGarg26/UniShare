package member2_borrowing;

import member1_items.*;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class BorrowManager {
    private final List<BorrowRequest> requestList = new ArrayList<>();
    private final Map<Integer, BorrowRequest> requestMap = new LinkedHashMap<>();
    private final RequestQueue pendingQueue = new RequestQueue();
    private final TransactionLedger<RentalTransaction> rentalLedger = new TransactionLedger<>();
    private final TransactionLedger<DonationTransaction> donationLedger = new TransactionLedger<>();
    private final NotificationBuffer notificationBuffer = new NotificationBuffer();

    private final FeeCalculator standardFee = new StandardLateFeeCalculator();
    private final FeeCalculator discountFee = new DiscountLateFeeCalculator();
    private final FeeCalculator zeroFee = new ZeroFeeCalculator();
    private final Set<Integer> txIds = new HashSet<>();
    private int nextRequestId = 101, nextTxId = 1001;

    public BorrowRequest createRequest(Item item, int days) throws BorrowException, ItemAlreadyBorrowedException {
        return createRequest(item, "Campus Student", days);
    }

    public BorrowRequest createRequest(Item item, String borrowerName, int days)
            throws BorrowException, ItemAlreadyBorrowedException {
        BorrowRequest req;
        String alert;
        synchronized (this) {
            if (item == null) throw new BorrowException("Selected item cannot be null.");
            if (days <= 0 || days > 90) throw new InvalidBorrowDurationException(days);
            if (item.getStatus() != ItemStatus.AVAILABLE) throw new ItemAlreadyBorrowedException(item.getId());

            req = new BorrowRequest(nextRequestId++, item.getId(), item.getTitle(), borrowerName, days);
            requestList.add(req);
            requestMap.put(req.getRequestId(), req);
            pendingQueue.enqueue(req);
            item.setStatus(ItemStatus.REQUESTED);
            alert = "New request #" + req.getRequestId() + " by " + req.getBorrowerName() + " for '" + item.getTitle() + "'";
        }
        notificationBuffer.sendNotification(alert);
        return req;
    }

    public void approveRequest(int requestId, Item item) throws BorrowException {
        String alert = null;
        synchronized (this) {
            BorrowRequest req = requireRequest(requestId);
            if (req.getStatus() != RequestStatus.PENDING) throw new RequestAlreadyProcessedException(requestId, req.getStatus());
            if (item == null || item.getId() != req.getItemId()) throw new BorrowException("Mismatched item for request #" + requestId);

            req.setStatus(RequestStatus.APPROVED);
            pendingQueue.removeByRequestId(requestId);
            item.setStatus(ItemStatus.BORROWED);
            if (item instanceof LendItem lend) {
                int txId = nextTxId++;
                RentalTransaction tx = new RentalTransaction(txId, req.getRequestId(), lend.getDailyRate(), req.getBorrowDays());
                rentalLedger.record(tx);
                txIds.add(txId);
                alert = "Approved rental #" + req.getRequestId() + " -> " + tx.generateReceipt();
            } else if (item instanceof DonationItem don) {
                int txId = nextTxId++;
                DonationTransaction tx = new DonationTransaction(txId, req.getRequestId(), don.getPickupLocation());
                donationLedger.record(tx);
                txIds.add(txId);
                alert = "Approved donation #" + req.getRequestId() + " -> " + tx.generateReceipt();
            }
        }
        if (alert != null) notificationBuffer.sendNotification(alert);
    }

    public void rejectRequest(int requestId, Item item) throws BorrowException {
        String alert;
        synchronized (this) {
            BorrowRequest req = requireRequest(requestId);
            if (req.getStatus() != RequestStatus.PENDING) throw new RequestAlreadyProcessedException(requestId, req.getStatus());
            req.setStatus(RequestStatus.REJECTED);
            pendingQueue.removeByRequestId(requestId);
            if (item != null && item.getId() == req.getItemId()) item.setStatus(ItemStatus.AVAILABLE);
            alert = "Rejected request #" + requestId + " ('" + req.getItemTitle() + "')";
        }
        notificationBuffer.sendNotification(alert);
    }

    public double returnItem(int requestId, Item item, int daysLate) throws BorrowException {
        double fee;
        String alert;
        synchronized (this) {
            if (daysLate < 0) throw new BorrowException("Days late cannot be negative.");
            BorrowRequest req = requireRequest(requestId);
            if (req.getStatus() != RequestStatus.APPROVED) throw new RequestAlreadyProcessedException(requestId, req.getStatus());
            if (item == null || item.getId() != req.getItemId()) throw new BorrowException("Mismatched item for request #" + requestId);

            FeeCalculator calc = (item instanceof DonationItem) ? zeroFee : (req.getBorrowDays() >= 7 ? discountFee : standardFee);
            fee = calc.calculate((item instanceof LendItem l) ? l.getDailyRate() : 0.0, daysLate);
            req.setLateFee(fee);
            req.setStatus(RequestStatus.RETURNED);
            item.setStatus(ItemStatus.AVAILABLE);
            alert = String.format("Returned '%s' (Req #%d) | Late Fee: Rs.%.2f", item.getTitle(), requestId, fee);
        }
        notificationBuffer.sendNotification(alert);
        return fee;
    }

    private BorrowRequest requireRequest(int id) throws RequestNotFoundException {
        BorrowRequest req = requestMap.get(id);
        if (req == null) throw new RequestNotFoundException(id);
        return req;
    }

    public synchronized void removeRecordsForItem(int itemId) {
        Set<Integer> removedReqIds = new HashSet<>();
        Iterator<BorrowRequest> it = requestList.iterator();
        while (it.hasNext()) {
            BorrowRequest r = it.next();
            if (r.getItemId() == itemId) {
                removedReqIds.add(r.getRequestId());
                requestMap.remove(r.getRequestId());
                pendingQueue.removeByRequestId(r.getRequestId());
                it.remove();
            }
        }
        if (removedReqIds.isEmpty()) return;
        rentalLedger.removeIf(tx -> {
            if (removedReqIds.contains(tx.getRequestId())) { txIds.remove(tx.getTransactionId()); return true; }
            return false;
        });
        donationLedger.removeIf(tx -> {
            if (removedReqIds.contains(tx.getRequestId())) { txIds.remove(tx.getDonationId()); return true; }
            return false;
        });
    }

    public synchronized void addLoadedRequest(BorrowRequest req) {
        if (req == null || requestMap.containsKey(req.getRequestId())) return;
        requestList.add(req);
        requestMap.put(req.getRequestId(), req);
        if (req.getStatus() == RequestStatus.PENDING) pendingQueue.enqueue(req);
        if (req.getRequestId() >= nextRequestId) nextRequestId = req.getRequestId() + 1;
    }

    public synchronized void addLoadedRentalTransaction(RentalTransaction tx) {
        if (tx == null || !txIds.add(tx.getTransactionId())) return;
        rentalLedger.record(tx);
        if (tx.getTransactionId() >= nextTxId) nextTxId = tx.getTransactionId() + 1;
    }

    public synchronized void addLoadedDonationTransaction(DonationTransaction tx) {
        if (tx == null || !txIds.add(tx.getDonationId())) return;
        donationLedger.record(tx);
        if (tx.getDonationId() >= nextTxId) nextTxId = tx.getDonationId() + 1;
    }

    public synchronized void clearAll() {
        requestList.clear(); requestMap.clear(); pendingQueue.clear();
        rentalLedger.clear(); donationLedger.clear(); txIds.clear();
        nextRequestId = 101; nextTxId = 1001;
    }

    public synchronized List<BorrowRequest> getAllRequests() { return new ArrayList<>(requestList); }
    public synchronized List<BorrowRequest> getRequestsByStatus(RequestStatus s) { return requestList.stream().filter(r -> r.getStatus() == s).toList(); }
    public synchronized List<BorrowRequest> getPendingQueueSnapshot() { return pendingQueue.getPendingSnapshot(); }
    public synchronized List<BorrowRequest> getRequestsSortedByDueDate() {
        return requestList.stream().filter(r -> r.getStatus() == RequestStatus.PENDING || r.getStatus() == RequestStatus.APPROVED).sorted().toList();
    }
    public synchronized Map<RequestStatus, Long> getRequestCountsByStatus() {
        return requestList.stream().collect(Collectors.groupingBy(BorrowRequest::getStatus, Collectors.counting()));
    }
    public synchronized double calculateTotalRentalRevenue() { return rentalLedger.getAll().stream().mapToDouble(RentalTransaction::getTotalRentalCost).sum(); }
    public synchronized double calculateTotalLateFees() { return requestList.stream().mapToDouble(BorrowRequest::getLateFee).sum(); }
    public synchronized Optional<BorrowRequest> findRequestOptional(int id) { return Optional.ofNullable(requestMap.get(id)); }
    public List<RentalTransaction> getRentalTransactions() { return rentalLedger.getAll(); }
    public List<DonationTransaction> getDonationTransactions() { return donationLedger.getAll(); }
    public NotificationBuffer getNotificationBuffer() { return notificationBuffer; }

    public String runParallelSettlementReport() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<String> f1 = executor.submit(() -> "[" + Thread.currentThread().getName() + "] Requests: " + getRequestCountsByStatus());
            Future<String> f2 = executor.submit(() -> String.format("[%s] Rental Revenue: Rs.%.2f | Late Fees: Rs.%.2f | Donations: %d",
                    Thread.currentThread().getName(), calculateTotalRentalRevenue(), calculateTotalLateFees(), donationLedger.size()));
            return f1.get() + System.lineSeparator() + f2.get();
        } finally {
            executor.shutdown();
        }
    }
}
