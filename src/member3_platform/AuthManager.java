package member3_platform;

import java.util.*;

public class AuthManager {
    private final Map<String, User> users = new LinkedHashMap<>();
    private User currentUser;

    public synchronized void seedDefaultUsers() {
        if (!users.isEmpty()) return;
        try {
            addUser(User.createWithPlainPassword("admin", "admin123", "Campus Admin", User.Role.ADMIN));
            addUser(User.createWithPlainPassword("shivam", "pass123", "Shivam Garg", User.Role.STUDENT));
            addUser(User.createWithPlainPassword("rahi", "pass123", "Rahi", User.Role.STUDENT));
            addUser(User.createWithPlainPassword("leeladhar", "pass123", "Leeladhar", User.Role.STUDENT));
        } catch (PlatformException ignored) {
        }
    }

    public synchronized User registerStudent(String username, String password, String fullName) throws PlatformException {
        if (username == null || username.trim().length() < 3) throw new PlatformException("Username must be at least 3 chars.");
        String key = username.trim().toLowerCase();
        if (key.length() > 60) throw new PlatformException("Username must be at most 60 chars.");
        if (fullName != null && fullName.trim().length() > 100) throw new PlatformException("Full name must be at most 100 chars.");
        if (users.containsKey(key)) throw new PlatformException("Username '" + key + "' already exists.");
        User user = User.createWithPlainPassword(key, password, fullName, User.Role.STUDENT);
        users.put(key, user);
        return user;
    }

    public synchronized User login(String username, String password) throws PlatformException {
        User user = username == null ? null : users.get(username.trim().toLowerCase());
        if (user == null || !user.verifyPassword(password)) throw new PlatformException("Invalid username or password.");
        currentUser = user;
        return user;
    }

    public synchronized void logout() { currentUser = null; }
    public synchronized User getCurrentUser() { return currentUser; }
    public synchronized boolean isAdmin() { return currentUser != null && currentUser.getRole() == User.Role.ADMIN; }
    public synchronized void addUser(User user) { if (user != null) users.put(user.getUsername(), user); }
    public synchronized List<User> getAllUsers() { return new ArrayList<>(users.values()); }
    public synchronized void clear() { users.clear(); currentUser = null; }
}
