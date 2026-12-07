package com.sumpositive.ticket.dto.response;

import com.sumpositive.common.enums.TicketStatus;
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
public class TicketBoardResponse {

    private UUID projectId;
    private String projectKey;
    private String projectName;
    private long totalTickets;
    private List<BoardColumnDto> columns;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoardColumnDto {
        private TicketStatus status;
        private String label;
        private long count;
        private List<TicketSummaryResponse> tickets;
    }
}