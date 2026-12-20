package lhm.system;

import java.time.LocalDateTime;

/** Audit record of one payment action by one user (TransactionLog 0..* -- 1 User). */
public class TransactionLog {

    private final String logId;
    private final String userId;
    private final String action;
    private final LocalDateTime timestamp;

    public TransactionLog(String logId, String userId, String action) {
        this.logId = logId;
        this.userId = userId;
        this.action = action;
        this.timestamp = LocalDateTime.now();
    }

    public String getLogId() {
        return logId;
    }

    public String getUserId() {
        return userId;
    }

    public String getAction() {
        return action;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("%-6s %-8s %s", logId, userId, action);
    }
}
