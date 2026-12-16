package com.phungvanlong.trektoeic.auth.google;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;

@Component
public class GoogleCredentialVerifier {
    private final String clientId;
    private final ObjectMapper objectMapper;
    private final SigningKeyProvider jwkProvider;

    @Autowired
    public GoogleCredentialVerifier(@Value("${google.oauth.client-id:}") String clientId, ObjectMapper objectMapper) {
        this(clientId, objectMapper, new GoogleJwkProvider(objectMapper));
    }

    GoogleCredentialVerifier(String clientId, ObjectMapper objectMapper, SigningKeyProvider jwkProvider) {
        this.clientId = clientId;
        this.objectMapper = objectMapper;
        this.jwkProvider = jwkProvider;
    }

    public GoogleIdentityClaims verify(String credential) {
        if (!StringUtils.hasText(clientId) || !StringUtils.hasText(credential)) throw invalidCredential();
        try {
            String[] parts = credential.split("\\.", -1);
            if (parts.length != 3) throw invalidCredential();
            JsonNode header = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
            JsonNode payload = objectMapper.readTree(Base64.getUrlDecoder().decode(parts[1]));
            if (!"RS256".equals(text(header, "alg"))) throw invalidCredential();
            RSAPublicKey key = jwkProvider.getKey(text(header, "kid"));
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(key);
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!signature.verify(Base64.getUrlDecoder().decode(parts[2]))) throw invalidCredential();

            String issuer = text(payload, "iss");
            if (!"accounts.google.com".equals(issuer) && !"https://accounts.google.com".equals(issuer))
                throw invalidCredential();
            JsonNode audience = payload.get("aud");
            if (!hasAudience(audience, clientId)) throw invalidCredential();
            if (audience.isArray() && audience.size() > 1 && !clientId.equals(text(payload, "azp")))
                throw invalidCredential();
            long expiration = payload.path("exp").asLong(0);
            if (expiration <= Instant.now().getEpochSecond()) throw invalidCredential();
            long notBefore = payload.path("nbf").asLong(0);
            if (notBefore > 0 && notBefore > Instant.now().plusSeconds(60).getEpochSecond()) throw invalidCredential();
            long issuedAt = payload.path("iat").asLong(0);
            if (issuedAt <= 0 || issuedAt > Instant.now().plusSeconds(60).getEpochSecond()) throw invalidCredential();
            String subject = text(payload, "sub");
            String email = text(payload, "email");
            if (!StringUtils.hasText(subject) || !StringUtils.hasText(email) || !payload.path("email_verified").asBoolean(false)) {
                throw invalidCredential();
            }
            return GoogleIdentityClaims.builder().subject(subject).email(email.trim().toLowerCase(Locale.ROOT))
                .emailVerified(true).fullName(text(payload, "name")).pictureUrl(text(payload, "picture")).build();
        } catch (AppException exception) {
            throw exception;
        } catch (Exception exception) {
            throw invalidCredential();
        }
    }

    private boolean hasAudience(JsonNode audience, String expected) {
        if (audience == null) return false;
        if (audience.isTextual()) return expected.equals(audience.asText());
        if (audience.isArray()) {
            for (JsonNode item : audience) if (expected.equals(item.asText())) return true;
        }
        return false;
    }

    private String text(JsonNode node, String key) {
        JsonNode value = node == null ? null : node.get(key);
        return value == null || value.isNull() ? null : value.asText();
    }

    private AppException invalidCredential() {
        return new AppException(ErrorCode.INVALID_CREDENTIALS);
    }

    @FunctionalInterface
    interface SigningKeyProvider {
        RSAPublicKey getKey(String keyId) throws Exception;
    }

    static final class GoogleJwkProvider implements SigningKeyProvider {
        private static final URI CERTS_URI = URI.create("https://www.googleapis.com/oauth2/v3/certs");
        private final ObjectMapper mapper;
        private final HttpClient httpClient;
        private volatile Map<String, RSAPublicKey> keys = Map.of();
        private volatile Instant expiresAt = Instant.EPOCH;

        GoogleJwkProvider(ObjectMapper mapper) {
            this(mapper, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        }

        GoogleJwkProvider(ObjectMapper mapper, HttpClient httpClient) {
            this.mapper = mapper;
            this.httpClient = httpClient;
        }

        @Override
        public RSAPublicKey getKey(String keyId) throws Exception {
            if (!StringUtils.hasText(keyId)) throw new IllegalArgumentException("Missing key id");
            boolean cacheExpired = !Instant.now().isBefore(expiresAt) || keys.isEmpty();
            if (cacheExpired) refreshKeys(false);
            RSAPublicKey key = keys.get(keyId);
            if (key == null && !cacheExpired) {
                refreshKeys(true);
                key = keys.get(keyId);
            }
            if (key == null) throw new IllegalArgumentException("Unknown Google signing key");
            return key;
        }

        private synchronized void refreshKeys(boolean force) throws Exception {
            if (!force && Instant.now().isBefore(expiresAt) && !keys.isEmpty()) return;
            HttpRequest request = HttpRequest.newBuilder(CERTS_URI).timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("Google signing keys unavailable");
            JsonNode jwks = mapper.readTree(response.body()).path("keys");
            Map<String, RSAPublicKey> loaded = new java.util.HashMap<>();
            for (JsonNode jwk : jwks) {
                if (!"RSA".equals(text(jwk, "kty"))) continue;
                String kid = text(jwk, "kid");
                byte[] modulus = Base64.getUrlDecoder().decode(text(jwk, "n"));
                byte[] exponent = Base64.getUrlDecoder().decode(text(jwk, "e"));
                java.security.spec.RSAPublicKeySpec spec = new java.security.spec.RSAPublicKeySpec(
                    new java.math.BigInteger(1, modulus), new java.math.BigInteger(1, exponent));
                loaded.put(kid, (RSAPublicKey) java.security.KeyFactory.getInstance("RSA").generatePublic(spec));
            }
            if (loaded.isEmpty()) throw new IllegalStateException("Google signing keys response was empty");
            keys = Map.copyOf(loaded);
            long maxAge = 3600;
            String cacheControl = response.headers().firstValue("Cache-Control").orElse("");
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("max-age=(\\d+)").matcher(cacheControl);
            if (matcher.find()) maxAge = Math.max(60, Long.parseLong(matcher.group(1)));
            expiresAt = Instant.now().plusSeconds(maxAge);
        }

        private String text(JsonNode node, String key) {
            JsonNode value = node == null ? null : node.get(key);
            return value == null || value.isNull() ? null : value.asText();
        }
    }
}
