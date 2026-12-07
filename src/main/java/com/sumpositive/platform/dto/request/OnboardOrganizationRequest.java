package com.sumpositive.platform.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardOrganizationRequest {

    @NotBlank(message = "Organization name is required")
    @Size(min = 2, max = 120, message = "Organization name must be between 2 and 120 characters")
    private String organizationName;

    @NotBlank(message = "Primary domain is required")
    @Size(max = 100, message = "Primary domain cannot exceed 100 characters")
    private String primaryDomain;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotBlank(message = "Initial Organization Admin full name is required")
    @Size(min = 2, max = 100, message = "Admin name must be between 2 and 100 characters")
    private String adminFullName;

    @NotBlank(message = "Initial Organization Admin email is required")
    @Email(message = "Invalid email format")
    private String adminEmail;
}