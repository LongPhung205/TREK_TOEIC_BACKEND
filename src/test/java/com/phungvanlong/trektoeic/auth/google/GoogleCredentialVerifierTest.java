package com.phungvanlong.trektoeic.auth.google;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.common.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoogleCredentialVerifierTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private KeyPair keyPair;
    private GoogleCredentialVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        verifier = new GoogleCredentialVerifier("web-client-id", mapper, keyId -> {
            if (!"test-key".equals(keyId)) throw new IllegalArgumentException("unknown key");
            return (java.security.interfaces.RSAPublicKey) keyPair.getPublic();
        });
    }

    @Test
    void verifiesSignatureAudienceIssuerAndVerifiedEmail() throws Exception {
        String token = token(Map.of("alg", "RS256", "kid", "test-key"), Map.of(
                "iss", "https://accounts.google.com", "aud", "web-client-id", "sub", "google-sub",
                "email", "User@Example.com", "email_verified", true, "name", "User Name",
                "picture", "https://example.com/picture.jpg", "iat", Instant.now().getEpochSecond(),
                "exp", Instant.now().plusSeconds(300).getEpochSecond()));

        GoogleIdentityClaims claims = verifier.verify(token);

        assertEquals("google-sub", claims.getSubject());
        assertEquals("user@example.com", claims.getEmail());
        assertEquals("User Name", claims.getFullName());
    }

    @Test
    void rejectsInvalidSignature() {
        assertThrows(AppException.class, () -> verifier.verify("eyJhbGciOiJSUzI1NiIsImtpZCI6InRlc3Qta2V5In0.eyJzdWIiOiJ4In0.bm90LWEtdmFsaWQtc2lnbmF0dXJl"));
    }

    @Test
    void rejectsUnverifiedEmail() throws Exception {
        String token = token(Map.of("alg", "RS256", "kid", "test-key"), Map.of(
                "iss", "accounts.google.com", "aud", "web-client-id", "sub", "google-sub",
                "email", "user@example.com", "email_verified", false,
                "iat", Instant.now().getEpochSecond(), "exp", Instant.now().plusSeconds(300).getEpochSecond()));
        assertThrows(AppException.class, () -> verifier.verify(token));
    }

    @Test
    void rejectsWrongAudienceAndExpiredCredential() throws Exception {
        String wrongAudience = token(Map.of("alg", "RS256", "kid", "test-key"), Map.of(
                "iss", "accounts.google.com", "aud", "another-client", "sub", "google-sub", "email", "user@example.com",
                "email_verified", true, "iat", Instant.now().getEpochSecond(), "exp", Instant.now().plusSeconds(300).getEpochSecond()));
        String expired = token(Map.of("alg", "RS256", "kid", "test-key"), Map.of(
                "iss", "accounts.google.com", "aud", "web-client-id", "sub", "google-sub", "email", "user@example.com",
                "email_verified", true, "iat", Instant.now().minusSeconds(600).getEpochSecond(), "exp", Instant.now().minusSeconds(1).getEpochSecond()));
        assertThrows(AppException.class, () -> verifier.verify(wrongAudience));
        assertThrows(AppException.class, () -> verifier.verify(expired));
    }

    private String token(Map<String, Object> header, Map<String, Object> claims) throws Exception {
        String unsigned = encode(mapper.writeValueAsBytes(header)) + "." + encode(mapper.writeValueAsBytes(claims));
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(keyPair.getPrivate());
        signer.update(unsigned.getBytes(StandardCharsets.US_ASCII));
        return unsigned + "." + encode(signer.sign());
    }

    private String encode(byte[] data) { return Base64.getUrlEncoder().withoutPadding().encodeToString(data); }
}
