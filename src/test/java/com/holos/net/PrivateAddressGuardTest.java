package com.holos.net;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.util.List;
import org.junit.jupiter.api.Test;

class PrivateAddressGuardTest {

    private static boolean blocked(String literal) throws Exception {
        return PrivateAddressGuard.isBlocked(InetAddress.getByName(literal));
    }

    @Test
    void refusesEveryNonPublicIpv4Range() throws Exception {
        for (String address : List.of("0.0.0.0", "0.1.2.3", "10.1.2.3", "127.0.0.1", "127.9.9.9", "169.254.169.254",
                "172.16.0.1", "172.31.255.255", "192.168.1.1", "100.64.0.1", "100.100.100.200", "100.127.255.255",
                "192.0.0.1", "192.0.2.5", "198.18.0.1", "198.19.255.255", "198.51.100.7", "203.0.113.9",
                "224.0.0.1", "239.255.255.255", "240.0.0.1", "255.255.255.255")) {
            assertThat(blocked(address)).as(address).isTrue();
        }
    }

    @Test
    void refusesNonPublicIpv6AndEmbeddedIpv4() throws Exception {
        for (String address : List.of("::", "::1", "fe80::1", "fc00::1", "fd12:3456::1", "ff02::1",
                "::ffff:127.0.0.1", "::ffff:10.0.0.1", "::ffff:169.254.169.254", "64:ff9b::7f00:1", "2001:db8::1")) {
            assertThat(blocked(address)).as(address).isTrue();
        }
    }

    @Test
    void allowsOrdinaryPublicAddresses() throws Exception {
        for (String address : List.of("8.8.8.8", "1.1.1.1", "93.184.216.34", "172.32.0.1", "100.63.255.255",
                "100.128.0.1", "198.20.0.1", "2606:4700:4700::1111", "2a00:1450:4009:81f::200e", "::ffff:8.8.8.8")) {
            assertThat(blocked(address)).as(address).isFalse();
        }
    }
}
