package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserLoginResponse", description = "Authentication result")
public record UserLoginResponseSchema(

        @Schema(example = "1")
        Long id,

        @Schema(example = "John")
        String name,

        @Schema(example = "john@example.com")
        String email,

        @Schema(example = "ROLE_USER")
        String role,

        @Schema(
                description = "JWT access token",
                example = "eyJhbGciOiJIUzI1NiJ9..."
        )
        String token
) {
}