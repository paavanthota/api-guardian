package com.apiguardian.security;

import com.apiguardian.exception.SsrfSecurityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

class SsrfValidatorTest {

    private SsrfValidator validator;

    @BeforeEach
    void setUp() {
        validator = new SsrfValidator();
        ReflectionTestUtils.setField(validator, "allowLoopback", false);
        ReflectionTestUtils.setField(validator, "allowedPortsConfig", "80,443,8081");
        ReflectionTestUtils.setField(validator, "serverPort", 8081);
    }

    @Test
    void testBlockCloudMetadataIp() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://169.254.169.254/latest/meta-data/")
        );
    }

    @Test
    void testBlockInvalidProtocols() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("file:///etc/passwd")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("ftp://ftp.example.com/file")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("gopher://127.0.0.1:70")
        );
    }

    @Test
    void testBlockUnauthorizedPort() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://example.com:22/ssh")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://example.com:3306/db")
        );
    }

    @Test
    void testAllowSafeMockDemoEndpoint() {
        URI uri = validator.validate("http://localhost:8081/api/v1/mock/users");
        assertNotNull(uri);
        assertEquals("localhost", uri.getHost());
        assertEquals("/api/v1/mock/users", uri.getPath());
    }

    @Test
    void testBlockLocalhostNonMockWhenLoopbackDisabled() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://localhost:8081/admin/secrets")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://127.0.0.1:8081/internal/config")
        );
    }

    @Test
    void testBlockMockPathTraversalBypass() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://localhost:8081/api/v1/mock/../history")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://localhost:8081/api/v1/mock/%2e%2e/actuator/env")
        );
    }

    @Test
    void testBlockUserInfoAndPrivateIpv6() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://admin:pass@example.com/api")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://[fd00:ec2::254]/latest/meta-data/")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://[fc00::1]/internal")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://[::1]:8081/api/v1/mock/users")
        );
    }

    @Test
    void testAllowLoopbackStillBlocksPrivateRfc1918AndMetadataAndIpv4Mapped() {
        validator.setAllowLoopback(true);

        // Loopback is permitted when allowLoopback=true
        URI loopbackUri = validator.validate("http://127.0.0.1:8081/custom");
        assertNotNull(loopbackUri);

        // Private RFC 1918 and link-local/metadata MUST still be blocked!
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://10.0.0.1/internal")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://192.168.1.1/admin")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://172.16.0.1/status")
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://2852039166/latest/meta-data/") // decimal 169.254.169.254
        );
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://[fc00::1]/internal")
        );
    }

    @Test
    void testBlocksNonServerPortOnLocalMockPath() {
        assertThrows(SsrfSecurityException.class, () ->
                validator.validate("http://localhost:8080/api/v1/mock/users")
        );
    }
}
