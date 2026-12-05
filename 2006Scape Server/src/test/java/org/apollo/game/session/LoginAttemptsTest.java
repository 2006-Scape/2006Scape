package org.apollo.game.session;

import java.util.concurrent.TimeUnit;
import org.junit.Test;

import static org.junit.Assert.*;

public class LoginAttemptsTest {
    @Test public void boundsRetriesPerAccountAndPeerAndExpiresTheWindow() {
        LoginAttempts attempts = new LoginAttempts();
        for (int i = 0; i < 8; i++) assertTrue(attempts.allow("a/player", i));
        assertFalse(attempts.allow("a/player", 8));
        assertTrue(attempts.allow("b/player", 8));
        assertTrue(attempts.allow("a/other", 8));
        assertTrue(attempts.allow("a/player", TimeUnit.MINUTES.toNanos(1)));
        attempts.clear("a/player");
        for (int i = 0; i < 8; i++) assertTrue(attempts.allow("a/player", TimeUnit.MINUTES.toNanos(1) + i));
    }
}
