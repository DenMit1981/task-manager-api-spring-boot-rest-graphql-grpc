package com.example.tasks.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static com.example.tasks.util.Constants.Validation.*;

public record UserLoginRequestDto(

        @NotBlank(message = EMAIL_NOT_BLANK)
        @Email(message = EMAIL_INVALID)
        String login,

        @NotBlank(message = PASSWORD_NOT_BLANK)
        @Size(min = PASSWORD_MIN_LENGTH, message = PASSWORD_MIN_SIZE)
        String password
) {
}