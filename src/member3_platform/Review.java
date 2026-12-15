package member3_platform;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Review {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final int itemId;
    private final int rating;
    private final String comment;
    private final LocalDateTime createdAt;

    public Review(int itemId, int rating, String comment) {
        this(itemId, rating, comment, LocalDateTime.now());
    }

    public Review(int itemId, int rating, String comment, LocalDateTime createdAt) {
        if (itemId <= 0) throw new IllegalArgumentException("Item ID must be positive.");
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Rating must be 1 to 5 stars.");
        if (comment == null || comment.trim().isEmpty()) throw new IllegalArgumentException("Comment cannot be empty.");
        String trimmed = comment.trim();
        if (trimmed.length() > 300) throw new IllegalArgumentException("Comment must be at most 300 characters.");
        this.itemId = itemId;
        this.rating = rating;
        this.comment = trimmed;
        this.createdAt = (createdAt == null ? LocalDateTime.now() : createdAt).withNano(0);
    }

    public int getItemId() { return itemId; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Item #" + itemId + " | " + rating + " Stars | \"" + comment + "\" (" + createdAt.format(FMT) + ")";
    }
}
