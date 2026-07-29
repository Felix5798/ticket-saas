package org.example.security;

import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenStore {

    private static final long EXPIRE_MS = 24L * 60 * 60 * 1000;

    private final Map<String, Session> sessions = new ConcurrentHashMap<String, Session>();

    public String create(UserContext.LoginUser user) {
        cleanup();
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(user, System.currentTimeMillis() + EXPIRE_MS));
        return token;
    }

    public UserContext.LoginUser get(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        Session session = sessions.get(token);
        if (session == null) {
            return null;
        }
        if (session.expireAt < System.currentTimeMillis()) {
            sessions.remove(token);
            return null;
        }
        return session.user;
    }

    public void remove(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Session>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Session> entry = it.next();
            if (entry.getValue().expireAt < now) {
                it.remove();
            }
        }
    }

    private static class Session {
        private final UserContext.LoginUser user;
        private final long expireAt;

        private Session(UserContext.LoginUser user, long expireAt) {
            this.user = user;
            this.expireAt = expireAt;
        }
    }
}
