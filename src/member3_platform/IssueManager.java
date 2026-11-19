package member3_platform;

import java.util.ArrayList;
import java.util.List;

public class IssueManager {
    private List<IssueReport> reports = new ArrayList<>();

    public void addReport(IssueReport report) {
        reports.add(report);
    }

    public List<IssueReport> getAllReports() {
        return reports;
    }

    public int getNextId() {
        return reports.size() + 1;
    }
}
