package com.phungvanlong.trektoeic.classroom;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.classroom.dto.response.PublicIpResponse;
import com.phungvanlong.trektoeic.classroom.service.impl.PublicIpServiceImpl;
import com.phungvanlong.trektoeic.common.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class PublicIpServiceTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    @Mock
    private HttpServletRequest servletRequest;

    @Test
    @DisplayName("Khi client IP từ request đã là Public IP (truy cập qua Internet), dùng luôn client IP")
    void testResolvePublicIp_whenClientIpIsPublic_returnsClientIp() {
        when(servletRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(servletRequest.getHeader("X-Real-IP")).thenReturn(null);
        when(servletRequest.getRemoteAddr()).thenReturn("123.25.25.248");

        PublicIpServiceImpl service = new PublicIpServiceImpl(httpClient);
        PublicIpResponse response = service.resolvePublicIp(servletRequest);

        assertNotNull(response);
        assertEquals("123.25.25.248", response.getIp());
        assertTrue(response.getIsPublic());
        assertEquals("CLIENT_REQUEST", response.getSource());
    }

    @Test
    @DisplayName("Khi client IP là private (192.168.x.x / localhost), gọi IP Echo service thành công")
    void testResolvePublicIp_whenClientIpIsPrivate_callsEchoService() throws IOException, InterruptedException {
        when(servletRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(servletRequest.getHeader("X-Real-IP")).thenReturn(null);
        when(servletRequest.getRemoteAddr()).thenReturn("192.168.1.43");

        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("118.70.180.50\n");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(httpResponse);

        PublicIpServiceImpl service = new PublicIpServiceImpl(httpClient);
        PublicIpResponse response = service.resolvePublicIp(servletRequest);

        assertNotNull(response);
        assertEquals("118.70.180.50", response.getIp());
        assertEquals("118.70.180.50", response.getEchoIp());
        assertTrue(response.getIsPublic());
        assertEquals("ECHO_SERVICE", response.getSource());
    }

    @Test
    @DisplayName("Khi client IP là private và echo service bị lỗi, fallback về local IP an toàn")
    void testResolvePublicIp_whenClientIpIsPrivateAndEchoFails_fallsBack() throws IOException, InterruptedException {
        when(servletRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(servletRequest.getHeader("X-Real-IP")).thenReturn(null);
        when(servletRequest.getRemoteAddr()).thenReturn("127.0.0.1");

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new IOException("Connection timed out"));

        PublicIpServiceImpl service = new PublicIpServiceImpl(httpClient);
        PublicIpResponse response = service.resolvePublicIp(servletRequest);

        assertNotNull(response);
        assertEquals("127.0.0.1", response.getIp());
        assertNull(response.getEchoIp());
        assertFalse(response.getIsPublic());
        assertEquals("FALLBACK_LOCAL", response.getSource());
    }

    @Test
    @DisplayName("Kiểm tra các hàm tiện ích phân loại IP trong IpUtils")
    void testIpUtilsHelpers() {
        // Valid vs invalid
        assertTrue(IpUtils.isValidIp("127.0.0.1"));
        assertTrue(IpUtils.isValidIp("192.168.1.1"));
        assertTrue(IpUtils.isValidIp("8.8.8.8"));
        assertTrue(IpUtils.isValidIp("2001:0db8:85a3:0000:0000:8a2e:0370:7334"));
        assertFalse(IpUtils.isValidIp("invalid-ip"));
        assertFalse(IpUtils.isValidIp(""));
        assertFalse(IpUtils.isValidIp(null));

        // Private vs public
        assertTrue(IpUtils.isPrivateOrLoopbackIp("127.0.0.1"));
        assertTrue(IpUtils.isPrivateOrLoopbackIp("192.168.1.100"));
        assertTrue(IpUtils.isPrivateOrLoopbackIp("10.0.5.12"));
        assertTrue(IpUtils.isPrivateOrLoopbackIp("172.16.0.1"));
        assertTrue(IpUtils.isPrivateOrLoopbackIp("::1"));

        assertFalse(IpUtils.isPrivateOrLoopbackIp("8.8.8.8"));
        assertFalse(IpUtils.isPrivateOrLoopbackIp("123.25.25.248"));
        assertFalse(IpUtils.isPrivateOrLoopbackIp("118.70.180.50"));
    }
}
