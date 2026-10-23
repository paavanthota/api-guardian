package com.apiguardian.security;

import com.apiguardian.exception.SsrfSecurityException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SsrfValidator {

    private static final Logger log = LoggerFactory.getLogger(SsrfValidator.class);

    private static final Set<String> CLOUD_METADATA_HOSTS = Set.of(
            "169.254.169.254",
            "metadata.google.internal",
            "metadata.azure.internal",
            "fd00:ec2::254"
    );

    @Value("${app.security.ssrf.allow-loopback:false}")
    private boolean allowLoopback;

    @Value("${app.security.ssrf.allowed-ports:80,443,8081}")
    private String allowedPortsConfig;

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

    public URI validate(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            throw new SsrfSecurityException("URL cannot be empty");
        }

        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (Exception e) {
            throw new SsrfSecurityException("Invalid URL syntax: " + e.getMessage());
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new SsrfSecurityException("Only HTTP and HTTPS protocols are permitted. Blocked protocol: " + scheme);
        }

        String host = uri.getHost();
        if (host == null || host.trim().isEmpty()) {
            throw new SsrfSecurityException("URL host is missing or invalid");
        }

        host = host.toLowerCase().trim();

        // Check cloud metadata hosts
        if (CLOUD_METADATA_HOSTS.contains(host)) {
            throw new SsrfSecurityException("Access to cloud metadata services is strictly prohibited: " + host);
        }

        // Port validation
        int port = uri.getPort();
        if (port != -1 && !getAllowedPorts().contains(port)) {
            throw new SsrfSecurityException("Port " + port + " is not in the allowed ports list: " + getAllowedPorts());
        }

        // Safe mock endpoint bypass for local testing and recruiter demos
        String path = uri.getPath();
        boolean isSafeMockEndpoint = (host.equals("localhost") || host.equals("127.0.0.1"))
                && path != null && path.startsWith("/api/v1/mock");

        if (isSafeMockEndpoint || allowLoopback) {
            log.info("Permitted loopback for designated mock/demo endpoint: {}", rawUrl);
            return uri;
        }

        // Host DNS resolution validation
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses == null || addresses.length == 0) {
                throw new SsrfSecurityException("Unable to resolve host: " + host);
            }

            for (InetAddress address : addresses) {
                validateAddress(address);
            }
        } catch (SsrfSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new SsrfSecurityException("Host resolution failed for " + host + ": " + e.getMessage());
        }

        return uri;
    }

    private void validateAddress(InetAddress address) {
        if (address.isLoopbackAddress()) {
            throw new SsrfSecurityException("Loopback addresses (e.g. 127.0.0.1, ::1) are blocked for security.");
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
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;

            // 0.0.0.0/8
            if (b0 == 0) {
                throw new SsrfSecurityException("Current network address (0.0.0.0/8) is blocked.");
            }
            // 100.64.0.0/10 (Carrier-grade NAT)
            if (b0 == 100 && (b1 >= 64 && b1 <= 127)) {
                throw new SsrfSecurityException("Carrier-grade NAT addresses (100.64.0.0/10) are blocked.");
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
    }

    public void setAllowLoopback(boolean allowLoopback) {
        this.allowLoopback = allowLoopback;
    }

    public boolean isAllowLoopback() {
        return allowLoopback;
    }
}
