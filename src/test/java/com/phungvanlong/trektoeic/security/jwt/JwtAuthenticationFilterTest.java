package com.phungvanlong.trektoeic.security.jwt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private Claims claims;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(tokenProvider, tokenBlacklistService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilter_WhenTokenIsBlacklisted_ShouldNotAuthenticate() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer blacklisted_token");
        when(tokenProvider.extractClaims("blacklisted_token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("10");
        when(claims.get("email", String.class)).thenReturn("student@trektoeic.com");
        when(claims.get("role", String.class)).thenReturn("STUDENT");
        when(claims.getId()).thenReturn("access-jti");
        when(tokenBlacklistService.isAccessTokenBlacklisted("access-jti")).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(tokenProvider).extractClaims("blacklisted_token");
    }

    @Test
    void doFilter_WhenTokenTypeIsRefresh_ShouldNotAuthenticate() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer refresh_token");
        when(tokenProvider.extractClaims("refresh_token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("REFRESH");

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilter_WhenTokenIsValidAccess_ShouldSetUserPrincipalInContext() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer valid_access_token");
        when(tokenProvider.extractClaims("valid_access_token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("10");
        when(claims.get("email", String.class)).thenReturn("student@trektoeic.com");
        when(claims.getId()).thenReturn("access-jti");
        when(claims.get("role", String.class)).thenReturn("STUDENT");
        when(claims.get("tokenVersion", Number.class)).thenReturn(0L);
        when(tokenBlacklistService.isAccessTokenBlacklisted("access-jti")).thenReturn(false);
        when(tokenBlacklistService.isAccountAccessTokenVersionCurrent(10L, 0L)).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertTrue(auth.getPrincipal() instanceof UserPrincipal);
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        assertEquals(10L, principal.getId());
        assertEquals("student@trektoeic.com", principal.getEmail());
        assertEquals(RoleType.STUDENT, principal.getRole());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT")));
        verify(filterChain).doFilter(request, response);
    }
}

