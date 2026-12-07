package com.sumpositive.itsupport.dto.request;

import com.sumpositive.common.enums.SupportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSupportStatusRequest {

    @NotNull(message = "Target support status is required")
    private SupportStatus status;

    @Size(max = 2000, message = "Status update note must not exceed 2000 characters")
    private String note;
}