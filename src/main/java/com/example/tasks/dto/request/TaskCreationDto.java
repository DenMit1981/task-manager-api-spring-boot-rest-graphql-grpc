package com.example.tasks.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import static com.example.tasks.util.Constants.Validation.*;

public record TaskCreationDto(

        @NotEmpty(message = TITLE_NOT_EMPTY)
        @Size(max = TITLE_MAX_LENGTH, message = TITLE_MAX_SIZE)
        String title,

        @NotEmpty(message = DESCRIPTION_NOT_EMPTY)
        @Size(max = DESCRIPTION_MAX_LENGTH, message = DESCRIPTION_MAX_SIZE)
        String description,

        @NotEmpty(message = EXECUTOR_NOT_EMPTY)
        String executor
) {
}
