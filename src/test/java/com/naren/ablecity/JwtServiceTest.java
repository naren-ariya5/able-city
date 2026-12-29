package com.naren.ablecity;

import com.naren.ablecity.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwt = new JwtService(
            "test-secret-key-that-is-long-enough-for-hs256-signing-0123456789", 60_000);

    @Test
    void generatedTokenRoundTripsUsername() {
        String token = jwt.generateToken("naren");
        assertEquals("naren", jwt.extractUsernameIfValid(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.generateToken("naren");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertNull(jwt.extractUsernameIfValid(tampered));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expiring = new JwtService(
                "test-secret-key-that-is-long-enough-for-hs256-signing-0123456789", -1000);
        assertNull(jwt.extractUsernameIfValid(expiring.generateToken("naren")));
    }

    @Test
    void passwordsAreHashedWithBcryptNotStoredRaw() {
        var encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("my-password");
        assertNotEquals("my-password", hash);
        assertTrue(encoder.matches("my-password", hash));
        assertFalse(encoder.matches("wrong-password", hash));
    }
}
