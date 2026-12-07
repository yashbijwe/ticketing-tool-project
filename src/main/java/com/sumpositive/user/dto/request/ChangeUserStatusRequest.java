package com.sumpositive.user.dto.request;

import com.sumpositive.common.enums.UserStatus;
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
public class ChangeUserStatusRequest {

    @NotNull(message = "Target user status is required")
    private UserStatus status;

    @Size(max = 300, message = "Reason cannot exceed 300 characters")
    private String reason;
}