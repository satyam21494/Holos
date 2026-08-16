package com.holos.net;

import java.net.InetAddress;

/**
 * The address predicate at the heart of every SSRF guard in this codebase: is this an address a
 * server-side fetch should refuse to reach on a caller's behalf. Shared so that every "reach a
 * tenant-supplied address" feature — knowledge-base URL ingestion, custom webhook tool calls, and
 * whatever comes next — enforces exactly the same rule, rather than each maintaining its own
 * slightly-different blocklist that drifts over time.
 */
public final class PrivateAddressGuard {

    private PrivateAddressGuard() {
    }

    public static boolean isBlocked(InetAddress address) {
        return address.isLoopbackAddress()
                || address.isSiteLocalAddress()
                || address.isLinkLocalAddress()
                || address.isMulticastAddress()
                || address.isAnyLocalAddress();
    }
}
