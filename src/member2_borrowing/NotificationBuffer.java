package member2_borrowing;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Bounded producer-consumer buffer using wait() and notifyAll().
 */
public class NotificationBuffer {
    private final Queue<String> queue = new LinkedList<>();
    private final int capacity;
    private boolean closed = false;

    public NotificationBuffer() { this(16); }

    public NotificationBuffer(int capacity) { this.capacity = Math.max(1, capacity); }

    public synchronized void sendNotification(String msg) {
        if (msg == null || closed) return;
        while (queue.size() >= capacity && !closed) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        if (closed) return;
        queue.offer(msg);
        notifyAll();
    }

    public synchronized String receiveNotification() {
        while (queue.isEmpty() && !closed) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        if (queue.isEmpty()) return null;
        String received = queue.poll();
        notifyAll();
        return received;
    }

    public synchronized void close() {
        closed = true;
        notifyAll();
    }

    public synchronized boolean isClosed() { return closed; }
}
