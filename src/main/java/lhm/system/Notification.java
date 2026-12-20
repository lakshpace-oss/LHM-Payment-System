package lhm.system;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.users.User;

/**
 * A message sent to the client and practitioner after a payment or a failure
 * (<<extend>> Send Payment Notification). Association Notification 0..* -- 1..* User.
 */
public class Notification {

    private final String notificationId;
    private final String message;
    private final LocalDate sentAt;
    private final List<User> recipients;

    public Notification(String notificationId, String message, LocalDate sentAt, List<User> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("A notification needs at least one recipient (1..*)");
        }
        this.notificationId = notificationId;
        this.message = message;
        this.sentAt = sentAt;
        this.recipients = new ArrayList<>(recipients);
    }

    public void send() {
        for (User user : recipients) {
            user.receiveNotification(message);
        }
    }

    public String getMessage() {
        return message;
    }

    public String getNotificationId() {
        return notificationId;
    }

    public LocalDate getSentAt() {
        return sentAt;
    }

    public List<User> getRecipients() {
        return Collections.unmodifiableList(recipients);
    }
}
