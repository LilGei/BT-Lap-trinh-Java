package com.oism.auth;

import com.oism.application.service.AuthService;
import com.oism.domain.model.Role;
import com.oism.infrastructure.security.JwtIssuer;

import com.oism.infrastructure.security.CurrentUser;
import com.oism.infrastructure.security.JwtTokenService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** ChÃƒÂ¡Ã‚Â»Ã‚Â©ng minh token do BE1 (JwtIssuer) phÃƒÆ’Ã‚Â¡t ra Ãƒâ€žÃ¢â‚¬ËœÃƒâ€ Ã‚Â°ÃƒÂ¡Ã‚Â»Ã‚Â£c bÃƒÂ¡Ã‚Â»Ã¢â€žÂ¢ lÃƒÂ¡Ã‚Â»Ã‚Âc xÃƒÆ’Ã‚Â¡c thÃƒÂ¡Ã‚Â»Ã‚Â±c cÃƒÂ¡Ã‚Â»Ã‚Â§a BE3 (JwtTokenService) Ãƒâ€žÃ¢â‚¬ËœÃƒÂ¡Ã‚Â»Ã‚Âc Ãƒâ€žÃ¢â‚¬ËœÃƒÆ’Ã‚Âºng. */
class JwtIssuerCompatibilityTest {
    private static final String SECRET = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @Test
    void tokenIssuedByBe1IsParsedByBe3() {
        JwtIssuer issuer = new JwtIssuer(SECRET, 30);
        JwtTokenService parser = new JwtTokenService(SECRET);
        UUID userId = UUID.randomUUID(), tenantId = UUID.randomUUID();

        CurrentUser cu = parser.parse(issuer.issue(userId, tenantId, "STAFF"));

        assertEquals(userId, cu.userId());
        assertEquals(tenantId, cu.tenantId());
        assertEquals("STAFF", cu.role());
        assertEquals(1800, issuer.accessTtlSeconds());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String other = Base64.getEncoder().encodeToString("ffffffffffffffffffffffffffffffff".getBytes());
        String token = new JwtIssuer(other, 30).issue(UUID.randomUUID(), UUID.randomUUID(), "OWNER");
        assertThrows(JwtException.class, () -> new JwtTokenService(SECRET).parse(token));
    }

    @Test
    void shortSecretIsRefused() {
        String tooShort = Base64.getEncoder().encodeToString("short".getBytes());
        assertThrows(IllegalArgumentException.class, () -> new JwtIssuer(tooShort, 30));
    }

    @Test
    void refreshTokenHashIsStableHex64() {
        String h = AuthService.sha256("abc");
        assertEquals(64, h.length());
        assertEquals(h, AuthService.sha256("abc"));
        assertNotEquals(h, AuthService.sha256("abd"));
    }
}
