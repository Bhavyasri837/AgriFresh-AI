package com.agrifresh.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "agrifresh.jwt")
public class JwtProperties {

    /** Secret key for HMAC-SHA signing (must be at least 256 bits for HS256). */
    private String secret = "agrifresh-ai-super-secret-jwt-key-for-dev-environment-must-be-at-least-256-bits";

    /** Token validity duration in minutes. */
    private long expirationMinutes = 60;
}
