package member3_platform;

import java.util.ArrayList;
import java.util.List;

public class FeedbackManager {
    private List<UserFeedback> feedbackList = new ArrayList<>();

    public void addFeedback(String text) {
        int id = feedbackList.size() + 1;
        feedbackList.add(new UserFeedback(id, text));
    }

    public List<UserFeedback> getAllFeedback() {
        return feedbackList;
    }
}
