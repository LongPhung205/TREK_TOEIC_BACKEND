package com.phungvanlong.trektoeic.security.jwt;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "jwtSecret",
                "mySuperSecretKeyForJwtTestingMustBeAtLeast32BytesLong!");
        ReflectionTestUtils.setField(tokenProvider, "accessTokenExpirationInMs", 900000L);
        ReflectionTestUtils.setField(tokenProvider, "refreshTokenExpirationInMs", 604800000L);
        ReflectionTestUtils.setField(tokenProvider, "rememberMeRefreshTokenExpirationInMs", 2592000000L);
        tokenProvider.init();
    }

    @Test
    void generateAccessToken_ShouldContainRequiredClaimsAndValidSignature() {
        String token = tokenProvider.generateAccessToken(1L, "student@trektoeic.com", RoleType.STUDENT, 0L);

        assertNotNull(token);
        assertTrue(tokenProvider.validateToken(token));

        Claims claims = tokenProvider.extractClaims(token);
        assertNotNull(claims);
        assertEquals("student@trektoeic.com", claims.getSubject());
        assertEquals("ACCESS", claims.get("tokenType", String.class));
        assertEquals("STUDENT", claims.get("role", String.class));
        assertEquals(1, ((Number) claims.get("userId")).longValue());
        assertTrue(tokenProvider.getRemainingTtl(token) > 0);
    }

    @Test
    void generateRefreshToken_ShouldContainTokenTypeRefreshAndJti() {
        String refreshToken = tokenProvider.generateRefreshToken("student@trektoeic.com", false);

        assertNotNull(refreshToken);
        assertTrue(tokenProvider.validateToken(refreshToken));

        Claims claims = tokenProvider.extractClaims(refreshToken);
        assertNotNull(claims);
        assertEquals("student@trektoeic.com", claims.getSubject());
        assertEquals("REFRESH", claims.get("tokenType", String.class));
        assertNotNull(claims.getId()); // UUID jti
    }
}
