package member3_platform;

import java.util.ArrayList;
import java.util.List;

public class IssueManager {
    private final List<IssueReport> reports = new ArrayList<>();
    private int nextIdCounter = 1;

    public synchronized void addReport(IssueReport report) {
        if (report == null) return;
        reports.add(report);
        if (report.getReportId() >= nextIdCounter) nextIdCounter = report.getReportId() + 1;
    }

    public synchronized IssueReport createReportValidated(int itemId, IssueType type, String description)
            throws PlatformException {
        if (type == null) throw new PlatformException("Issue type is required.");
        if (description == null || description.trim().isEmpty()) throw new PlatformException("Issue description cannot be blank.");
        if (description.trim().length() > 300) throw new PlatformException("Issue description must be at most 300 characters.");
        IssueReport report = new IssueReport(getNextId(), itemId, type, description);
        addReport(report);
        return report;
    }

    public synchronized List<IssueReport> getReportsByType(IssueType type) {
        return reports.stream().filter(r -> r.getIssueType() == type).toList();
    }

    public synchronized List<IssueReport> getAllReports() { return new ArrayList<>(reports); }
    public synchronized int getNextId() { return nextIdCounter; }

    public synchronized void clear() {
        reports.clear();
        nextIdCounter = 1;
    }
}
