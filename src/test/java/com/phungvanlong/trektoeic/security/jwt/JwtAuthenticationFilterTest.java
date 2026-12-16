package com.phungvanlong.trektoeic.security.jwt;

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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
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
        when(tokenBlacklistService.isAccessTokenBlacklisted("blacklisted_token")).thenReturn(true);

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
        verify(tokenProvider, never()).extractClaims(anyString());
    }

    @Test
    void doFilter_WhenTokenTypeIsRefresh_ShouldNotAuthenticate() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer refresh_token");
        when(tokenBlacklistService.isAccessTokenBlacklisted("refresh_token")).thenReturn(false);
        when(tokenProvider.extractClaims("refresh_token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("REFRESH");

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilter_WhenTokenIsValidAccess_ShouldSetUserPrincipalInContext() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer valid_access_token");
        when(tokenBlacklistService.isAccessTokenBlacklisted("valid_access_token")).thenReturn(false);
        when(tokenProvider.extractClaims("valid_access_token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("student@trektoeic.com");
        when(claims.get("userId", Number.class)).thenReturn(10L);
        when(claims.get("role", String.class)).thenReturn("STUDENT");
        when(claims.get("tokenVersion", Number.class)).thenReturn(0L);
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

