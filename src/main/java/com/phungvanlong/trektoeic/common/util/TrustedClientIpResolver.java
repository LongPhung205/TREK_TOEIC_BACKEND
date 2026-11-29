package com.phungvanlong.trektoeic.common.util;

import org.springframework.stereotype.Component;

import java.util.List;

/** Resolves forwarded client addresses only when the direct peer is trusted. */
@Component
public class TrustedClientIpResolver {

    public String resolve(String remoteAddr, String forwardedFor, List<String> trustedProxyCidrs) {
        if (IpAddressUtils.parseNumericAddress(remoteAddr) == null) return null;
        if (!isTrusted(remoteAddr, trustedProxyCidrs) || forwardedFor == null || forwardedFor.isBlank()) {
            return remoteAddr;
        }
        String[] chain = forwardedFor.split(",", -1);
        for (String address : chain) if (IpAddressUtils.parseNumericAddress(address) == null) return null;

        String currentHop = remoteAddr;
        for (int i = chain.length - 1; i >= 0 && isTrusted(currentHop, trustedProxyCidrs); i--) {
            currentHop = chain[i].trim();
        }
        return currentHop;
    }

    private boolean isTrusted(String address, List<String> trustedProxyCidrs) {
        return trustedProxyCidrs != null && trustedProxyCidrs.stream()
                .anyMatch(cidr -> IpAddressUtils.isInCidr(address, cidr));
    }
}
