package member1_items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic bounded repository for catalog items.
 */
public class CatalogRepository<T extends Item> implements Iterable<T> {
    private final List<T> items = new ArrayList<>();
    private final Map<Integer, T> indexById = new HashMap<>();

    public synchronized void save(T entity) throws InvalidItemException {
        if (entity == null) throw new InvalidItemException("Cannot store a null item.");
        if (indexById.containsKey(entity.getId())) {
            throw new InvalidItemException("Duplicate item ID #" + entity.getId() + " already exists.");
        }
        items.add(entity);
        indexById.put(entity.getId(), entity);
    }

    public synchronized Optional<T> findOptionalById(int id) {
        return Optional.ofNullable(indexById.get(id));
    }

    public synchronized T findById(int id) throws ItemNotFoundException {
        T found = indexById.get(id);
        if (found == null) throw new ItemNotFoundException(id);
        return found;
    }

    public synchronized boolean deleteById(int id) throws ItemException {
        T target = findById(id);
        if (target.getStatus() != ItemStatus.AVAILABLE) throw new ItemAlreadyBorrowedException(id);
        Iterator<T> it = items.iterator();
        while (it.hasNext()) {
            if (it.next().getId() == id) {
                it.remove();
                indexById.remove(id);
                return true;
            }
        }
        return false;
    }

    public synchronized List<T> findAll() { return new ArrayList<>(items); }

    public synchronized List<T> filter(Predicate<? super T> predicate) {
        return items.stream().filter(predicate).toList();
    }

    public synchronized void clear() {
        items.clear();
        indexById.clear();
    }

    @Override
    public synchronized Iterator<T> iterator() {
        return new ArrayList<>(items).iterator();
    }
}
