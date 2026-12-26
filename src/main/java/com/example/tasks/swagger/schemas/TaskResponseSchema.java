package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskResponse", description = "Task information")
public record TaskResponseSchema(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Implement API")
        String title,

        @Schema(example = "Implement REST endpoints")
        String description,

        @Schema(
                allowableValues = {"NEW", "IN_PROGRESS", "SUSPENDED", "COMPLETED"},
                example = "NEW"
        )
        String status,

        @Schema(example = "2026-12-05T10:30:00")
        String createdAt,

        @Schema(example = "2026-12-05T12:30:00")
        String lastModifiedAt,

        @Schema(example = "John")
        String executor
) {
}