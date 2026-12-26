package com.example.tasks.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import static com.example.tasks.util.Constants.Validation.*;

public record TaskEditDto(

        @NotNull(message = TASK_ID_NOT_NULL)
        @Positive(message = TASK_ID_POSITIVE)
        Long id,

        @NotEmpty(message = TITLE_NOT_EMPTY)
        @Size(max = TITLE_MAX_LENGTH, message = TITLE_MAX_SIZE)
        String title,

        @NotEmpty(message = DESCRIPTION_NOT_EMPTY)
        @Size(max = DESCRIPTION_MAX_LENGTH, message = DESCRIPTION_MAX_SIZE)
        String description,

        @NotNull(message = STATUS_NOT_NULL)
        @NotEmpty(message = STATUS_NOT_EMPTY)
        String status,

        @NotEmpty(message = EXECUTOR_NOT_EMPTY)
        String executor
) {
}