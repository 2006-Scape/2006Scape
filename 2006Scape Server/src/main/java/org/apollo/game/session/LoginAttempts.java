package org.apollo.game.session;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Bounds repeated credential checks for a single account and peer. */
final class LoginAttempts {
    private static final int MAX_KEYS = 4096;
    private static final int LIMIT = 8;
    private static final long WINDOW = TimeUnit.MINUTES.toNanos(1);

    private final Map<String, Window> attempts = new LinkedHashMap<>(128, .75f, true);

    synchronized boolean allow(String key, long now) {
        Window window = attempts.get(key);
        if (window != null && now - window.start < WINDOW) {
            if (window.count >= LIMIT) return false;
            window.count++;
            return true;
        }
        attempts.put(key, new Window(now));
        if (attempts.size() > MAX_KEYS) {
            Iterator<String> keys = attempts.keySet().iterator();
            keys.next();
            keys.remove();
        }
        return true;
    }

    synchronized void clear(String key) {
        attempts.remove(key);
    }

    private static final class Window {
        final long start;
        int count = 1;
        Window(long start) { this.start = start; }
    }
}
