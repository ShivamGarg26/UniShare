package member2_borrowing;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;

public class RequestQueue {
    private final Queue<BorrowRequest> queue = new LinkedList<>();

    public synchronized void enqueue(BorrowRequest request) {
        if (request != null) queue.offer(request);
    }

    public synchronized BorrowRequest dequeue() { return queue.poll(); }

    public synchronized BorrowRequest peek() { return queue.peek(); }

    public synchronized boolean removeByRequestId(int requestId) {
        Iterator<BorrowRequest> it = queue.iterator();
        while (it.hasNext()) {
            if (it.next().getRequestId() == requestId) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    public synchronized List<BorrowRequest> getPendingSnapshot() {
        return new ArrayList<>(queue);
    }

    public synchronized List<BorrowRequest> getPrioritizedByDueDate() {
        PriorityQueue<BorrowRequest> pq = new PriorityQueue<>(queue);
        List<BorrowRequest> ordered = new ArrayList<>();
        while (!pq.isEmpty()) ordered.add(pq.poll());
        return ordered;
    }

    public synchronized void clear() { queue.clear(); }
    public synchronized boolean isEmpty() { return queue.isEmpty(); }
    public synchronized int size() { return queue.size(); }
}
