package member3_platform;

public class IssueReport {
    private int reportId;
    private int itemId;
    private IssueType issueType;
    private String description;

    public IssueReport(int reportId, int itemId, IssueType issueType, String description) {
        this.reportId = reportId;
        this.itemId = itemId;
        this.issueType = issueType;
        this.description = description;
    }

    public int getReportId() { return reportId; }
    public int getItemId() { return itemId; }
    public IssueType getIssueType() { return issueType; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return "Issue #" + reportId + " | Item #" + itemId + " | Type: " + issueType + " | Description: " + description;
    }
}
