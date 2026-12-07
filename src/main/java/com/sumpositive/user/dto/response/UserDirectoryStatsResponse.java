package com.sumpositive.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDirectoryStatsResponse {

    private long activeUsers;
    private long pendingInvites;
    private long deactivatedUsers;
    private long orgAdmins;
}