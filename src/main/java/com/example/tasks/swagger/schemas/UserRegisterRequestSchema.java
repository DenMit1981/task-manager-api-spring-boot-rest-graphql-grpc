package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserRegisterRequest", description = "User registration data")
public record UserRegisterRequestSchema(

        @Schema(description = "User name", example = "John")
        String name,

        @Schema(description = "User password", example = "password123")
        String password,

        @Schema(description = "Password confirmation", example = "password123")
        String confirmPassword,

        @Schema(description = "User email", example = "john@example.com")
        String email
) {
}