package com.example.tasks.swagger.schemas;

public final class RestErrorExamples {

    private RestErrorExamples() {
    }

    public static final String PASSWORDS_DO_NOT_MATCH = """
            {
              "status": 400,
              "error": "BAD_REQUEST",
              "message": "Passwords don't match",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String INVALID_TASK_STATUS = """
            {
              "status": 400,
              "error": "BAD_REQUEST",
              "message": "Invalid task status",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String INVALID_PAGINATION_OR_SORT = """
            {
              "status": 400,
              "error": "BAD_REQUEST",
              "message": "Invalid pagination or sorting parameters",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String USER_REGISTER_VALIDATION = """
            {
              "status": 400,
              "error": "VALIDATION_ERROR",
              "message": "Enter a valid email",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String USER_LOGIN_VALIDATION = """
            {
              "status": 400,
              "error": "VALIDATION_ERROR",
              "message": "Password shouldn't be less than 4 symbols",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String TASK_CREATION_VALIDATION = """
            {
              "status": 400,
              "error": "VALIDATION_ERROR",
              "message": "Title field shouldn't be empty",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String TASK_EDIT_VALIDATION = """
            {
              "status": 400,
              "error": "VALIDATION_ERROR",
              "message": "Task ID must be positive",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String TASK_STATUS_VALIDATION = """
            {
              "status": 400,
              "error": "VALIDATION_ERROR",
              "message": "Task ID shouldn't be null",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String WRONG_PASSWORD = """
            {
              "status": 401,
              "error": "UNAUTHORIZED",
              "message": "User with login user@example.com has another password. Go to register or enter valid credentials",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String UNAUTHORIZED = """
            {
              "status": 401,
              "error": "UNAUTHORIZED",
              "message": "Authentication required",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String FORBIDDEN = """
            {
              "status": 403,
              "error": "FORBIDDEN",
              "message": "Access denied",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String TASK_ACCESS_DENIED = """
            {
              "status": 403,
              "error": "FORBIDDEN",
              "message": "You don't have permission to access this task",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String USER_NOT_FOUND = """
            {
              "status": 404,
              "error": "NOT_FOUND",
              "message": "User with id 10 not found",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String EXECUTOR_NOT_FOUND = """
            {
              "status": 404,
              "error": "NOT_FOUND",
              "message": "User with email executor@example.com not found",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String TASK_NOT_FOUND = """
            {
              "status": 404,
              "error": "NOT_FOUND",
              "message": "Task with id 10 not found",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String USER_ALREADY_EXISTS = """
            {
              "status": 409,
              "error": "CONFLICT",
              "message": "User with email user@example.com is already present",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;

    public static final String INTERNAL_SERVER_ERROR = """
            {
              "status": 500,
              "error": "INTERNAL_SERVER_ERROR",
              "message": "An unexpected error occurred",
              "timestamp": "2026-12-05T14:20:39.3182253"
            }
            """;
}
