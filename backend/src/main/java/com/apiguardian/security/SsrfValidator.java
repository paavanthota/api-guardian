package com.apiguardian.security;

import com.apiguardian.exception.SsrfSecurityException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SsrfValidator {

    private static final Logger log = LoggerFactory.getLogger(SsrfValidator.class);

    public record ResolvedTarget(URI uri, InetAddress[] addresses) {}

    private static final Set<String> CLOUD_METADATA_HOSTS = Set.of(
            "169.254.169.254",
            "metadata.google.internal",
            "metadata.azure.internal",
            "fd00:ec2::254"
    );

    @Value("${app.security.ssrf.allow-loopback:false}")
    private boolean allowLoopback;

    @Value("${app.security.ssrf.allowed-ports:80,443,8080,8081}")
    private String allowedPortsConfig;

    @Value("${server.port:8081}")
    private int serverPort;

    private Set<Integer> allowedPorts;

    private Set<Integer> getAllowedPorts() {
        if (allowedPorts == null) {
            allowedPorts = Arrays.stream(allowedPortsConfig.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Integer::parseInt)
                    .collect(Collectors.toSet());
        }
        return allowedPorts;
    }

    public Set<Integer> getAllowedPortsList() {
        return getAllowedPorts();
    }

    public URI validate(String rawUrl) {
        return validateAndResolve(rawUrl).uri();
    }

    public ResolvedTarget validateAndResolve(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            throw new SsrfSecurityException("URL cannot be empty");
        }

        String trimmed = rawUrl.trim();
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isISOControl(c)) {
                throw new SsrfSecurityException("Control characters are not permitted in URL.");
            }
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (Exception e) {
            throw new SsrfSecurityException("Invalid URL syntax: " + e.getMessage());
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new SsrfSecurityException("Only HTTP and HTTPS protocols are permitted. Blocked protocol: " + scheme);
        }

        if (uri.getRawUserInfo() != null) {
            throw new SsrfSecurityException("Embedded credentials in URL are not permitted.");
        }

        String host = uri.getHost();
        if (host == null || host.trim().isEmpty()) {
            throw new SsrfSecurityException("URL host is missing or invalid");
        }

        host = host.toLowerCase(Locale.ROOT).trim();
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }

        // Check cloud metadata hosts
        if (CLOUD_METADATA_HOSTS.contains(host)) {
            throw new SsrfSecurityException("Access to cloud metadata services is strictly prohibited: " + host);
        }

        // Normalize path and reject encoded or unencoded traversal segments
        String rawPath = uri.getRawPath();
        if (rawPath != null) {
            String lowerRawPath = rawPath.toLowerCase(Locale.ROOT);
            if (lowerRawPath.contains("..") || lowerRawPath.contains("%2e") || lowerRawPath.contains("\\")) {
                throw new SsrfSecurityException("Path traversal sequences are not permitted in URL path.");
            }
        }
        String normalizedPath = uri.normalize().getPath();

        // Port validation
        int port = uri.getPort();
        boolean isLoopbackHost = host.equals("localhost") || host.equals("127.0.0.1");
        boolean isExactMockPath = normalizedPath != null
                && (normalizedPath.equals("/api/v1/mock") || normalizedPath.startsWith("/api/v1/mock/"));
        int effectivePort = port == -1 ? ("https".equalsIgnoreCase(scheme) ? 443 : 80) : port;
        boolean isSafeMockEndpoint = isLoopbackHost && isExactMockPath && effectivePort == serverPort;

        if (port != -1 && !getAllowedPorts().contains(port) && !isSafeMockEndpoint) {
            throw new SsrfSecurityException("Port " + port + " is not in the allowed ports list: " + getAllowedPorts());
        }

        boolean permitLoopbackAddress = isSafeMockEndpoint || allowLoopback;
        if (isSafeMockEndpoint) {
            log.info("Permitted loopback for designated mock/demo endpoint: {}", trimmed);
        }

        // Always perform DNS resolution and validate EVERY resolved IP (never bypass RFC 1918 / link-local checks)
        InetAddress[] addresses = resolveAndValidateAddresses(host, permitLoopbackAddress);
        return new ResolvedTarget(uri, addresses);
    }

    public InetAddress[] resolveAndValidateAddresses(String host, boolean permitLoopbackAddress) {
        if (host == null || host.trim().isEmpty()) {
            throw new SsrfSecurityException("Host cannot be empty");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT).trim();
        if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
            normalizedHost = normalizedHost.substring(1, normalizedHost.length() - 1);
        }
        if (CLOUD_METADATA_HOSTS.contains(normalizedHost)) {
            throw new SsrfSecurityException("Access to cloud metadata services is strictly prohibited: " + normalizedHost);
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(normalizedHost);
            if (addresses == null || addresses.length == 0) {
                throw new SsrfSecurityException("Unable to resolve host: " + normalizedHost);
            }

            for (InetAddress address : addresses) {
                validateAddress(address, permitLoopbackAddress);
            }
            return addresses;
        } catch (SsrfSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new SsrfSecurityException("Host resolution failed for " + normalizedHost + ": " + e.getMessage());
        }
    }

    private void validateAddress(InetAddress address, boolean permitLoopbackAddress) {
        if (address.isLoopbackAddress()) {
            if (!permitLoopbackAddress) {
                throw new SsrfSecurityException("Loopback addresses (e.g. 127.0.0.1, ::1) are blocked for security.");
            }
            return;
        }

        if (address.isSiteLocalAddress()) {
            throw new SsrfSecurityException("Private internal networks (RFC 1918: 10.x, 172.16-31.x, 192.168.x) are blocked.");
        }

        if (address.isLinkLocalAddress()) {
            throw new SsrfSecurityException("Link-local addresses (169.254.x.x) are blocked.");
        }

        if (address.isMulticastAddress()) {
            throw new SsrfSecurityException("Multicast addresses are blocked.");
        }

        if (address.isAnyLocalAddress()) {
            throw new SsrfSecurityException("Wildcard bind address (0.0.0.0) is blocked.");
        }

        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            validateIpv4Bytes(bytes);
        } else if (address instanceof Inet6Address && bytes.length == 16) {
            // Check IPv4-mapped IPv6 addresses (::ffff:a.b.c.d)
            if (isIpv4MappedIpv6(bytes)) {
                byte[] v4 = Arrays.copyOfRange(bytes, 12, 16);
                try {
                    InetAddress mappedV4 = Inet4Address.getByAddress(v4);
                    validateAddress(mappedV4, permitLoopbackAddress);
                    return;
                } catch (SsrfSecurityException e) {
                    throw e;
                } catch (Exception e) {
                    throw new SsrfSecurityException("Invalid mapped IPv6 address.");
                }
            }

            int firstByte = bytes[0] & 0xFF;
            // fc00::/7 Unique Local IPv6 Unicast Addresses (includes AWS/cloud metadata fd00::/8)
            if ((firstByte & 0xFE) == 0xFC) {
                throw new SsrfSecurityException("Private IPv6 unique local addresses (fc00::/7) are blocked.");
            }
            // fe80::/10 Link-local
            if (firstByte == 0xFE && (bytes[1] & 0xC0) == 0x80) {
                throw new SsrfSecurityException("IPv6 link-local addresses (fe80::/10) are blocked.");
            }
        }
    }

    private void validateIpv4Bytes(byte[] bytes) {
        int b0 = bytes[0] & 0xFF;
        int b1 = bytes[1] & 0xFF;

        // 0.0.0.0/8
        if (b0 == 0) {
            throw new SsrfSecurityException("Current network address (0.0.0.0/8) is blocked.");
        }
        // 10.0.0.0/8
        if (b0 == 10) {
            throw new SsrfSecurityException("Private internal network (10.0.0.0/8) is blocked.");
        }
        // 100.64.0.0/10 (Carrier-grade NAT)
        if (b0 == 100 && (b1 >= 64 && b1 <= 127)) {
            throw new SsrfSecurityException("Carrier-grade NAT addresses (100.64.0.0/10) are blocked.");
        }
        // 127.0.0.0/8
        if (b0 == 127) {
            throw new SsrfSecurityException("Loopback addresses (127.0.0.0/8) are blocked.");
        }
        // 169.254.0.0/16 (Link-local / Cloud metadata)
        if (b0 == 169 && b1 == 254) {
            throw new SsrfSecurityException("Link-local addresses (169.254.0.0/16) are blocked.");
        }
        // 172.16.0.0/12
        if (b0 == 172 && (b1 >= 16 && b1 <= 31)) {
            throw new SsrfSecurityException("Private internal network (172.16.0.0/12) are blocked.");
        }
        // 192.168.0.0/16
        if (b0 == 192 && b1 == 168) {
            throw new SsrfSecurityException("Private internal network (192.168.0.0/16) are blocked.");
        }
        // 198.18.0.0/15 (Benchmarking)
        if (b0 == 198 && (b1 == 18 || b1 == 19)) {
            throw new SsrfSecurityException("Reserved benchmark address is blocked.");
        }
        // 240.0.0.0/4 (Reserved)
        if (b0 >= 240) {
            throw new SsrfSecurityException("Reserved class E network address is blocked.");
        }
    }

    private boolean isIpv4MappedIpv6(byte[] bytes) {
        for (int i = 0; i < 10; i++) {
            if (bytes[i] != 0) return false;
        }
        return (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF;
    }

    public void setAllowLoopback(boolean allowLoopback) {
        this.allowLoopback = allowLoopback;
    }

    public boolean isAllowLoopback() {
        return allowLoopback;
    }
}
