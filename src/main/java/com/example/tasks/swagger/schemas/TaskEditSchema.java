package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskEdit", description = "Task update data")
public record TaskEditSchema(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Updated task")
        String title,

        @Schema(example = "Updated task description")
        String description,

        @Schema(
                description = "Task status",
                allowableValues = {"NEW", "IN_PROGRESS", "SUSPENDED", "COMPLETED"},
                example = "IN_PROGRESS"
        )
        String status,

        @Schema(example = "john@example.com")
        String executor
) {
}