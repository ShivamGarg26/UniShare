package member3_platform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.OptionalDouble;

public class ReviewManager {
    private final List<Review> reviewList = new ArrayList<>();
    private final Map<Integer, List<Review>> itemReviews = new HashMap<>();

    public synchronized void addReview(Review review) {
        if (review == null) return;
        reviewList.add(review);
        itemReviews.computeIfAbsent(review.getItemId(), k -> new ArrayList<>()).add(review);
    }

    public synchronized Review addReviewValidated(int itemId, int rating, String comment) throws PlatformException {
        if (rating < 1 || rating > 5) throw new PlatformException("Rating must be between 1 and 5 stars.");
        if (comment == null || comment.trim().isEmpty()) throw new PlatformException("Review comment cannot be blank.");
        if (comment.trim().length() > 300) throw new PlatformException("Review comment must be at most 300 characters.");
        Review rev = new Review(itemId, rating, comment);
        addReview(rev);
        return rev;
    }

    public synchronized List<Review> getReviewsForItem(int itemId) {
        return new ArrayList<>(itemReviews.getOrDefault(itemId, List.of()));
    }

    public synchronized OptionalDouble getAverageRatingForItem(int itemId) {
        return getReviewsForItem(itemId).stream().mapToInt(Review::getRating).average();
    }

    public synchronized List<Review> getRecentReviewsFirst() {
        List<Review> reversed = new ArrayList<>();
        ListIterator<Review> it = reviewList.listIterator(reviewList.size());
        while (it.hasPrevious()) reversed.add(it.previous());
        return reversed;
    }

    public synchronized List<Review> getAllReviews() { return new ArrayList<>(reviewList); }

    public synchronized void clear() {
        reviewList.clear();
        itemReviews.clear();
    }
}
