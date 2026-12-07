package com.sumpositive.itsupport.dto.request;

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
public class ResolveSupportRequest {

    @NotBlank(message = "Resolution notes are required")
    @Size(max = 10000, message = "Resolution notes cannot exceed 10000 characters")
    private String resolutionNotes;

    @Size(max = 120, message = "Root cause category cannot exceed 120 characters")
    private String rootCauseCategory;
}