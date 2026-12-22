package pl.edu.agh.pkb.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void hashedPasswordMatchesOnlyTheOriginalPassword() {
        String stored = PasswordHasher.hash("demo123");

        assertTrue(PasswordHasher.matches("demo123", stored));
        assertFalse(PasswordHasher.matches("demo124", stored));
        assertFalse(PasswordHasher.matches("", stored));
    }

    @Test
    void samePasswordProducesDifferentHashesBecauseOfSalt() {
        assertNotEquals(PasswordHasher.hash("demo123"), PasswordHasher.hash("demo123"));
    }

    @Test
    void storedHashDoesNotContainThePlainPassword() {
        assertFalse(PasswordHasher.hash("demo123").contains("demo123"));
    }

    @Test
    void malformedOrMissingInputNeverMatches() {
        assertFalse(PasswordHasher.matches("demo123", null));
        assertFalse(PasswordHasher.matches(null, PasswordHasher.hash("demo123")));
        assertFalse(PasswordHasher.matches("demo123", "plain-text"));
        assertFalse(PasswordHasher.matches("demo123", "x:y:z"));
    }

    @Test
    void emptyPasswordCannotBeHashed() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(""));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
    }
}
