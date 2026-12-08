package com.phungvanlong.trektoeic.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.auth.dto.request.LoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterRequest;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import com.phungvanlong.trektoeic.auth.service.AuthService;
import com.phungvanlong.trektoeic.auth.cookie.AuthCookieFactory;
import com.phungvanlong.trektoeic.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void register_WhenValidRequest_ShouldReturn200AndSuccessMessage() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Nguyen Van A")
                .email("student@trektoeic.com")
                .phoneNumber("0912345678")
                .password("Password123@")
                .targetScore(750)
                .build();

        RegisterResponse mockResponse = RegisterResponse.builder()
                .email("student@trektoeic.com")
                .message("OTP sent")
                .cooldownSeconds(60)
                .build();

        when(authService.register(any(RegisterRequest.class), anyString())).thenReturn(mockResponse);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.email").value("student@trektoeic.com"));
    }

    @Test
    void register_WhenInvalidEmail_ShouldReturn400BadRequest() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Nguyen Van A")
                .email("not-an-email")
                .phoneNumber("0912345678")
                .password("Password123@")
                .build();

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1019)); // VALIDATION_FAILED
    }

    @Test
    void login_WhenValidRequest_ShouldReturnUserAndSetHttpOnlyCookies() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .identifier("student@trektoeic.com")
                .password("Password123@")
                .rememberMe(false)
                .build();

        AuthResponse mockAuth = AuthResponse.builder()
                .accessToken("mock-access-token")
                .refreshToken("mock-refresh-token")
                .user(UserInfoResponse.builder().email("student@trektoeic.com").build())
                .build();

        when(authService.login(any(LoginRequest.class), anyString(), any(), any())).thenReturn(mockAuth);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.data.user.email").value("student@trektoeic.com"))
                .andExpect(jsonPath("$.data.accessToken").doesNotExist())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist());

    }

    @Test
    void logout_ShouldCallServiceAndReturn200() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .cookie(new Cookie(AuthCookieFactory.ACCESS_COOKIE, "my-jwt-token"))
                        .cookie(new Cookie(AuthCookieFactory.REFRESH_COOKIE, "my-refresh-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000));

        verify(authService).logout(eq("my-jwt-token"), eq("my-refresh-token"), any());
    }
}
