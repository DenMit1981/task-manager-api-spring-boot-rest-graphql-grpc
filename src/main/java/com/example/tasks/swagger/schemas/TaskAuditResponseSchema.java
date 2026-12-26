package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskAuditResponse", description = "Task audit event information")
public record TaskAuditResponseSchema(

        @Schema(example = "1")
        Long taskId,

        @Schema(
                description = "Audit event type",
                example = "STATUS_UPDATED"
        )
        String action,

        @Schema(example = "Task status changed to IN_PROGRESS")
        String details,

        @Schema(example = "2026-12-05T12:30:00")
        String occurredAt
) {
}