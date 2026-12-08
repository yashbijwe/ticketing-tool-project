package com.sumpositive.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String accessToken;
    private String tokenType;
    private UUID userId;
    private UUID organizationId;
    private String organizationName;
    private String email;
    private String fullName;
    private String orgRole;
    private boolean mustResetPassword;
    private List<String> permissions;
}