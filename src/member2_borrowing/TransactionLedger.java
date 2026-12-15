package member2_borrowing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Generic ledger storing and filtering transaction records.
 */
public class TransactionLedger<T> {
    private final List<T> records = new ArrayList<>();

    public synchronized void record(T transaction) {
        if (transaction != null) {
            records.add(transaction);
        }
    }

    public synchronized List<T> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(records));
    }

    public synchronized List<T> filter(Predicate<? super T> condition) {
        return records.stream().filter(condition).toList();
    }

    public synchronized void removeIf(Predicate<? super T> condition) {
        records.removeIf(condition);
    }

    public synchronized void clear() {
        records.clear();
    }

    public synchronized int size() {
        return records.size();
    }
}
