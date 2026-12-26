package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserRegisterResponse", description = "Registration result")
public record UserRegisterResponseSchema(

        @Schema(example = "1")
        Long id,

        @Schema(example = "John")
        String name,

        @Schema(example = "john@example.com")
        String email,

        @Schema(example = "ROLE_USER")
        String role,

        @Schema(example = "User registered successfully")
        String message
) {
}