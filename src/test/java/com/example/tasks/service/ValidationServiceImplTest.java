package com.example.tasks.service;

import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.exceptions.PasswordMismatchException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.UserIsPresentException;
import com.example.tasks.service.impl.ValidationServiceImpl;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Set;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Task.SORT_SEPARATOR;
import static com.example.tasks.util.Constants.Test.*;
import static com.example.tasks.util.Constants.Validation.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidationServiceImplTest {

    @Mock
    private Validator validator;

    @InjectMocks
    private ValidationServiceImpl validationService;

    @Test
    void validate_shouldNotThrowExceptionWhenDtoIsValid() {
        Object dto = createDto();

        when(validator.validate(dto)).thenReturn(Set.of());

        assertDoesNotThrow(() -> validationService.validate(dto));

        verify(validator).validate(dto);
    }

    @Test
    void validate_shouldThrowExceptionWhenDtoIsInvalid() {
        Object dto = createDto();
        ConstraintViolation<Object> violation = createConstraintViolation();
        Set<ConstraintViolation<Object>> violations = Set.of(violation);

        when(validator.validate(dto)).thenReturn(violations);

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                () -> validationService.validate(dto));

        assertEquals(violations, exception.getConstraintViolations());

        verify(validator).validate(dto);
    }

    @Test
    void validateUserRegistration_shouldNotThrowExceptionWhenDataIsValid() {
        UserRegisterRequestDto userDto = createUserRegisterRequestDto();

        when(userDto.password()).thenReturn(VALIDATION_PASSWORD);
        when(userDto.confirmPassword()).thenReturn(VALIDATION_PASSWORD);

        assertDoesNotThrow(() -> validationService.validateUserRegistration(userDto, false));
    }

    @Test
    void validateUserRegistration_shouldThrowExceptionWhenEmailExists() {
        UserRegisterRequestDto userDto = createUserRegisterRequestDto();

        when(userDto.email()).thenReturn(VALIDATION_EMAIL);

        assertException(UserIsPresentException.class, String.format(USER_ALREADY_EXISTS, VALIDATION_EMAIL),
                () -> validationService.validateUserRegistration(userDto, true));
    }

    @Test
    void validateUserRegistration_shouldThrowExceptionWhenPasswordsDoNotMatch() {
        UserRegisterRequestDto userDto = createUserRegisterRequestDto();

        when(userDto.password()).thenReturn(VALIDATION_PASSWORD);
        when(userDto.confirmPassword()).thenReturn(VALIDATION_DIFFERENT_PASSWORD);

        assertException(PasswordMismatchException.class, PASSWORDS_DO_NOT_MATCH,
                () -> validationService.validateUserRegistration(userDto, false));
    }

    @Test
    void validateAuthentication_shouldNotThrowExceptionWhenAuthenticated() {
        Authentication authentication = createAuthentication(true);

        assertDoesNotThrow(() -> validationService.validateAuthentication(authentication));
    }

    @Test
    void validateAuthentication_shouldThrowExceptionWhenAuthenticationIsNull() {
        assertException(TaskAccessDeniedException.class, AUTHENTICATION_REQUIRED,
                () -> validationService.validateAuthentication(null));
    }

    @Test
    void validateAuthentication_shouldThrowExceptionWhenNotAuthenticated() {
        Authentication authentication = createAuthentication(false);

        assertException(TaskAccessDeniedException.class, AUTHENTICATION_REQUIRED,
                () -> validationService.validateAuthentication(authentication));
    }

    @Test
    void validateAuthentication_shouldThrowExceptionWhenAnonymous() {
        AnonymousAuthenticationToken authentication = createAnonymousAuthentication();

        assertException(TaskAccessDeniedException.class, AUTHENTICATION_REQUIRED,
                () -> validationService.validateAuthentication(authentication));
    }

    @Test
    void validatePagination_shouldNotThrowExceptionWhenParametersAreValid() {
        assertDoesNotThrow(() -> validationService.validatePagination(DEFAULT_PAGE, DEFAULT_PAGE_SIZE));
    }

    @Test
    void validatePagination_shouldNotThrowExceptionWhenPageIsNull() {
        assertDoesNotThrow(() -> validationService.validatePagination(null, DEFAULT_PAGE_SIZE));
    }

    @Test
    void validatePagination_shouldNotThrowExceptionWhenSizeIsNull() {
        assertDoesNotThrow(() -> validationService.validatePagination(DEFAULT_PAGE, null));
    }

    @Test
    void validatePagination_shouldThrowExceptionWhenPageIsNegative() {
        assertException(IllegalArgumentException.class, INVALID_PAGINATION_PARAMETERS,
                () -> validationService.validatePagination(INVALID_PAGE, DEFAULT_PAGE_SIZE));
    }

    @Test
    void validatePagination_shouldThrowExceptionWhenSizeIsTooSmall() {
        assertException(IllegalArgumentException.class, INVALID_PAGINATION_PARAMETERS,
                () -> validationService.validatePagination(DEFAULT_PAGE, INVALID_PAGE_SIZE));
    }

    @Test
    void validatePagination_shouldThrowExceptionWhenSizeIsTooLarge() {
        assertException(IllegalArgumentException.class, INVALID_PAGINATION_PARAMETERS,
                () -> validationService.validatePagination(DEFAULT_PAGE, TOO_LARGE_PAGE_SIZE));
    }

    @Test
    void validateSortFormat_shouldNotThrowExceptionWhenFormatIsValid() {
        String value = VALIDATION_SORT_FIELD + SORT_SEPARATOR + VALIDATION_SORT_DIRECTION;

        assertDoesNotThrow(() -> validationService.validateSortFormat(value));
    }

    @Test
    void validateSortFormat_shouldThrowExceptionWhenValueIsNull() {
        assertException(IllegalArgumentException.class, INVALID_SORT_FORMAT + null,
                () -> validationService.validateSortFormat(null));
    }

    @Test
    void validateSortFormat_shouldThrowExceptionWhenFormatIsInvalid() {
        assertException(IllegalArgumentException.class, INVALID_SORT_FORMAT + VALIDATION_INVALID_SORT_FORMAT,
                () -> validationService.validateSortFormat(VALIDATION_INVALID_SORT_FORMAT));
    }

    @Test
    void validateSortField_shouldNotThrowExceptionWhenFieldIsAllowed() {
        assertDoesNotThrow(() -> validationService.validateSortField(VALIDATION_SORT_FIELD, ALLOWED_SORT_FIELDS));
    }

    @Test
    void validateSortField_shouldThrowExceptionWhenFieldIsNull() {
        assertException(IllegalArgumentException.class, SORT_FIELD_NOT_ALLOWED + null,
                () -> validationService.validateSortField(null, ALLOWED_SORT_FIELDS));
    }

    @Test
    void validateSortField_shouldThrowExceptionWhenFieldIsNotAllowed() {
        assertException(IllegalArgumentException.class, SORT_FIELD_NOT_ALLOWED + VALIDATION_INVALID_SORT_FIELD,
                () -> validationService.validateSortField(VALIDATION_INVALID_SORT_FIELD, ALLOWED_SORT_FIELDS));
    }

    private Object createDto() {
        return new Object();
    }

    @SuppressWarnings("unchecked")
    private ConstraintViolation<Object> createConstraintViolation() {
        return mock(ConstraintViolation.class);
    }

    private UserRegisterRequestDto createUserRegisterRequestDto() {
        return mock(UserRegisterRequestDto.class);
    }

    private Authentication createAuthentication(boolean authenticated) {
        Authentication authentication = mock(Authentication.class);

        when(authentication.isAuthenticated()).thenReturn(authenticated);

        return authentication;
    }

    private AnonymousAuthenticationToken createAnonymousAuthentication() {
        AnonymousAuthenticationToken authentication = mock(AnonymousAuthenticationToken.class);

        when(authentication.isAuthenticated()).thenReturn(true);

        return authentication;
    }

    private <T extends Exception> void assertException(Class<T> exceptionClass, String expectedMessage,
                                                       Executable executable) {
        T exception = assertThrows(exceptionClass, executable);

        assertEquals(expectedMessage, exception.getMessage());
    }
}
