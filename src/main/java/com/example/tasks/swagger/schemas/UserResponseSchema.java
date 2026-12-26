package com.example.tasks.swagger.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UserResponse", description = "User information")
public record UserResponseSchema(

        @Schema(example = "1")
        Long id,

        @Schema(example = "John")
        String name,

        @Schema(example = "john@example.com")
        String email,

        @Schema(example = "ROLE_USER")
        String role
) {
}