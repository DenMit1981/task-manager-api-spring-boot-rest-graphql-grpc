package com.example.tasks.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskAuditResponseDto(
        Long taskId,
        String action,
        String details,
        String occurredAt
) {
}