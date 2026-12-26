package com.example.tasks.dto.response;

import java.time.LocalDateTime;

public record RestErrorResponse(
        int status,
        String error,
        String message,
        LocalDateTime timestamp
) {
}