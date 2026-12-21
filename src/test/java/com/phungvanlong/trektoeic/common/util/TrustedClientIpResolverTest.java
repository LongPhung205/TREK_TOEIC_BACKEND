package com.phungvanlong.trektoeic.common.util;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import java.util.List;


class TrustedClientIpResolverTest {
    private final TrustedClientIpResolver resolver = new TrustedClientIpResolver();

    @Test
    void ignoresForwardedHeaderFromUntrustedPeer() {
        assertEquals("198.51.100.4", resolver.resolve("198.51.100.4", "10.0.0.12", List.of("10.0.0.0/8")));
    }

    @Test
    void usesForwardedChainFromTrustedProxy() {
        assertEquals("203.0.113.22", resolver.resolve("10.0.0.9", "203.0.113.22, 10.0.0.8", List.of("10.0.0.0/8")));
    }

    @Test
    void usesRemoteAddressWhenProxyListIsEmpty() {
        assertEquals("203.0.113.7", resolver.resolve("203.0.113.7", "10.0.0.3", List.of()));
    }

    @Test
    void rejectsMalformedForwardedChain() {
        assertNull(resolver.resolve("10.0.0.9", "teacher.example, 10.0.0.8", List.of("10.0.0.0/8")));
    }

    @Test
    void cidr24RejectsAdjacentPrefixAddress() {
        assertFalse(IpAddressUtils.isInCidr("192.168.2.4", "192.168.1.0/24"));
    }

    @Test
    void cidrAcceptsNetworkAndBroadcastBoundaryAsConfigured() {
        assertTrue(IpAddressUtils.isInCidr("192.168.1.0", "192.168.1.0/24"));
        assertTrue(IpAddressUtils.isInCidr("192.168.1.255", "192.168.1.0/24"));
    }

    @Test
    void supportsIpv6PrefixAndRejectsInvalidCidr() {
        assertTrue(IpAddressUtils.isInCidr("2001:db8:abcd::10", "2001:db8:abcd::/48"));
        assertFalse(IpAddressUtils.isInCidr("2001:db8:abce::10", "2001:db8:abcd::/48"));
        assertFalse(IpAddressUtils.isInCidr("192.168.1.10", "192.168.1.0/33"));
        assertFalse(IpAddressUtils.isInCidr("localhost", "127.0.0.1/32"));
    }
}
