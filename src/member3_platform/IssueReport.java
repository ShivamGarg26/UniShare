package member3_platform;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class IssueReport {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final int reportId;
    private final int itemId;
    private final IssueType issueType;
    private final String description;
    private final LocalDateTime reportedAt;

    public IssueReport(int reportId, int itemId, IssueType issueType, String description) {
        this(reportId, itemId, issueType, description, LocalDateTime.now());
    }

    public IssueReport(int reportId, int itemId, IssueType issueType, String description, LocalDateTime reportedAt) {
        if (reportId <= 0 || itemId <= 0) throw new IllegalArgumentException("Report ID and Item ID must be positive.");
        if (issueType == null) throw new IllegalArgumentException("Issue type cannot be null.");
        if (description == null || description.trim().isEmpty()) throw new IllegalArgumentException("Description cannot be empty.");
        this.reportId = reportId;
        this.itemId = itemId;
        this.issueType = issueType;
        this.description = description.trim();
        this.reportedAt = reportedAt == null ? LocalDateTime.now() : reportedAt;
    }

    public int getReportId() { return reportId; }
    public int getItemId() { return itemId; }
    public IssueType getIssueType() { return issueType; }
    public String getDescription() { return description; }
    public LocalDateTime getReportedAt() { return reportedAt; }

    @Override
    public String toString() {
        return "Issue #" + reportId + " | Item #" + itemId + " | Type: " + issueType
                + " | Description: " + description + " (" + reportedAt.format(FMT) + ")";
    }
}
