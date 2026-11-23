package member2_borrowing;

public class OverdueMonitorThread implements Runnable {
    private BorrowManager borrowManager;
    private volatile boolean running = true;

    public OverdueMonitorThread(BorrowManager borrowManager) {
        this.borrowManager = borrowManager;
    }

    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(10000);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    public void stopMonitoring() {
        running = false;
    }
}
