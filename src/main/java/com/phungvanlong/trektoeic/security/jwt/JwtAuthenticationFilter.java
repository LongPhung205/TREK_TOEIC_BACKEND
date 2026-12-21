package com.phungvanlong.trektoeic.security.jwt;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.auth.cookie.AuthCookieFactory;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Cookie;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Filter intercepting incoming HTTP requests to validate JWT token.
 * Verifies the JWT once, checks the Access Token type, JTI blacklist, account
 * version and device session, then builds the principal without a DB lookup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> WEBHOOK_PATHS = Set.of(
            "/payment/sepay/webhook",
            "/api/v1/payment/sepay/webhook",
            "/payment/payos/webhook",
            "/api/v1/payment/payos/webhook");

    private final JwtTokenProvider tokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return WEBHOOK_PATHS.contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String jwt = getJwtFromRequest(request);

        if (StringUtils.hasText(jwt)) {
            // Parse and verify once; the signed JTI is then used for blacklist lookup.
            Claims claims = tokenProvider.extractClaims(jwt);

            if (claims != null) {
                String tokenType = claims.get("tokenType", String.class);
                if (!"ACCESS".equalsIgnoreCase(tokenType)) {
                    log.warn("Blocked non-ACCESS token in auth filter: URI={}, tokenType={}",
                            request.getRequestURI(), tokenType);
                    filterChain.doFilter(request, response);
                    return;
                }

                Long userId = parseUserId(claims.getSubject());
                String email = claims.get("email", String.class);
                String roleStr = claims.get("role", String.class);
                String jti = claims.getId();

                if (userId == null || email == null || roleStr == null || !StringUtils.hasText(jti)) {
                    log.warn("Rejected legacy or incomplete access token: URI={}", request.getRequestURI());
                } else if (tokenBlacklistService.isAccessTokenBlacklisted(jti)) {
                    log.warn("Access token JTI is revoked: URI={}, jti={}", request.getRequestURI(), jti);
                } else {
                    Number tokenVersionClaim = claims.get("tokenVersion", Number.class);
                    long tokenVersion = tokenVersionClaim == null ? 0 : tokenVersionClaim.longValue();
                    Number sessionIdClaim = claims.get("sessionId", Number.class);
                    Long sessionId = sessionIdClaim == null ? null : sessionIdClaim.longValue();
                    if (!tokenBlacklistService.isAccountAccessTokenVersionCurrent(userId, tokenVersion)) {
                        log.warn("Rejected access token from a revoked account session: userId={}", userId);
                    } else if (sessionId != null && tokenBlacklistService.isSessionAccessRevoked(sessionId)) {
                        log.warn("Rejected access token from a revoked device session: userId={}, sessionId={}", userId, sessionId);
                    } else {
                        // Build UserPrincipal from claims without querying the DB.
                        try {
                            RoleType role = RoleType.valueOf(roleStr);
                            UserPrincipal principal = UserPrincipal.create(userId, email, role);
                            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                    principal, null, principal.getAuthorities());
                            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        } catch (Exception ex) {
                            log.error("Failed to set user authentication in security context: {}", ex.getMessage());
                        }
                    }
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private Long parseUserId(String subject) {
        if (!StringUtils.hasText(subject)) return null;
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (AuthCookieFactory.ACCESS_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
