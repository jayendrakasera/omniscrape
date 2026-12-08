package com.omniscrape.scraping;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class UrlSafetyValidator {
    public URI validate(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A URL is required");
        }
        final URI uri;
        try {
            uri = URI.create(raw.trim()).normalize();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("A valid absolute URL is required");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("Only HTTP and HTTPS URLs are supported");
        }
        if (uri.getUserInfo() != null || uri.getHost() == null) {
            throw new IllegalArgumentException("URL must include a hostname and must not contain credentials");
        }
        int expectedPort = scheme.equalsIgnoreCase("https") ? 443 : 80;
        if (uri.getPort() != -1 && uri.getPort() != expectedPort) {
            throw new IllegalArgumentException("Only standard HTTP (80) and HTTPS (443) ports are allowed");
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")) {
            throw new IllegalArgumentException("Local hostnames are not allowed");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) throw new IllegalArgumentException("Hostname did not resolve");
            for (InetAddress address : addresses) {
                if (isBlocked(address)) {
                    throw new IllegalArgumentException("The URL resolves to a private or reserved network address");
                }
            }
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("The hostname could not be resolved");
        }
        return uri;
    }

    private boolean isBlocked(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                || address.isMulticastAddress()) return true;

        byte[] bytes = address.getAddress();
        if (bytes.length == 16) {
            int first = bytes[0] & 0xff;
            // IPv6 unique-local (fc00::/7) and IPv6 documentation (2001:db8::/32).
            return (first & 0xfe) == 0xfc
                    || ((bytes[0] & 0xff) == 0x20 && (bytes[1] & 0xff) == 0x01
                    && (bytes[2] & 0xff) == 0x0d && (bytes[3] & 0xff) == 0xb8);
        }

        int a = bytes[0] & 0xff;
        int b = bytes[1] & 0xff;
        int c = bytes[2] & 0xff;
        return a == 0 || a == 10 || a == 127 || a >= 224
                || (a == 100 && b >= 64 && b <= 127)
                || (a == 169 && b == 254)
                || (a == 172 && b >= 16 && b <= 31)
                || (a == 192 && (b == 0 || b == 168))
                || (a == 198 && (b == 18 || b == 19))
                || (a == 192 && b == 0 && c == 2)
                || (a == 198 && b == 51 && c == 100)
                || (a == 203 && b == 0 && c == 113);
    }
}
