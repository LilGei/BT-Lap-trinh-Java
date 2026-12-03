package com.oism.infrastructure.security;

import com.oism.application.dto.AuthUser.*;

import com.oism.domain.model.Role;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * PhÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡t hÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â nh access token. DÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¹ng CHUNG khoÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡ {@code oism.jwt.secret} (Base64, >= 32 byte) vÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»ÃƒÂ¢Ã¢â€šÂ¬Ã‚Âºi
 * {@link com.oism.security.JwtTokenService} (BE3 - phÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â­a xÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡c thÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â±c) nÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Âªn token phÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¡t ra ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€¦Ã‚Â¸ ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢y luÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â´n ÃƒÆ’Ã¢â‚¬Å¾ÃƒÂ¢Ã¢â€šÂ¬Ã‹Å“ÃƒÆ’Ã¢â‚¬Â Ãƒâ€šÃ‚Â°ÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚Â»Ãƒâ€šÃ‚Â£c filter chÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â¥p nhÃƒÆ’Ã‚Â¡Ãƒâ€šÃ‚ÂºÃƒâ€šÃ‚Â­n.
 * Claims: sub = userId, userId, tenantId, role (OWNER | STAFF | CASHIER).
 */
@Component
public class JwtIssuer {
    private final SecretKey key;
    private final long accessMinutes;

    public JwtIssuer(@Value("${oism.jwt.secret}") String secret,
                     @Value("${oism.jwt.access-minutes:30}") long accessMinutes) {
        byte[] bytes = Decoders.BASE64.decode(secret);
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes");
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessMinutes = accessMinutes;
    }

    public long accessTtlSeconds() { return accessMinutes * 60; }

    public String issue(UUID userId, UUID tenantId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("userId", userId.toString())
                .claim("tenantId", tenantId.toString())
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTtlSeconds())))
                .signWith(key)
                .compact();
    }
}
