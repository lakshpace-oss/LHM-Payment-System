package lhm.users;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract superclass for everyone who signs in (abstraction + inheritance).
 * Fields are private (encapsulation); the password is never stored in plain
 * text, only as a SHA-256 hash.
 */
public abstract class User {

    private final String userId;
    private final String name;
    private final String email;
    private final String passwordHash;
    private boolean authenticated;
    private final List<String> notifications = new ArrayList<>();

    protected User(String userId, String name, String email, String password) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId is required");
        }
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.passwordHash = hash(password);
    }

    /** Polymorphic: every subclass reports its own role. */
    public abstract Role getRole();

    /** Checks a password against the stored hash and signs the user in. */
    public boolean login(String password) {
        authenticated = hash(password).equals(passwordHash);
        return authenticated;
    }

    public void logout() {
        authenticated = false;
    }

    /** Called by Notification.send() - the user's inbox. */
    public void receiveNotification(String message) {
        notifications.add(message);
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    private static String hash(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    @Override
    public String toString() {
        return getRole() + " " + name + " (" + userId + ")";
    }
}
