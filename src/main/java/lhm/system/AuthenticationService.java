package lhm.system;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lhm.ocl.Ocl;
import lhm.users.User;

/**
 * Verifies credentials (<<include>> Authenticate User) and locks an account
 * after repeated failures (alternative flow A1).
 *
 * OCL BR02: context AuthenticationService::authenticate(userId : String, password : String) : Boolean
 *           post: self.failedAttempts(userId) >= 3 implies self.isLocked(userId)
 *           post: self.isLocked(userId) implies result = false
 */
public class AuthenticationService {

    public static final int MAX_ATTEMPTS = 3;

    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Integer> failedAttempts = new HashMap<>();
    private final Set<String> lockedAccounts = new HashSet<>();

    public void register(User user) {
        users.put(user.getUserId(), user);
    }

    public boolean authenticate(String userId, String password) {
        User user = users.get(userId);
        if (user == null || isLocked(userId)) {
            return false;
        }
        boolean ok = user.login(password);
        if (ok) {
            failedAttempts.put(userId, 0);
        } else {
            int attempts = failedAttempts.getOrDefault(userId, 0) + 1;
            failedAttempts.put(userId, attempts);
            if (attempts >= MAX_ATTEMPTS) {
                lockAccount(userId);
            }
        }
        // post-condition BR02
        Ocl.check(getFailedAttempts(userId) < MAX_ATTEMPTS || isLocked(userId), "BR02",
                "Account " + userId + " must be locked after " + MAX_ATTEMPTS + " failed attempts");
        return ok;
    }

    public void lockAccount(String userId) {
        lockedAccounts.add(userId);
    }

    public boolean isLocked(String userId) {
        return lockedAccounts.contains(userId);
    }

    public int getFailedAttempts(String userId) {
        return failedAttempts.getOrDefault(userId, 0);
    }

    public User getUser(String userId) {
        return users.get(userId);
    }
}
