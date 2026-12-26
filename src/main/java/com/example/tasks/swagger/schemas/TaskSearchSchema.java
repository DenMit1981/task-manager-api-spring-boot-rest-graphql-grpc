package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskSearch", description = "Optional task search criteria")
public record TaskSearchSchema(

        @Schema(description = "Task ID", example = "1")
        Long id,

        @Schema(description = "Task title prefix", example = "Implement")
        String title,

        @Schema(
                description = "Task status prefix",
                example = "IN_PROGRESS"
        )
        String status,

        @Schema(
                description = "Creation date or timestamp search",
                example = "2026-12-05"
        )
        String createdAt,

        @Schema(
                description = "Last modification date or timestamp search",
                example = "2026-12-05"
        )
        String lastModifiedAt,

        @Schema(description = "Executor name prefix", example = "John")
        String executor
) {
}