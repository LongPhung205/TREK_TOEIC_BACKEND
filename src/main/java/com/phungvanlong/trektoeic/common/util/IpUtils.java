package com.phungvanlong.trektoeic.common.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

import java.net.InetAddress;

public final class IpUtils {

    private IpUtils() {
    }

    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xfHeader)) {
            return xfHeader.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(xRealIp)) {
            return xRealIp.trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "127.0.0.1";
    }

    public static String getUserAgent(HttpServletRequest request) {
        if (request == null) {
            return "Unknown";
        }
        String ua = request.getHeader("User-Agent");
        return StringUtils.hasText(ua) ? ua : "Unknown";
    }

    public static boolean isValidIp(String ip) {
        if (!StringUtils.hasText(ip)) {
            return false;
        }
        try {
            InetAddress.getByName(ip.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isPrivateOrLoopbackIp(String ip) {
        if (!StringUtils.hasText(ip)) {
            return true;
        }
        try {
            InetAddress address = InetAddress.getByName(ip.trim());
            return address.isSiteLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isAnyLocalAddress();
        } catch (Exception e) {
            return false;
        }
    }
}


