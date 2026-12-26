package com.example.tasks.dto.request;

public record TaskSearchDto(
        Long id,
        String title,
        String status,
        String createdAt,
        String lastModifiedAt,
        String executor
) {
}