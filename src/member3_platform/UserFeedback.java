package member3_platform;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class UserFeedback {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final int id;
    private final String feedbackText;
    private final LocalDateTime submittedAt;

    public UserFeedback(int id, String feedbackText) {
        this(id, feedbackText, LocalDateTime.now());
    }

    public UserFeedback(int id, String feedbackText, LocalDateTime submittedAt) {
        if (id <= 0) throw new IllegalArgumentException("Feedback ID must be positive.");
        if (feedbackText == null || feedbackText.trim().isEmpty()) throw new IllegalArgumentException("Feedback text cannot be empty.");
        String trimmed = feedbackText.trim();
        if (trimmed.length() > 300) throw new IllegalArgumentException("Feedback text must be at most 300 characters.");
        this.id = id;
        this.feedbackText = trimmed;
        this.submittedAt = (submittedAt == null ? LocalDateTime.now() : submittedAt).withNano(0);
    }

    public int getId() { return id; }
    public String getFeedbackText() { return feedbackText; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }

    @Override
    public String toString() {
        return "Feedback #" + id + ": \"" + feedbackText + "\" (" + submittedAt.format(FMT) + ")";
    }
}
