package com.example.tasks.exceptions.handler;

import com.example.tasks.dto.response.ExceptionInfo;
import com.example.tasks.util.Constants.ExceptionMappings.ErrorDetails;
import graphql.ErrorClassification;
import graphql.GraphQLError;
import graphql.language.SourceLocation;
import graphql.schema.DataFetchingEnvironment;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.example.tasks.util.Constants.Errors.UNEXPECTED_ERROR;
import static com.example.tasks.util.Constants.Errors.VALIDATION_FAILED;
import static com.example.tasks.util.Constants.ExceptionMappings.ERRORS;
import static com.example.tasks.util.Constants.ExceptionMappings.INTERNAL_SERVER_ERROR;
import static com.example.tasks.util.Constants.Logs.UNEXPECTED_GRAPHQL_EXCEPTION;

@Component
@Slf4j
public class GraphQLExceptionHandler extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable exception, DataFetchingEnvironment environment) {
        Throwable cause = findCause(exception);

        ErrorDetails details = findErrorDetails(cause);

        logUnexpectedException(exception, details);

        String message = getErrorMessage(cause, details);

        return createGraphQLError(message, details);
    }

    private ErrorDetails findErrorDetails(Throwable exception) {
        return ERRORS.entrySet()
                .stream()
                .filter(entry -> entry.getKey().isInstance(exception))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(INTERNAL_SERVER_ERROR);
    }

    private void logUnexpectedException(Throwable exception, ErrorDetails details) {
        if (isInternalServerError(details)) {
            log.error(UNEXPECTED_GRAPHQL_EXCEPTION, exception);
        }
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

    private GraphQLError createGraphQLError(String message, ErrorDetails details) {
        ExceptionInfo info = new ExceptionInfo(details.status(), details.error(), LocalDateTime.now());

        Map<String, Object> extensions = Map.of(
                "status", info.status(),
                "error", info.error(),
                "timestamp", info.timestamp()
        );

        return new CustomGraphQLError(message, extensions);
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

    private record CustomGraphQLError(
            String message,
            Map<String, Object> extensions
    ) implements GraphQLError {

        @Override
        public String getMessage() {
            return message;
        }

        @Override
        public Map<String, Object> getExtensions() {
            return extensions;
        }

        @Override
        public List<SourceLocation> getLocations() {
            return null;
        }

        @Override
        public ErrorClassification getErrorType() {
            return switch ((int) extensions.get("status")) {
                case 400, 409 -> ErrorType.BAD_REQUEST;
                case 401 -> ErrorType.UNAUTHORIZED;
                case 403 -> ErrorType.FORBIDDEN;
                case 404 -> ErrorType.NOT_FOUND;
                default -> ErrorType.INTERNAL_ERROR;
            };
        }

        @Override
        public List<Object> getPath() {
            return null;
        }
    }
}

