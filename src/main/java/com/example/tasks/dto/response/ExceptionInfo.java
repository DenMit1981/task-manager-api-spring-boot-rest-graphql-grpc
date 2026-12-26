package com.example.tasks.dto.response;

import java.time.LocalDateTime;

public record ExceptionInfo(
        int status,
        String error,
        LocalDateTime timestamp
) {
}