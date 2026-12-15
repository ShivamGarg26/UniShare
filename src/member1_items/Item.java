package member1_items;

import java.time.LocalDate;
import java.util.Objects;

public abstract class Item implements Comparable<Item> {
    private final int id;
    private final String title;
    private final ItemCategory category;
    private final String ownerUsername;
    private final LocalDate listedDate;
    private ItemStatus status;

    public Item(int id, String title, ItemCategory category) {
        this(id, title, category, "campus", ItemStatus.AVAILABLE, LocalDate.now());
    }

    public Item(int id, String title, ItemCategory category, String ownerUsername,
                ItemStatus status, LocalDate listedDate) {
        if (id <= 0 || title == null || title.trim().isEmpty() || category == null) {
            throw new IllegalArgumentException("Valid item ID, title, and category are required.");
        }
        String trimmedTitle = title.trim();
        if (trimmedTitle.length() > 150) {
            throw new IllegalArgumentException("Title must be at most 150 characters.");
        }
        this.id = id;
        this.title = trimmedTitle;
        this.category = category;
        this.ownerUsername = normalizeText(ownerUsername, "campus", 60, "Owner username");
        this.status = status == null ? ItemStatus.AVAILABLE : status;
        this.listedDate = listedDate == null ? LocalDate.now() : listedDate;
    }

    protected static String normalizeText(String value, String fallback, int maxLen, String fieldName) {
        String resolved = (value == null || value.trim().isEmpty()) ? fallback : value.trim();
        if (resolved.length() > maxLen) {
            throw new IllegalArgumentException(fieldName + " must be at most " + maxLen + " characters.");
        }
        return resolved;
    }

    public abstract String getItemType();
    public abstract String getDetails();
    public abstract double calculateLateFee(int daysLate);

    public int getId() { return id; }
    public String getTitle() { return title; }
    public ItemCategory getCategory() { return category; }
    public String getOwnerUsername() { return ownerUsername; }
    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { if (status != null) this.status = status; }
    public LocalDate getListedDate() { return listedDate; }

    @Override
    public int compareTo(Item other) { return Integer.compare(this.id, other.id); }

    @Override
    public boolean equals(Object obj) { return this == obj || (obj instanceof Item o && this.id == o.id); }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return new StringBuilder("[").append(id).append("] ").append(title)
                .append(" | ").append(getItemType()).append(" | ").append(category)
                .append(" | ").append(status).append(" | Owner: ").append(ownerUsername)
                .append(" | ").append(getDetails()).toString();
    }
}
