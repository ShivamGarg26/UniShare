package member3_platform;

import java.util.ArrayList;
import java.util.List;

public class FeedbackManager {
    private final List<UserFeedback> feedbackList = new ArrayList<>();
    private int nextIdCounter = 1;

    public synchronized void addFeedback(String text) {
        try {
            addFeedbackValidated(text);
        } catch (PlatformException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    public synchronized UserFeedback addFeedbackValidated(String text) throws PlatformException {
        if (text == null || text.trim().isEmpty()) throw new PlatformException("Feedback message cannot be blank.");
        if (text.trim().length() > 300) throw new PlatformException("Feedback message must be at most 300 characters.");
        UserFeedback fb = new UserFeedback(nextIdCounter++, text);
        feedbackList.add(fb);
        return fb;
    }

    public synchronized void addLoadedFeedback(UserFeedback fb) {
        if (fb == null) return;
        feedbackList.add(fb);
        if (fb.getId() >= nextIdCounter) nextIdCounter = fb.getId() + 1;
    }

    public synchronized List<UserFeedback> getAllFeedback() { return new ArrayList<>(feedbackList); }

    public synchronized void clear() {
        feedbackList.clear();
        nextIdCounter = 1;
    }
}
