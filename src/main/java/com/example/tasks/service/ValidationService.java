package com.example.tasks.service;

import com.example.tasks.dto.request.UserRegisterRequestDto;
import org.springframework.security.core.Authentication;

import java.util.Set;

public interface ValidationService {

    <T> void validate(T dto);

    void validateUserRegistration(UserRegisterRequestDto userDto, boolean emailExists);

    void validateAuthentication(Authentication authentication);

    void validatePagination(Integer page, Integer size);

    void validateSortFormat(String value);

    void validateSortField(String field, Set<String> allowedFields);
}
