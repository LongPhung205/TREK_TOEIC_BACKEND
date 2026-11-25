package com.phungvanlong.trektoeic.common.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/** Numeric-only IP parsing and CIDR matching; hostnames are never resolved. */
public final class IpAddressUtils {
    private static final Pattern IPV4 = Pattern.compile("[0-9]{1,3}(\\.[0-9]{1,3}){3}");
    private static final Pattern IPV6 = Pattern.compile("(?i)[0-9a-f:]*:[0-9a-f:]*");

    private IpAddressUtils() { }

    public static byte[] parseNumericAddress(String address) {
        if (address == null || address.isBlank()) return null;
        String value = address.trim();
        boolean ipv4 = IPV4.matcher(value).matches();
        if (!ipv4 && !IPV6.matcher(value).matches()) return null;
        if (ipv4) {
            String[] octets = value.split("\\.");
            for (String octet : octets) {
                try {
                    int number = Integer.parseInt(octet);
                    if (number < 0 || number > 255) return null;
                } catch (NumberFormatException ignored) { return null; }
            }
        }
        try {
            byte[] bytes = InetAddress.getByName(value).getAddress();
            return bytes.length == (ipv4 ? 4 : 16) ? bytes : null;
        } catch (UnknownHostException ignored) {
            return null;
        }
    }

    public static boolean isInCidr(String address, String cidr) {
        if (cidr == null) return false;
        String[] parts = cidr.trim().split("/", -1);
        if (parts.length > 2) return false;
        byte[] ip = parseNumericAddress(address);
        byte[] network = parseNumericAddress(parts[0]);
        if (ip == null || network == null || ip.length != network.length) return false;
        int prefix = ip.length * 8;
        if (parts.length == 2) {
            try { prefix = Integer.parseInt(parts[1]); }
            catch (NumberFormatException ignored) { return false; }
            if (prefix < 0 || prefix > ip.length * 8) return false;
        }
        int fullBytes = prefix / 8;
        for (int i = 0; i < fullBytes; i++) if (ip[i] != network[i]) return false;
        int remainder = prefix % 8;
        if (remainder == 0) return true;
        int mask = 0xFF << (8 - remainder);
        return (ip[fullBytes] & mask) == (network[fullBytes] & mask);
    }
}
