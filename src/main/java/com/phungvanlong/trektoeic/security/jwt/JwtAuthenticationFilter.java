package com.phungvanlong.trektoeic.security.jwt;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter intercepting incoming HTTP requests to validate JWT token.
 * Executes 4 mandatory steps strictly in order according to jwt-spring-angular skill:
 * 1. Check Redis Blacklist (O(1))
 * 2. Parse & verify JWT signature
 * 3. Validate tokenType == "ACCESS" (reject Refresh Tokens used as auth tokens)
 * 4. Build UserPrincipal from claims (ZERO DB hit on every API request)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String jwt = getJwtFromRequest(request);

        if (StringUtils.hasText(jwt)) {
            // BƯỚC 1: Check blacklist Redis - chặn token đã bị thu hồi khi logout
            if (tokenBlacklistService.isAccessTokenBlacklisted(jwt)) {
                log.warn("Access token in request is revoked/blacklisted: URI={}", request.getRequestURI());
                filterChain.doFilter(request, response);
                return;
            }

            // BƯỚC 2: Parse & xác thực chữ ký JWT
            Claims claims = tokenProvider.extractClaims(jwt);

            if (claims != null) {
                // BƯỚC 3: BẮT BUỘC - Chặn Refresh Token dùng nhầm làm Access Token
                String tokenType = claims.get("tokenType", String.class);
                if (!"ACCESS".equalsIgnoreCase(tokenType)) {
                    log.warn("Blocked non-ACCESS token in auth filter: URI={}, tokenType={}",
                            request.getRequestURI(), tokenType);
                    filterChain.doFilter(request, response);
                    return;
                }

                // BƯỚC 4: Xây dựng UserPrincipal từ claims - ZERO DB hit
                try {
                    String email = claims.getSubject();
                    Number userIdNum = claims.get("userId", Number.class);
                    String roleStr = claims.get("role", String.class);

                    if (userIdNum != null && email != null && roleStr != null) {
                        Long userId = userIdNum.longValue();
                        RoleType role = RoleType.valueOf(roleStr);
                        UserPrincipal principal = UserPrincipal.create(userId, email, role);

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } catch (Exception ex) {
                    log.error("Failed to set user authentication in security context: {}", ex.getMessage());
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}

