package com.example.tasks.dto.response;

import com.example.tasks.enums.TaskStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskResponseDto(
        Long id,
        String title,
        String description,
        TaskStatus status,
        String createdAt,
        String lastModifiedAt,
        String executor
) implements Serializable {
}