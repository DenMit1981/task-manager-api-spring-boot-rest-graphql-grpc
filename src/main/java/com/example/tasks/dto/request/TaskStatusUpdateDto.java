package com.example.tasks.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import static com.example.tasks.util.Constants.Validation.*;

public record TaskStatusUpdateDto(

        @NotNull(message = TASK_ID_NOT_NULL)
        @Positive(message = TASK_ID_POSITIVE)
        Long id,

        @NotNull(message = STATUS_NOT_NULL)
        String status
) {
}