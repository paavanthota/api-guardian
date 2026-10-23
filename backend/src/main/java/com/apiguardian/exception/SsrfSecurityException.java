package com.apiguardian.exception;

import org.springframework.http.HttpStatus;

public class SsrfSecurityException extends ApiException {
    public SsrfSecurityException(String reason) {
        super(HttpStatus.FORBIDDEN, "SSRF_SECURITY_VIOLATION", "Blocked potentially unsafe request: " + reason);
    }
}
