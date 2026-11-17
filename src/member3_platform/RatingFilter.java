package member3_platform;

import java.util.ArrayList;
import java.util.List;

public class RatingFilter {
    public static List<Review> filterByMinRating(List<Review> reviews, int minRating) {
        List<Review> results = new ArrayList<>();
        for (Review r : reviews) {
            if (r.getRating() >= minRating) {
                results.add(r);
            }
        }
        return results;
    }
}
