package com.holos.provider.mcp;

import com.holos.net.PrivateAddressGuard;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class McpEndpointPolicy {
    public URI validate(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getPort() == 0 || uri.getPort() > 65535) {
                throw new IllegalArgumentException();
            }
            String host = uri.getHost().replace("[", "").replace("]", "");
            if (host.equalsIgnoreCase("localhost") || host.endsWith(".localhost")
                    || host.matches("[0-9.]+") || host.contains(":")) {
                for (InetAddress address : InetAddress.getAllByName(host)) {
                    if (blocked(address)) throw new IllegalArgumentException();
                }
            }
            return uri;
        } catch (IllegalArgumentException | UnknownHostException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "MCP requires a public HTTPS URL without userinfo, query parameters, or fragment");
        }
    }

    List<InetAddress> resolvePublic(String host) throws UnknownHostException {
        List<InetAddress> addresses = Arrays.asList(InetAddress.getAllByName(host));
        if (addresses.isEmpty() || addresses.stream().anyMatch(McpEndpointPolicy::blocked)) {
            throw new UnknownHostException("MCP destination is not public");
        }
        return addresses;
    }

    static boolean blocked(InetAddress address) {
        if (PrivateAddressGuard.isBlocked(address)) return true;
        byte[] bytes = address.getAddress();
        // Include ranges InetAddress's site-local predicate does not cover.
        if (bytes.length == 16) return (bytes[0] & 0xfe) == 0xfc || (bytes[0] & 0xff) != 0x20 && (bytes[0] & 0xff) != 0x30;
        int first = bytes[0] & 255;
        int second = bytes[1] & 255;
        return first == 0 || first >= 224 || first == 127
                || first == 100 && second >= 64 && second <= 127
                || first == 192 && (second == 0 || second == 168)
                || first == 198 && (second == 18 || second == 19 || second == 51)
                || first == 203 && second == 0 && (bytes[2] & 255) == 113;
    }
}
