package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskStatusUpdate", description = "Task status update data")
public record TaskStatusUpdateSchema(

        @Schema(example = "1")
        Long id,

        @Schema(
                description = "New task status",
                allowableValues = {"NEW", "IN_PROGRESS", "SUSPENDED", "COMPLETED"},
                example = "IN_PROGRESS"
        )
        String status
) {
}