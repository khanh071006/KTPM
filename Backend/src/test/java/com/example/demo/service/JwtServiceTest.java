package com.example.demo.service;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Bảo mật JWT: khóa ký không còn ghi cứng, token ký bằng khóa khác hoặc đã hết hạn bị từ chối. */
class JwtServiceTest {

    /** Khóa cũ từng ghi cứng trong application.properties và JwtService (đã công khai trên GitHub). */
    private static final String OLD_PUBLIC_KEY = "89XwhTIZQTUxRtrWNOd2mcFdhqMIXlCwaL12lW36jnw=";
    private static final String TEST_KEY = "dGVzdC1rZXktY2h1LWR1bmctY2hvLWp1bml0LTMyLWJ5dGU=";

    @Test
    void tokenRoundTripWithConfiguredKey() {
        JwtService jwt = new JwtService(TEST_KEY, 60_000);

        String token = jwt.generateToken("p1", "ROLE_USER");

        assertEquals("p1", jwt.extractUsername(token));
        assertEquals("ROLE_USER", jwt.extractRole(token));
    }

    @Test
    void tokenSignedWithOldPublicKeyIsRejected() {
        String forged = new JwtService(OLD_PUBLIC_KEY, 60_000).generateToken("admin", "ROLE_ADMIN");
        JwtService jwt = new JwtService(TEST_KEY, 60_000);

        assertThrows(SignatureException.class, () -> jwt.extractUsername(forged));
    }

    @Test
    void blankSecretUsesRandomKeyPerInstance() {
        JwtService first = new JwtService("", 60_000);
        JwtService second = new JwtService(null, 60_000);

        String token = first.generateToken("admin", "ROLE_ADMIN");

        assertEquals("admin", first.extractUsername(token));
        assertThrows(SignatureException.class, () -> second.extractUsername(token));
    }

    @Test
    void expirationComesFromConfiguration() {
        JwtService jwt = new JwtService(TEST_KEY, -1_000);

        String token = jwt.generateToken("p1", "ROLE_USER");

        assertThrows(ExpiredJwtException.class, () -> jwt.extractUsername(token));
    }
}
