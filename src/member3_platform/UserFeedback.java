package member3_platform;

public class UserFeedback {
    private int id;
    private String feedbackText;

    public UserFeedback(int id, String feedbackText) {
        this.id = id;
        this.feedbackText = feedbackText;
    }

    public int getId() { return id; }
    public String getFeedbackText() { return feedbackText; }

    @Override
    public String toString() {
        return "Feedback #" + id + ": \"" + feedbackText + "\"";
    }
}
