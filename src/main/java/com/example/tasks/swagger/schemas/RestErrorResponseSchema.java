package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(name = "RestErrorResponse", description = "REST API error response")
public record RestErrorResponseSchema(

        @Schema(description = "HTTP status code", example = "400")
        int status,

        @Schema(description = "Error category", example = "VALIDATION_ERROR")
        String error,

        @Schema(description = "Detailed error message",
                example = "Title field shouldn't be empty")
        String message,

        @Schema(description = "Error timestamp",
                example = "2026-12-05T14:20:39.3182253")
        LocalDateTime timestamp
) {
}
