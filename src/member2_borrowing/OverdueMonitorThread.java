package member2_borrowing;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Daemon monitor thread scanning approved requests for overdue items.
 */
public class OverdueMonitorThread implements Runnable {
    private final BorrowManager borrowManager;
    private final Set<Integer> notifiedOverdueIds = new HashSet<>();
    private volatile boolean running = true;
    private volatile int overdueCount = 0;
    private volatile String lastScanSummary = "Not scanned yet.";

    public OverdueMonitorThread(BorrowManager borrowManager) {
        this.borrowManager = borrowManager;
    }

    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            scanOnce();
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public synchronized void scanOnce() {
        List<BorrowRequest> approved = borrowManager.getRequestsByStatus(RequestStatus.APPROVED);
        int currentOverdue = 0;
        for (BorrowRequest req : approved) {
            if (req.isOverdue()) {
                currentOverdue++;
                if (notifiedOverdueIds.add(req.getRequestId())) {
                    borrowManager.getNotificationBuffer().sendNotification(
                            "OVERDUE ALERT: Request #" + req.getRequestId() + " (" + req.getItemTitle()
                                    + ") was due on " + req.getDueDate());
                }
            }
        }
        overdueCount = currentOverdue;
        lastScanSummary = "Active Approved: " + approved.size() + " | Overdue: " + currentOverdue;
    }

    public int getOverdueCount() { return overdueCount; }
    public String getLastScanSummary() { return lastScanSummary; }
    public void stopMonitoring() { running = false; }
}
