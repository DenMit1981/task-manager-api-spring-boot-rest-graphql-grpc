package com.example.tasks.service.impl;

import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.exceptions.PasswordMismatchException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.UserIsPresentException;
import com.example.tasks.service.ValidationService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Set;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Task.SORT_SEPARATOR;
import static com.example.tasks.util.Constants.Validation.*;

@Service
@RequiredArgsConstructor
public class ValidationServiceImpl implements ValidationService {

    private final Validator validator;

    @Override
    public <T> void validate(T dto) {
        Set<ConstraintViolation<T>> violations = validator.validate(dto);

        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    @Override
    public void validateUserRegistration(UserRegisterRequestDto userDto, boolean emailExists) {
        if (emailExists) {
            throw new UserIsPresentException(String.format(USER_ALREADY_EXISTS, userDto.email()));
        }

        if (!Objects.equals(userDto.password(), userDto.confirmPassword())) {
            throw new PasswordMismatchException(PASSWORDS_DO_NOT_MATCH);
        }
    }

    @Override
    public void validateAuthentication(Authentication authentication) {
        if (Objects.isNull(authentication)
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new TaskAccessDeniedException(AUTHENTICATION_REQUIRED);
        }
    }

    @Override
    public void validatePagination(Integer page, Integer size) {
        if (isInvalidPage(page) || isInvalidPageSize(size)) {
            throw new IllegalArgumentException(INVALID_PAGINATION_PARAMETERS);
        }
    }

    @Override
    public void validateSortFormat(String value) {
        if (Objects.isNull(value) || hasInvalidSortFormat(value)) {
            throw new IllegalArgumentException(INVALID_SORT_FORMAT + value);
        }
    }

    @Override
    public void validateSortField(String field, Set<String> allowedFields) {
        if (Objects.isNull(field) || !allowedFields.contains(field)) {
            throw new IllegalArgumentException(SORT_FIELD_NOT_ALLOWED + field);
        }
    }

    private boolean isInvalidPage(Integer page) {
        return Objects.nonNull(page) && page < DEFAULT_PAGE;
    }

    private boolean isInvalidPageSize(Integer size) {
        return Objects.nonNull(size) && (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE);
    }

    private boolean hasInvalidSortFormat(String value) {
        return value.split(SORT_SEPARATOR).length != SORT_PARTS_COUNT;
    }
}