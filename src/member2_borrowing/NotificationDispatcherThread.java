package member2_borrowing;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Consumer thread draining NotificationBuffer via wait/notifyAll and logging alerts safely.
 */
public class NotificationDispatcherThread implements Runnable {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final NotificationBuffer buffer;
    private final List<String> deliveredAlerts = new ArrayList<>();
    private volatile boolean running = true;

    public NotificationDispatcherThread(NotificationBuffer buffer) {
        this.buffer = buffer;
    }

    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            String message = buffer.receiveNotification();
            if (message == null) {
                if (buffer.isClosed() || !running) break;
                continue;
            }
            String stamped = "[" + LocalTime.now().format(TIME_FMT) + "] " + message;
            synchronized (deliveredAlerts) {
                deliveredAlerts.add(stamped);
            }
        }
    }

    public List<String> getDeliveredAlerts() {
        synchronized (deliveredAlerts) {
            return Collections.unmodifiableList(new ArrayList<>(deliveredAlerts));
        }
    }

    public int getAlertCount() {
        synchronized (deliveredAlerts) {
            return deliveredAlerts.size();
        }
    }

    public void stopDispatcher() {
        running = false;
        buffer.close();
    }
}
