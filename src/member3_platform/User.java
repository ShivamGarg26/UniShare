package member3_platform;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class User {
    public enum Role { STUDENT, ADMIN }

    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final Role role;

    public User(String username, String passwordHash, String fullName, Role role) {
        if (username == null || username.trim().isEmpty() || passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("Username and password are required.");
        }
        String normalizedUser = username.trim().toLowerCase();
        String normalizedName = (fullName == null || fullName.trim().isEmpty()) ? normalizedUser : fullName.trim();
        if (normalizedUser.length() > 60) throw new IllegalArgumentException("Username must be at most 60 characters.");
        if (normalizedName.length() > 100) throw new IllegalArgumentException("Full name must be at most 100 characters.");
        this.username = normalizedUser;
        this.passwordHash = passwordHash.trim();
        this.fullName = normalizedName;
        this.role = role == null ? Role.STUDENT : role;
    }

    public static User createWithPlainPassword(String username, String rawPassword, String fullName, Role role) throws PlatformException {
        if (rawPassword == null || rawPassword.length() < 4) throw new PlatformException("Password must be at least 4 characters.");
        return new User(username, hashPassword(rawPassword), fullName, role);
    }

    public static String hashPassword(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public boolean verifyPassword(String rawPassword) { return rawPassword != null && passwordHash.equals(hashPassword(rawPassword)); }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }

    @Override
    public String toString() { return fullName + " (@" + username + ", " + role + ")"; }
}
