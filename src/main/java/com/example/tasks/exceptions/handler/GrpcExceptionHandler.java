package com.example.tasks.exceptions.handler;

import com.example.tasks.util.Constants;
import com.example.tasks.util.Constants.ExceptionMappings.ErrorDetails;
import io.grpc.*;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.validation.BindException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;

import static com.example.tasks.util.Constants.Errors.VALIDATION_FAILED;
import static com.example.tasks.util.Constants.ExceptionMappings.*;
import static com.example.tasks.util.Constants.Logs.UNEXPECTED_GRPC_EXCEPTION;

@GrpcGlobalServerInterceptor
@Slf4j
public class GrpcExceptionHandler implements ServerInterceptor {

    private static final Metadata.Key<String> ERROR_KEY =
            Metadata.Key.of("error", Metadata.ASCII_STRING_MARSHALLER);

    private static final Metadata.Key<String> TIMESTAMP_KEY =
            Metadata.Key.of("timestamp", Metadata.ASCII_STRING_MARSHALLER);

    private static final Metadata.Key<String> HTTP_STATUS_KEY =
            Metadata.Key.of("http-status", Metadata.ASCII_STRING_MARSHALLER);

    public StatusRuntimeException toStatusRuntimeException(Throwable exception) {
        Status grpcStatus = findGrpcStatus(exception);

        Throwable cause = Objects.nonNull(grpcStatus) ? exception : findMappedCause(exception);

        ErrorDetails details = Objects.nonNull(grpcStatus) ? getErrorDetails(grpcStatus.getCode())
                : findErrorDetails(cause);

        String message = getErrorMessage(cause, grpcStatus, details);

        logUnexpectedException(exception, details);

        return createStatusRuntimeException(message, details);
    }

    private ErrorDetails findErrorDetails(Throwable exception) {
        return ERRORS.entrySet()
                .stream()
                .filter(entry -> entry.getKey().isInstance(exception))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(INTERNAL_SERVER_ERROR);
    }

    private ErrorDetails getErrorDetails(Status.Code code) {
        return switch (code) {
            case NOT_FOUND -> NOT_FOUND;
            case ALREADY_EXISTS -> CONFLICT;
            case INVALID_ARGUMENT -> BAD_REQUEST;
            case UNAUTHENTICATED -> UNAUTHORIZED;
            case PERMISSION_DENIED -> FORBIDDEN;
            default -> INTERNAL_SERVER_ERROR;
        };
    }

    private Status.Code getGrpcStatusCode(ErrorDetails details) {
        return switch (details.error()) {
            case "NOT_FOUND" -> Status.Code.NOT_FOUND;
            case "CONFLICT" -> Status.Code.ALREADY_EXISTS;
            case "BAD_REQUEST", "VALIDATION_ERROR" -> Status.Code.INVALID_ARGUMENT;
            case "UNAUTHORIZED" -> Status.Code.UNAUTHENTICATED;
            case "FORBIDDEN" -> Status.Code.PERMISSION_DENIED;
            default -> Status.Code.INTERNAL;
        };
    }

    private Status findGrpcStatus(Throwable exception) {
        Throwable current = exception;

        while (Objects.nonNull(current)) {
            if (current instanceof StatusRuntimeException statusException) {
                return statusException.getStatus();
            }

            if (current instanceof StatusException statusException) {
                return statusException.getStatus();
            }

            current = current.getCause();
        }

        return null;
    }

    private Throwable findMappedCause(Throwable exception) {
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

    private String getErrorMessage(Throwable exception, Status grpcStatus, ErrorDetails details) {
        if (Objects.nonNull(grpcStatus)) {
            return getGrpcErrorMessage(grpcStatus, details);
        }

        if (isInternalServerError(details)) {
            return Constants.Errors.INTERNAL_SERVER_ERROR;
        }

        if (exception instanceof BindException bindException) {
            return getValidationMessage(bindException);
        }

        if (exception instanceof ConstraintViolationException violationException) {
            return getValidationMessage(violationException);
        }

        return Objects.nonNull(exception.getMessage()) ? exception.getMessage() : details.error();
    }

    private String getGrpcErrorMessage(Status grpcStatus, ErrorDetails details) {
        return Objects.nonNull(grpcStatus.getDescription()) ? grpcStatus.getDescription() : details.error();
    }

    private String getValidationMessage(BindException exception) {
        return exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse(VALIDATION_FAILED);
    }

    private String getValidationMessage(ConstraintViolationException exception) {
        return exception.getConstraintViolations()
                .stream()
                .sorted(Comparator.comparing(
                        violation -> violation.getPropertyPath().toString()
                ))
                .map(ConstraintViolation::getMessage)
                .findFirst()
                .orElse(VALIDATION_FAILED);
    }

    private void logUnexpectedException(Throwable exception, ErrorDetails details) {
        if (isInternalServerError(details)) {
            log.error(UNEXPECTED_GRPC_EXCEPTION, exception);
        }
    }

    private StatusRuntimeException createStatusRuntimeException(String message, ErrorDetails details) {
        Metadata trailers = createTrailers(details);

        return Status.fromCode(getGrpcStatusCode(details))
                .withDescription(message)
                .asRuntimeException(trailers);
    }

    private Metadata createTrailers(ErrorDetails details) {
        Metadata trailers = new Metadata();

        trailers.put(ERROR_KEY, details.error());
        trailers.put(TIMESTAMP_KEY, LocalDateTime.now().toString());
        trailers.put(HTTP_STATUS_KEY, String.valueOf(details.status()));

        return trailers;
    }

    private boolean isInternalServerError(ErrorDetails details) {
        return details.status() == INTERNAL_SERVER_ERROR.status();
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next
    ) {
        try {
            ServerCall.Listener<ReqT> listener = next.startCall(call, headers);

            return new ExceptionHandlingListener<>(call, listener);
        } catch (Exception exception) {
            closeWithError(call, exception);

            return new ServerCall.Listener<>() {
            };
        }
    }

    private void closeWithError(ServerCall<?, ?> call, Throwable exception) {
        StatusRuntimeException grpcException = toStatusRuntimeException(exception);

        Metadata trailers = Status.trailersFromThrowable(grpcException);

        call.close(grpcException.getStatus(), Objects.nonNull(trailers) ? trailers : new Metadata());
    }

    private class ExceptionHandlingListener<ReqT, RespT> extends ServerCall.Listener<ReqT> {

        private final ServerCall<ReqT, RespT> call;
        private final ServerCall.Listener<ReqT> delegate;

        private boolean errorHandled;

        private ExceptionHandlingListener(ServerCall<ReqT, RespT> call, ServerCall.Listener<ReqT> delegate) {
            this.call = call;
            this.delegate = delegate;
        }

        @Override
        public void onMessage(ReqT message) {
            handle(() -> delegate.onMessage(message));
        }

        @Override
        public void onHalfClose() {
            handle(delegate::onHalfClose);
        }

        @Override
        public void onCancel() {
            handle(delegate::onCancel);
        }

        @Override
        public void onComplete() {
            handle(delegate::onComplete);
        }

        @Override
        public void onReady() {
            handle(delegate::onReady);
        }

        private void handle(Runnable action) {
            if (errorHandled) {
                return;
            }

            try {
                action.run();
            } catch (Exception exception) {
                errorHandled = true;
                closeWithError(call, exception);
            }
        }
    }
}
