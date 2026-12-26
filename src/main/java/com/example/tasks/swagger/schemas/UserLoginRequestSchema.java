package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserLoginRequest", description = "User authentication data")
public record UserLoginRequestSchema(

        @Schema(description = "User email", example = "john@example.com")
        String login,

        @Schema(description = "User password", example = "password123")
        String password
) {
}