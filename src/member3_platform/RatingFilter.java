package member3_platform;

import java.util.List;

public class RatingFilter {
    public static List<Review> filterByMinRating(List<Review> reviews, int minRating) {
        return ItemSearcher.filter(reviews, r -> r.getRating() >= minRating);
    }
}
