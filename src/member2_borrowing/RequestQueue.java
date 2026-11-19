package member2_borrowing;

import java.util.LinkedList;
import java.util.Queue;

public class RequestQueue {
    private Queue<BorrowRequest> queue = new LinkedList<>();

    public void enqueue(BorrowRequest request) {
        queue.offer(request);
    }

    public BorrowRequest dequeue() {
        return queue.poll();
    }

    public BorrowRequest peek() {
        return queue.peek();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public int size() {
        return queue.size();
    }
}
