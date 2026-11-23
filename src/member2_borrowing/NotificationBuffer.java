package member2_borrowing;

public class NotificationBuffer {
    private String message;
    private boolean hasMessage = false;

    public synchronized void sendNotification(String msg) {
        while (hasMessage) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        this.message = msg;
        this.hasMessage = true;
        notify();
    }

    public synchronized String receiveNotification() {
        while (!hasMessage) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        String received = this.message;
        this.hasMessage = false;
        notify();
        return received;
    }
}
