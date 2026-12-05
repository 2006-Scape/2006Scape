package com.rs2.game.players;

import org.junit.Test;

import static org.junit.Assert.*;

public class PasswordStorageTest {
    @Test public void newCredentialsUseIndependentSaltsAndExactPasswords() {
        String first = PasswordStorage.hash("TestPassword123");
        String second = PasswordStorage.hash("TestPassword123");
        assertNotEquals(first, second);
        assertTrue(PasswordStorage.verify("TestPassword123", first));
        assertFalse(PasswordStorage.verify("testPassword123", first));
        assertFalse(PasswordStorage.verify(first, first));
    }

    @Test public void existingPasswordsWorkWithoutAcceptingStoredDigests() {
        String legacy = PasswordStorage.legacyHash("TestPassword123");
        assertTrue(PasswordStorage.verify("TestPassword123", legacy));
        assertFalse(PasswordStorage.verify(legacy, legacy));
        assertTrue(PasswordStorage.verify("testpassword123", "TestPassword123"));
        assertFalse(PasswordStorage.verify("TestPassword123", "pbkdf2-sha256$0$bad$invalid"));
    }
}
