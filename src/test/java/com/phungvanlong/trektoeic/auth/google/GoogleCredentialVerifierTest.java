package com.phungvanlong.trektoeic.auth.google;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.common.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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

    @Test
    void refreshesCachedJwksWhenGoogleIntroducesANewKeyId() throws Exception {
        KeyPair rotatedKeyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        HttpClient client = mock(HttpClient.class);
        HttpResponse<String> firstResponse = jwksResponse("old-key", keyPair);
        HttpResponse<String> rotatedResponse = jwksResponse("old-key", keyPair, "new-key", rotatedKeyPair);
        doReturn(firstResponse, rotatedResponse).when(client).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
        GoogleCredentialVerifier.GoogleJwkProvider provider = new GoogleCredentialVerifier.GoogleJwkProvider(mapper, client);

        provider.getKey("old-key");
        assertEquals(rotatedKeyPair.getPublic(), provider.getKey("new-key"));

        verify(client, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    private HttpResponse<String> jwksResponse(String keyId, KeyPair pair, Object... rotatedKey) throws Exception {
        StringBuilder json = new StringBuilder("{\"keys\":[");
        appendJwk(json, keyId, pair);
        for (int i = 0; i < rotatedKey.length; i += 2) {
            json.append(',');
            appendJwk(json, (String) rotatedKey[i], (KeyPair) rotatedKey[i + 1]);
        }
        json.append("]}");
        @SuppressWarnings("unchecked") HttpResponse<String> response = mock(HttpResponse.class);
        org.mockito.Mockito.when(response.statusCode()).thenReturn(200);
        org.mockito.Mockito.when(response.body()).thenReturn(json.toString());
        org.mockito.Mockito.when(response.headers()).thenReturn(HttpHeaders.of(
                Map.of("Cache-Control", List.of("max-age=3600")), (name, value) -> true));
        return response;
    }

    private void appendJwk(StringBuilder json, String keyId, KeyPair pair) {
        java.security.interfaces.RSAPublicKey publicKey = (java.security.interfaces.RSAPublicKey) pair.getPublic();
        json.append("{\"kty\":\"RSA\",\"kid\":\"").append(keyId)
                .append("\",\"n\":\"").append(encode(unsigned(publicKey.getModulus().toByteArray())))
                .append("\",\"e\":\"").append(encode(unsigned(publicKey.getPublicExponent().toByteArray())))
                .append("\"}");
    }

    private byte[] unsigned(byte[] bytes) {
        return bytes.length > 1 && bytes[0] == 0 ? java.util.Arrays.copyOfRange(bytes, 1, bytes.length) : bytes;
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
