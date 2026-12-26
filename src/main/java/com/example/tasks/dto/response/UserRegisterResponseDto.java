package com.example.tasks.dto.response;

import com.example.tasks.enums.Role;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserRegisterResponseDto(
        Long id,
        String name,
        String email,
        Role role,
        String message
) {
}