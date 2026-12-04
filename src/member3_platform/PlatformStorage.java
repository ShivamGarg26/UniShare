package member3_platform;

import member1_items.ItemStorage;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

/**
 * CSV persistence for users, reviews, issues, feedback, TXT export, and ScheduledExecutorService auto-save.
 */
public class PlatformStorage {
    private final Path usersPath, reviewsPath, issuesPath, feedbackPath;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "UniShare-HealthScheduler");
        t.setDaemon(true);
        return t;
    });

    public PlatformStorage(String usersFile, String reviewsFile, String issuesFile, String feedbackFile) {
        this.usersPath = Paths.get(usersFile);
        this.reviewsPath = Paths.get(reviewsFile);
        this.issuesPath = Paths.get(issuesFile);
        this.feedbackPath = Paths.get(feedbackFile);
    }

    public void startAutoSave(Runnable saveAction) {
        scheduler.scheduleAtFixedRate(saveAction, 30, 30, TimeUnit.SECONDS);
    }

    public void stopAutoSave() {
        scheduler.shutdown();
        try { if (!scheduler.awaitTermination(2, TimeUnit.SECONDS)) scheduler.shutdownNow(); }
        catch (InterruptedException e) { scheduler.shutdownNow(); Thread.currentThread().interrupt(); }
    }

    public void saveAll(AuthManager auth, ReviewManager reviews, IssueManager issues, FeedbackManager feedback) throws IOException {
        List<String[]> uRows = new ArrayList<>();
        for (User u : auth.getAllUsers()) uRows.add(new String[]{u.getUsername(), u.getPasswordHash(), u.getFullName(), u.getRole().name()});
        ItemStorage.writeCsv(usersPath, "username,passwordHash,fullName,role", uRows);

        List<String[]> rRows = new ArrayList<>();
        for (Review r : reviews.getAllReviews()) rRows.add(new String[]{String.valueOf(r.getItemId()), String.valueOf(r.getRating()), r.getComment(), r.getCreatedAt().toString()});
        ItemStorage.writeCsv(reviewsPath, "itemId,rating,comment,createdAt", rRows);

        List<String[]> iRows = new ArrayList<>();
        for (IssueReport ir : issues.getAllReports()) iRows.add(new String[]{String.valueOf(ir.getReportId()), String.valueOf(ir.getItemId()), ir.getIssueType().name(), ir.getDescription(), ir.getReportedAt().toString()});
        ItemStorage.writeCsv(issuesPath, "reportId,itemId,issueType,description,reportedAt", iRows);

        List<String[]> fRows = new ArrayList<>();
        for (UserFeedback fb : feedback.getAllFeedback()) fRows.add(new String[]{String.valueOf(fb.getId()), fb.getFeedbackText(), fb.getSubmittedAt().toString()});
        ItemStorage.writeCsv(feedbackPath, "id,feedbackText,submittedAt", fRows);
    }

    public void loadAll(AuthManager auth, ReviewManager reviews, IssueManager issues, FeedbackManager feedback) throws IOException {
        auth.clear();
        for (List<String> c : ItemStorage.readCsvRows(usersPath)) {
            if (c.size() >= 4) try { auth.addUser(new User(c.get(0), c.get(1), c.get(2), User.Role.valueOf(c.get(3).trim().toUpperCase()))); } catch (RuntimeException ignored) {}
        }
        if (auth.getAllUsers().isEmpty()) auth.seedDefaultUsers();

        reviews.clear();
        for (List<String> c : ItemStorage.readCsvRows(reviewsPath)) {
            if (c.size() >= 4) try { reviews.addReview(new Review(Integer.parseInt(c.get(0).trim()), Integer.parseInt(c.get(1).trim()), c.get(2).trim(), LocalDateTime.parse(c.get(3).trim()))); } catch (RuntimeException ignored) {}
        }
        issues.clear();
        for (List<String> c : ItemStorage.readCsvRows(issuesPath)) {
            if (c.size() >= 5) try { issues.addReport(new IssueReport(Integer.parseInt(c.get(0).trim()), Integer.parseInt(c.get(1).trim()), IssueType.valueOf(c.get(2).trim().toUpperCase()), c.get(3).trim(), LocalDateTime.parse(c.get(4).trim()))); } catch (RuntimeException ignored) {}
        }
        feedback.clear();
        for (List<String> c : ItemStorage.readCsvRows(feedbackPath)) {
            if (c.size() >= 3) try { feedback.addLoadedFeedback(new UserFeedback(Integer.parseInt(c.get(0).trim()), c.get(1).trim(), LocalDateTime.parse(c.get(2).trim()))); } catch (RuntimeException ignored) {}
        }
    }

    public void exportTextReport(String exportPath, String content) throws IOException {
        Path out = Paths.get(exportPath);
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        try (BufferedWriter w = Files.newBufferedWriter(out)) {
            w.write(content);
            w.newLine();
        }
    }
}
