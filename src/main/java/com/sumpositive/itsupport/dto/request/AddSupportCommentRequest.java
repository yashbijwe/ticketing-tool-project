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
public class AddSupportCommentRequest {

    @NotBlank(message = "Comment body is required")
    @Size(max = 10000, message = "Comment cannot exceed 10000 characters")
    private String body;

    @Builder.Default
    private boolean internalNote = false;
}