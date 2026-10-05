package com.holos.net;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * The address predicate at the heart of every SSRF guard in this codebase: is this an address a
 * server-side fetch should refuse to reach on a caller's behalf. Shared so that every "reach a
 * tenant-supplied address" feature — knowledge-base URL ingestion, custom webhook tool calls, MCP
 * endpoints, integration hosts — enforces exactly the same rule, rather than each maintaining its own
 * slightly-different blocklist that drifts over time.
 *
 * <p>The rule is "refuse anything that is not ordinary public unicast": loopback, any-local, link-local
 * (including the 169.254.169.254 cloud metadata address), site-local/RFC 1918, carrier-grade NAT
 * (100.64/10, where some clouds expose metadata), benchmarking and documentation ranges, multicast and
 * reserved space. IPv6 is allowed only inside global unicast 2000::/3, minus documentation space, so
 * unique-local, NAT64 and other embedding prefixes are refused; IPv4-mapped addresses are judged by the
 * IPv4 address they carry.
 */
public final class PrivateAddressGuard {

    private PrivateAddressGuard() {
    }

    public static boolean isBlocked(InetAddress address) {
        if (address instanceof Inet6Address v6) {
            byte[] bytes = v6.getAddress();
            if (isIpv4Mapped(bytes)) {
                try {
                    return isBlocked(InetAddress.getByAddress(java.util.Arrays.copyOfRange(bytes, 12, 16)));
                } catch (UnknownHostException exception) {
                    return true;
                }
            }
            if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress() || address.isMulticastAddress()) {
                return true;
            }
            int first = bytes[0] & 0xff;
            if ((first & 0xe0) != 0x20) {
                return true; // outside global unicast 2000::/3 (ULA fc00::/7, NAT64 64:ff9b::/96, ...)
            }
            // 2001:db8::/32 documentation
            return first == 0x20 && (bytes[1] & 0xff) == 0x01 && (bytes[2] & 0xff) == 0x0d && (bytes[3] & 0xff) == 0xb8;
        }
        if (!(address instanceof Inet4Address)) {
            return true;
        }
        if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        int first = bytes[0] & 0xff;
        int second = bytes[1] & 0xff;
        int third = bytes[2] & 0xff;
        return first == 0
                || first >= 240
                || (first == 100 && second >= 64 && second <= 127)
                || (first == 192 && second == 0 && third <= 2)
                || (first == 198 && (second == 18 || second == 19))
                || (first == 198 && second == 51 && third == 100)
                || (first == 203 && second == 0 && third == 113);
    }

    private static boolean isIpv4Mapped(byte[] bytes) {
        for (int i = 0; i < 10; i++) {
            if (bytes[i] != 0) {
                return false;
            }
        }
        return (bytes[10] & 0xff) == 0xff && (bytes[11] & 0xff) == 0xff;
    }
}
