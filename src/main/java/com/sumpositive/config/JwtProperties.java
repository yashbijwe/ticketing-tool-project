package com.sumpositive.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    private String secret;
    private long expirationMs = 86400000L; // 24 hours default
    private long refreshExpirationMs = 604800000L; // 7 days default
    private String issuer = "sumpositive-ticketing";
}