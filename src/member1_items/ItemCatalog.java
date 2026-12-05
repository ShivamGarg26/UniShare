package member1_items;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class ItemCatalog {
    private final CatalogRepository<Item> repository = new CatalogRepository<>();
    private final Set<String> uniqueKeys = new HashSet<>();
    private int nextIdCounter = 1;

    private String keyOf(Item item) {
        return item.getTitle().trim().toLowerCase() + "::" + item.getCategory().name();
    }

    public synchronized void addItem(Item item) {
        try {
            addItemChecked(item);
        } catch (InvalidItemException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    public synchronized void addItemChecked(Item item) throws InvalidItemException {
        if (item == null) throw new InvalidItemException("Item cannot be null.");
        String key = keyOf(item);
        if (uniqueKeys.contains(key)) {
            throw new InvalidItemException("Duplicate listing: '" + item.getTitle() + "' in " + item.getCategory());
        }
        repository.save(item);
        uniqueKeys.add(key);
        if (item.getId() >= nextIdCounter) nextIdCounter = item.getId() + 1;
    }

    public synchronized Item findById(int id) throws ItemNotFoundException { return repository.findById(id); }
    public synchronized Optional<Item> findOptionalById(int id) { return repository.findOptionalById(id); }

    public synchronized boolean removeItem(int id) throws ItemException {
        Item existing = repository.findById(id);
        boolean removed = repository.deleteById(id);
        if (removed) uniqueKeys.remove(keyOf(existing));
        return removed;
    }

    public synchronized List<Item> getAllItems() { return repository.findAll(); }

    public synchronized List<Item> getSortedById() {
        List<Item> copy = repository.findAll();
        Collections.sort(copy);
        return copy;
    }

    public synchronized List<Item> getAvailableItems() {
        return repository.filter(i -> i.getStatus() == ItemStatus.AVAILABLE);
    }

    public synchronized List<Item> filterItems(Predicate<Item> predicate) { return repository.filter(predicate); }

    public synchronized Map<ItemCategory, Long> getCategoryCounts() {
        return repository.findAll().stream().collect(Collectors.groupingBy(Item::getCategory, Collectors.counting()));
    }

    public synchronized DoubleSummaryStatistics getRentalRateStats() {
        return repository.findAll().stream().filter(LendItem.class::isInstance)
                .map(LendItem.class::cast).collect(Collectors.summarizingDouble(LendItem::getDailyRate));
    }

    public synchronized Set<ItemCategory> getActiveCategories() {
        return repository.findAll().stream().map(Item::getCategory).collect(Collectors.toCollection(TreeSet::new));
    }

    public String runAuditTask() throws InterruptedException, ExecutionException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Callable<String> task = () -> {
                List<Item> all = getAllItems();
                long avail = all.stream().filter(i -> i.getStatus() == ItemStatus.AVAILABLE).count();
                long borrowed = all.stream().filter(i -> i.getStatus() == ItemStatus.BORROWED).count();
                return String.format("[%s] Audit: Total=%d, Available=%d, Borrowed=%d, Avg Rate=Rs.%.2f",
                        Thread.currentThread().getName(), all.size(), avail, borrowed, getRentalRateStats().getAverage());
            };
            return executor.submit(task).get();
        } finally {
            executor.shutdown();
        }
    }

    public synchronized Iterator<Item> iterator() { return repository.iterator(); }
    public synchronized int getNextId() { return nextIdCounter; }

    public synchronized void clear() {
        repository.clear();
        uniqueKeys.clear();
        nextIdCounter = 1;
    }
}
