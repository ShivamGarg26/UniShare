package member3_platform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReviewManager {
    private List<Review> reviewList = new ArrayList<>();
    private Map<Integer, List<Review>> itemReviews = new HashMap<>();

    public void addReview(Review review) {
        reviewList.add(review);
        if (!itemReviews.containsKey(review.getItemId())) {
            itemReviews.put(review.getItemId(), new ArrayList<>());
        }
        itemReviews.get(review.getItemId()).add(review);
    }

    public List<Review> getReviewsForItem(int itemId) {
        return itemReviews.getOrDefault(itemId, new ArrayList<>());
    }

    public List<Review> getAllReviews() {
        return reviewList;
    }
}
