package com.example.tasks.exceptions.handler;

import com.example.tasks.dto.response.RestErrorResponse;
import com.example.tasks.util.Constants.ExceptionMappings.ErrorDetails;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

import static com.example.tasks.util.Constants.Errors.UNEXPECTED_ERROR;
import static com.example.tasks.util.Constants.Errors.VALIDATION_FAILED;
import static com.example.tasks.util.Constants.ExceptionMappings.ERRORS;
import static com.example.tasks.util.Constants.ExceptionMappings.INTERNAL_SERVER_ERROR;
import static com.example.tasks.util.Constants.Logs.UNEXPECTED_REST_EXCEPTION;

@RestControllerAdvice
@Slf4j
public class RestExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RestErrorResponse> handleException(Exception exception) {
        Throwable cause = findCause(exception);

        ErrorDetails details = findErrorDetails(cause);

        logUnexpectedException(exception, details);

        RestErrorResponse response = createErrorResponse(cause, details);

        return ResponseEntity.status(details.status()).body(response);
    }

    private ErrorDetails findErrorDetails(Throwable exception) {
        return ERRORS.entrySet()
                .stream()
                .filter(entry -> entry.getKey().isInstance(exception))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(INTERNAL_SERVER_ERROR);
    }

    private void logUnexpectedException(Exception exception, ErrorDetails details) {
        if (isInternalServerError(details)) {
            log.error(UNEXPECTED_REST_EXCEPTION, exception);
        }
    }

    private RestErrorResponse createErrorResponse(Throwable exception, ErrorDetails details) {
        return new RestErrorResponse(
                details.status(),
                details.error(),
                getErrorMessage(exception, details),
                LocalDateTime.now()
        );
    }

    private String getErrorMessage(Throwable exception, ErrorDetails details) {
        if (isInternalServerError(details)) {
            return UNEXPECTED_ERROR;
        }

        if (exception instanceof BindException bindException) {
            return getValidationMessage(bindException);
        }

        if (exception instanceof ConstraintViolationException violationException) {
            return getValidationMessage(violationException);
        }

        return exception.getMessage();
    }

    private String getValidationMessage(BindException exception) {
        return exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(VALIDATION_FAILED);
    }

    private String getValidationMessage(ConstraintViolationException exception) {
        return exception.getConstraintViolations()
                .stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(VALIDATION_FAILED);
    }

    private Throwable findCause(Throwable exception) {
        Throwable current = exception;

        while (Objects.nonNull(current)) {
            for (Class<? extends Exception> type : ERRORS.keySet()) {
                if (type.isInstance(current)) {
                    return current;
                }
            }

            current = current.getCause();
        }

        return exception;
    }

    private boolean isInternalServerError(ErrorDetails details) {
        return details.status() == INTERNAL_SERVER_ERROR.status();
    }
}


