package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TaskCreation", description = "Data required to create a task")
public record TaskCreationSchema(

        @Schema(
                description = "Task title. Maximum 15 characters",
                example = "Implement API"
        )
        String title,

        @Schema(
                description = "Task description. Maximum 100 characters",
                example = "Implement REST endpoints"
        )
        String description,

        @Schema(
                description = "Executor email",
                example = "john@example.com"
        )
        String executor
) {
}