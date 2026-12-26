package com.example.tasks.util;

import com.example.tasks.exceptions.*;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.validation.BindException;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;

public final class Constants {

    private Constants() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static final class Logs {

        private Logs() {
        }

        public static final String DLQ_EVENT_PROCESSING = "Processing DLQ event: taskId={}, outboxId={}";
        public static final String DLQ_EVENT_PROCESSED = "DLQ event successfully processed: taskId={}, outboxId={}";
        public static final String DLQ_EVENT_PROCESSING_FAILED = "DLQ event processing failed. Outbox ID: {}";
        public static final String DLQ_EVENT_RETRY_PUBLISHED = "Event returned to retry queue. Outbox ID: {}";
        public static final String DLQ_RETRY_PUBLISH_FAILED = "Failed to publish DLQ event to retry queue. Original message will be requeued.";
        public static final String EVENT_PROCESSED = "Event successfully processed: taskId={}, outboxId={}";
        public static final String TASK_EVENT_SAVED = "Task event saved: taskId={}, eventType={}";
        public static final String EVENT_RECEIVED = "Received event: taskId={}, type={}, outboxId={}";
        public static final String GRPC_OPERATION_FAILED = "gRPC operation failed";
        public static final String UNEXPECTED_GRAPHQL_EXCEPTION = "Unexpected GraphQL exception";
        public static final String UNEXPECTED_GRPC_EXCEPTION = "Unexpected gRPC exception";
        public static final String UNEXPECTED_REST_EXCEPTION = "Unexpected REST exception";
        public static final String OUTBOX_EVENT_PUBLISHED = "Outbox event {} published. Task ID: {}, type: {}";
        public static final String INVALID_OUTBOX_EVENT_TYPE = "Invalid event type for Outbox event {}";
        public static final String FAILED_TO_PUBLISH_OUTBOX_EVENT = "Failed to publish Outbox event {}";
        public static final String AUTHORIZATION_METADATA_MISSING = "Authorization metadata is missing";
        public static final String JWT_TOKEN_EMPTY = "JWT token is empty";
        public static final String JWT_EXTRACTED = "JWT extracted. Token length: {}";
        public static final String USER_REGISTERED_GRPC = "User registered through gRPC: {}";
        public static final String USER_AUTHENTICATED_GRPC = "User authenticated through gRPC: {}";
        public static final String USER_RETRIEVED_GRPC = "User retrieved through gRPC: id={}";
        public static final String USER_ROLE_CHANGED_GRPC = "User role changed through gRPC: id={}, role={}";
        public static final String USER_DELETED_GRPC = "User deleted through gRPC: id={}";
        public static final String EXECUTORS_RETRIEVED_GRPC = "Retrieved {} executors through gRPC";
        public static final String TASK_CREATED = "Task created: id={}";
        public static final String TASK_UPDATED = "Task updated: id={}";
        public static final String TASK_STATUS_UPDATED = "Task status updated: id={}, status={}";
        public static final String TASK_DELETED = "Task deleted: id={}";
        public static final String GET_ALL_TASKS = "GET ALL: page={}, size={}, sort={}";
        public static final String SEARCH_TASKS = "CACHE MISS: searching tasks, criteria={}, page={}, size={}, sort={}";
        public static final String GET_TASK_BY_ID = "CACHE MISS: loading task with id {} from database";
        public static final String USER_REGISTERED = "New user registered: {}";
        public static final String USER_BY_ID_LOADING = "CACHE MISS: loading user with id {} from database";
        public static final String USER_ROLE_CHANGED = "User {} role changed to {}";
        public static final String USER_DELETED = "User with id {} deleted";
        public static final String EXECUTORS_LOADING = "CACHE MISS: loading executors from database";
        public static final String SUCCESSFUL_REGISTRATION = "User %s has been successfully registered";
        public static final String TASK_AUDIT_CREATED = "Task audit created: taskId={}, action={}";
        public static final String ALL_TASK_AUDITS_LOADING = "CACHE MISS: loading all task audits from MongoDB";
        public static final String TASK_AUDITS_LOADING = "CACHE MISS: loading task audits for taskId={} from MongoDB";
        public static final String TASK_AUDITS_BY_TASK_ID_DELETED = "Task audits for task with id {} deleted from MongoDB";
    }

    public static final class Queries {

        private Queries() {
        }

        public static final String RELEASE_EXPIRED_EVENTS = """
                UPDATE task_event_outbox
                SET status = 'PENDING',
                    locked_at = NULL
                WHERE status = 'PROCESSING'
                  AND locked_at < :lockedBefore
                """;

        public static final String FIND_NEXT_EVENTS_FOR_UPDATE = """
                SELECT current_event.*
                FROM task_event_outbox current_event
                WHERE current_event.status = 'PENDING'
                  AND NOT EXISTS (
                      SELECT 1
                      FROM task_event_outbox previous_event
                      WHERE previous_event.task_id = current_event.task_id
                        AND previous_event.id < current_event.id
                        AND previous_event.status <> 'PROCESSED'
                  )
                ORDER BY current_event.id
                LIMIT :batchSize
                FOR UPDATE SKIP LOCKED
                """;

        public static final String EXISTS_TASK_BY_ID_AND_EXECUTOR_ID = """
                SELECT COUNT(t) > 0
                FROM Task t
                WHERE t.id = :taskId
                  AND t.executor.id = :userId
                """;

        public static final String FIND_ALL_EXECUTORS = """
                FROM User u
                WHERE u.role = 'ROLE_USER'
                ORDER BY u.email ASC
                """;
    }

    public static final class Errors {

        private Errors() {
        }

        public static final String TASK_NOT_FOUND = "Task with %s %s not found";
        public static final String USER_NOT_FOUND = "User with %s %s not found";
        public static final String AUDIT_NOT_FOUND = "Audits for task with id %s not found";
        public static final String PASSWORDS_DO_NOT_MATCH = "Passwords don't match";
        public static final String USER_HAS_ANOTHER_PASSWORD = "User with login %s has another password. "
                + "Go to register or enter valid credentials";
        public static final String AUTHENTICATION_REQUIRED = "Authentication required";
        public static final String USER_ALREADY_EXISTS = "User with email %s is already present";
        public static final String USER_LOGIN_NOT_FOUND = "User with this login not found. Go to register or enter valid credentials";
        public static final String ACCESS_DENIED = "You can access only tasks assigned to you";
        public static final String RABBIT_CONFIRM_FAILED = "RabbitMQ did not confirm retry message: ";
        public static final String RABBIT_MESSAGE_RETURNED = "Retry message was returned by RabbitMQ";
        public static final String UNEXPECTED_ERROR = "An unexpected error occurred";
        public static final String INTERNAL_SERVER_ERROR = "Internal server error";
        public static final String VALIDATION_FAILED = "Validation failed";
        public static final String RABBIT_NACK = "RabbitMQ NACK: ";
        public static final String RABBIT_RETURNED_MESSAGE = "RabbitMQ returned message: ";
        public static final String UNKNOWN_EVENT_TYPE = "Unknown event type: ";
        public static final String INVALID_PAGINATION_PARAMETERS = "Invalid pagination parameters";
        public static final String INVALID_SORT_FORMAT = "Invalid sort format: ";
        public static final String SORT_FIELD_NOT_ALLOWED = "Sorting by field is not allowed: ";
        public static final String OUTBOX_EVENT_NOT_FOUND = "Outbox event not found: %s";
    }

    public static final class ExceptionMappings {

        private ExceptionMappings() {
        }

        public record ErrorDetails(int status, String error) {
        }

        public static final ErrorDetails NOT_FOUND =
                new ErrorDetails(404, "NOT_FOUND");

        public static final ErrorDetails CONFLICT =
                new ErrorDetails(409, "CONFLICT");

        public static final ErrorDetails BAD_REQUEST =
                new ErrorDetails(400, "BAD_REQUEST");

        public static final ErrorDetails UNAUTHORIZED =
                new ErrorDetails(401, "UNAUTHORIZED");

        public static final ErrorDetails FORBIDDEN =
                new ErrorDetails(403, "FORBIDDEN");

        public static final ErrorDetails VALIDATION_ERROR =
                new ErrorDetails(400, "VALIDATION_ERROR");

        public static final ErrorDetails INTERNAL_SERVER_ERROR =
                new ErrorDetails(500, "INTERNAL_SERVER_ERROR");

        public static final Map<Class<? extends Exception>, ErrorDetails> ERRORS =
                Map.ofEntries(
                        Map.entry(UserNotFoundException.class, NOT_FOUND),
                        Map.entry(TaskNotFoundException.class, NOT_FOUND),
                        Map.entry(AuditNotFoundException.class, NOT_FOUND),
                        Map.entry(UserIsPresentException.class, CONFLICT),
                        Map.entry(PasswordMismatchException.class, BAD_REQUEST),
                        Map.entry(IllegalArgumentException.class, BAD_REQUEST),
                        Map.entry(WrongPasswordException.class, UNAUTHORIZED),
                        Map.entry(AccessDeniedException.class, FORBIDDEN),
                        Map.entry(TaskAccessDeniedException.class, FORBIDDEN),
                        Map.entry(ConstraintViolationException.class, VALIDATION_ERROR),
                        Map.entry(BindException.class, VALIDATION_ERROR),
                        Map.entry(AuthenticationCredentialsNotFoundException.class, UNAUTHORIZED)
                );
    }

    public static final class Validation {

        private Validation() {
        }

        public static final String TITLE_NOT_EMPTY = "Title field shouldn't be empty";
        public static final String TITLE_MAX_SIZE = "Title shouldn't be more than 15 symbols";
        public static final String DESCRIPTION_NOT_EMPTY = "Description field shouldn't be empty";
        public static final String DESCRIPTION_MAX_SIZE = "Description shouldn't be more than 100 symbols";
        public static final String EXECUTOR_NOT_EMPTY = "Executor field shouldn't be empty";
        public static final String TASK_ID_NOT_NULL = "Task ID shouldn't be null";
        public static final String TASK_ID_POSITIVE = "Task ID must be positive";
        public static final String STATUS_NOT_NULL = "Status shouldn't be null";
        public static final String STATUS_NOT_EMPTY = "Status field shouldn't be empty";
        public static final String NAME_NOT_BLANK = "Enter name";
        public static final String EMAIL_NOT_BLANK = "Enter email";
        public static final String EMAIL_INVALID = "Enter a valid email";
        public static final String PASSWORD_NOT_BLANK = "Enter password";
        public static final String PASSWORD_CONFIRM_NOT_BLANK = "Confirm password";
        public static final String PASSWORD_MIN_SIZE = "Password shouldn't be less than 4 symbols";
        public static final int TITLE_MAX_LENGTH = 15;
        public static final int DESCRIPTION_MAX_LENGTH = 100;
        public static final int PASSWORD_MIN_LENGTH = 4;
        public static final int DEFAULT_PAGE = 0;
        public static final int DEFAULT_PAGE_SIZE = 10;
        public static final int MAX_PAGE_SIZE = 100;
        public static final int MIN_PAGE_SIZE = 1;
        public static final int SORT_PARTS_COUNT = 2;

        public static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
                Constants.Task.ID_FIELD,
                Constants.Task.TITLE_FIELD,
                Constants.Task.STATUS_FIELD,
                Constants.Task.CREATED_AT_FIELD,
                Constants.Task.LAST_MODIFIED_AT_FIELD,
                Constants.Task.EXECUTOR_FIELD
        );
    }

    public static final class Mapper {

        private Mapper() {
        }

        public static final String EMPTY_STRING = "";
        public static final String DEFAULT_TASK_STATUS = "NEW";
        public static final String INVALID_TASK_STATUS = "Invalid task status: ";
        public static final String ALLOWED_TASK_STATUSES = ". Allowed values: ";
        public static final String FORMAT = "yyyy-MM-dd HH:mm:ss";
        public static final String TIME_ZONE = "Europe/Moscow";
        public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(FORMAT)
                .withZone(ZoneId.of(TIME_ZONE));

    }

    public static final class Security {

        private Security() {
        }

        public static final String AUTHORIZATION_HEADER = "authorization";
        public static final String BEARER_PREFIX = "Bearer ";
        public static final String ROLE_CLAIM = "role";
        public static final String AUTHORITY_PREFIX = "";
        public static final String GRAPHQL_ENDPOINT = "/graphql";
        public static final String GRAPHIQL_ENDPOINT = "/graphiql";
        public static final String SWAGGER_UI_ENDPOINT = "/swagger-ui/**";
        public static final String API_DOCS_ENDPOINT = "/v3/api-docs/**";
        public static final String USER_REGISTER_ENDPOINT = "/api/users/register";
        public static final String USER_LOGIN_ENDPOINT = "/api/users/login";
        public static final String ADMIN_PRE_AUTHORIZE = "hasRole('ADMIN')";
        public static final String USER_PRE_AUTHORIZE = "hasAnyRole('ADMIN', 'USER')";
        public static final String ADMIN_AUTHORITY = "ROLE_ADMIN";
        public static final String ACTUATOR_HEALTH_ENDPOINT = "/actuator/health";
        public static final String ACTUATOR_INFO_ENDPOINT = "/actuator/info";
        public static final String ACTUATOR_METRICS_ENDPOINT = "/actuator/metrics";
        public static final String ACTUATOR_METRICS_PATTERN = "/actuator/metrics/**";
        public static final String ACTUATOR_PROMETHEUS_ENDPOINT = "/actuator/prometheus";
    }

    public static final class Rabbit {

        private Rabbit() {
        }

        public static final String EVENTS_QUEUE_BEAN = "taskEventsQueue";
        public static final String DLQ_QUEUE_BEAN = "taskEventsDlq";
        public static final String CREATED_ROUTING_KEY = "service.created";
        public static final String UPDATED_ROUTING_KEY = "service.updated";
        public static final String STATUS_UPDATED_ROUTING_KEY = "service.status_updated";
        public static final String DELETED_ROUTING_KEY = "service.deleted";
        public static final String DEAD_LETTER_EXCHANGE_ARGUMENT = "x-dead-letter-exchange";
        public static final String DEAD_LETTER_ROUTING_KEY_ARGUMENT = "x-dead-letter-routing-key";
        public static final String MESSAGE_TTL_ARGUMENT = "x-message-ttl";
        public static final String OUTBOX_ID_HEADER = "x-outbox-id";
        public static final String RETRY_COUNT_HEADER = "x-dlq-retry-count";
        public static final String CREATED_EVENT = "CREATED";
        public static final String UPDATED_EVENT = "UPDATED";
        public static final String STATUS_UPDATED_EVENT = "STATUS_UPDATED";
        public static final String DELETED_EVENT = "DELETED";
    }

    public static final class Cache {

        private Cache() {
        }

        public static final String TASKS = "tasks";
        public static final String USERS_BY_ID = "usersById";
        public static final String EXECUTORS = "executors";
        public static final String TASK_AUDITS = "taskAudits";
        public static final String TASK_AUDITS_BY_TASK_ID = "taskAuditsByTaskId";
        public static final String KEY_SEPARATOR = ":";
        public static final String PACKAGE_TASKS = "com.example.tasks.";
        public static final String PACKAGE_JAVA_UTIL = "java.util.";
        public static final String PACKAGE_JAVA_TIME = "java.time.";
        public static final String PACKAGE_JAVA_LANG = "java.lang.";

        public static final String ALL_TASKS_KEY =
                "'all:' + #page + ':' + #size + ':' + #sort + ':' + "
                        + "T(org.springframework.security.core.context.SecurityContextHolder)"
                        + ".getContext().getAuthentication().getName()";

        public static final String SEARCH_TASKS_KEY =
                "'search:' + #criteria + ':' + #page + ':' + #size + ':' + #sort + ':' + "
                        + "T(org.springframework.security.core.context.SecurityContextHolder)"
                        + ".getContext().getAuthentication().getName()";

        public static final String TASK_BY_ID_KEY =
                "'id:' + #id + ':' + "
                        + "T(org.springframework.security.core.context.SecurityContextHolder)"
                        + ".getContext().getAuthentication().getName()";

        public static final String USER_ID_KEY = "#userId";

        public static final String TASK_AUDITS_BY_TASK_ID_KEY =
                "#taskId + ':' + @userServiceImpl.getCurrentUser().getId()";
    }

    public static final class OpenApi {

        private OpenApi() {
        }

        public static final String TITLE = "Task Management System API";
        public static final String VERSION = "1.0";
        public static final String DESCRIPTION = "REST API documentation for Task Management System";
        public static final String SECURITY_SCHEME_NAME = "bearerAuth";
        public static final String SECURITY_SCHEME = "bearer";
        public static final String SECURITY_FORMAT = "JWT";
    }

    public static final class Rest {

        private Rest() {
        }

        public static final String API_AUDITS = "/api/audits";
        public static final String API_TASKS = "/api/tasks";
        public static final String API_USERS = "/api/users";
        public static final String AUDITS_BY_TASK_ID = "/tasks/{taskId}";
        public static final String TASK_SEARCH = "/search";
        public static final String TASK_BY_ID = "/{id}";
        public static final String TASK_STATUS = "/status";
        public static final String USER_REGISTER = "/register";
        public static final String USER_LOGIN = "/login";
        public static final String USER_BY_ID = "/{id}";
        public static final String USER_EXECUTORS = "/executors";
        public static final String USER_ROLE = "/{userId}/role";
        public static final String PAGE_PARAMETER = "page";
        public static final String SIZE_PARAMETER = "size";
        public static final String SORT_PARAMETER = "sort";
    }

    public static class GraphQL {

        private GraphQL() {
        }

        public static final String REGISTER_USER_ID = "registerUser.id";
        public static final String REGISTER_USER_NAME = "registerUser.name";
        public static final String REGISTER_USER_EMAIL = "registerUser.email";
        public static final String REGISTER_USER_ROLE = "registerUser.role";
        public static final String REGISTER_USER_MESSAGE = "registerUser.message";

        public static final String AUTHENTICATE_USER_ID = "authenticateUser.id";
        public static final String AUTHENTICATE_USER_NAME = "authenticateUser.name";
        public static final String AUTHENTICATE_USER_EMAIL = "authenticateUser.email";
        public static final String AUTHENTICATE_USER_ROLE = "authenticateUser.role";
        public static final String AUTHENTICATE_USER_TOKEN = "authenticateUser.token";

        public static final String USER_BY_ID_ID = "userById.id";
        public static final String USER_BY_ID_NAME = "userById.name";
        public static final String USER_BY_ID_EMAIL = "userById.email";
        public static final String USER_BY_ID_ROLE = "userById.role";

        public static final String EXECUTORS_FIRST_ID = "executors[0].id";
        public static final String EXECUTORS_FIRST_NAME = "executors[0].name";
        public static final String EXECUTORS_FIRST_EMAIL = "executors[0].email";
        public static final String EXECUTORS_FIRST_ROLE = "executors[0].role";
        public static final String EXECUTORS_SECOND_ID = "executors[1].id";
        public static final String EXECUTORS_SECOND_NAME = "executors[1].name";
        public static final String EXECUTORS = "executors";

        public static final String CHANGE_USER_ROLE_ID = "changeUserRole.id";
        public static final String CHANGE_USER_ROLE_NAME = "changeUserRole.name";
        public static final String CHANGE_USER_ROLE_EMAIL = "changeUserRole.email";
        public static final String CHANGE_USER_ROLE_ROLE = "changeUserRole.role";

        public static final String DELETE_USER = "deleteUser";

        public static final String CREATE_TASK_ID = "createTask.id";
        public static final String CREATE_TASK_TITLE = "createTask.title";
        public static final String CREATE_TASK_DESCRIPTION = "createTask.description";
        public static final String CREATE_TASK_STATUS = "createTask.status";
        public static final String CREATE_TASK_EXECUTOR = "createTask.executor";

        public static final String GET_ALL_TASKS_FIRST_ID = "getAllTasks[0].id";
        public static final String GET_ALL_TASKS_FIRST_TITLE = "getAllTasks[0].title";
        public static final String GET_ALL_TASKS_FIRST_STATUS = "getAllTasks[0].status";
        public static final String GET_ALL_TASKS_FIRST_EXECUTOR = "getAllTasks[0].executor";
        public static final String GET_ALL_TASKS = "getAllTasks";

        public static final String SEARCH_TASKS_FIRST_ID = "searchTasks[0].id";
        public static final String SEARCH_TASKS_FIRST_TITLE = "searchTasks[0].title";
        public static final String SEARCH_TASKS_FIRST_STATUS = "searchTasks[0].status";
        public static final String SEARCH_TASKS = "searchTasks";

        public static final String GET_TASK_BY_ID_ID = "getTaskById.id";
        public static final String GET_TASK_BY_ID_TITLE = "getTaskById.title";
        public static final String GET_TASK_BY_ID_STATUS = "getTaskById.status";

        public static final String UPDATE_TASK_ID = "updateTask.id";
        public static final String UPDATE_TASK_TITLE = "updateTask.title";
        public static final String UPDATE_TASK_STATUS = "updateTask.status";

        public static final String UPDATE_TASK_STATUS_ID = "updateTaskStatus.id";
        public static final String UPDATE_TASK_STATUS_STATUS = "updateTaskStatus.status";

        public static final String DELETE_TASK = "deleteTask";
        public static final String GET_ALL_AUDITS = "getAllAudits";
        public static final String GET_AUDITS_BY_TASK_ID = "getAuditsByTaskId";
        public static final String DELETE_AUDITS_BY_TASK_ID = "deleteAuditsByTaskId";
    }

    public static final class Grpc {

        private Grpc() {
        }

        public static final long DEFAULT_TASK_ID = 0L;
        public static final long DEFAULT_USER_ID = 0L;
        public static final String AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY = "Audits for task with id %s deleted successfully";
        public static final String TASK_DELETED_SUCCESSFULLY = "Task deleted successfully";
        public static final String USER_DELETED_SUCCESSFULLY = "User deleted successfully";
        public static final String INVALID_USER_ROLE = "Invalid user role: ";

    }

    public static final class Entity {

        private Entity() {
        }

        public static final String TASKS_TABLE = "tasks";
        public static final String USERS_TABLE = "users";
        public static final String TASK_EVENT_OUTBOX_TABLE = "task_event_outbox";
        public static final String TASK_AUDIT_COLLECTION = "task_audit";
        public static final String TITLE_COLUMN = "title";
        public static final String CREATED_AT_COLUMN = "created_at";
        public static final String LAST_MODIFIED_AT_COLUMN = "last_modified_at";
        public static final String TASK_ID_COLUMN = "task_id";
        public static final String ADMIN_ID_COLUMN = "admin_id";
        public static final String EXECUTOR_ID_COLUMN = "executor_id";
        public static final String EVENT_TYPE_COLUMN = "event_type";
        public static final String STATUS_COLUMN = "status";
        public static final String ATTEMPTS_COLUMN = "attempts";
        public static final String SENT_AT_COLUMN = "sent_at";
        public static final String LOCKED_AT_COLUMN = "locked_at";
        public static final String LAST_ERROR_COLUMN = "last_error";
        public static final String FK_TASKS_ADMIN = "fk_tasks_admin";
        public static final String FK_TASKS_EXECUTOR = "fk_tasks_executor";
        public static final String TEXT_COLUMN_TYPE = "TEXT";
        public static final int TASK_TITLE_LENGTH = 160;
        public static final int TASK_DESCRIPTION_LENGTH = 2000;
        public static final int TASK_STATUS_LENGTH = 30;
        public static final int USER_NAME_LENGTH = 100;
        public static final int USER_EMAIL_LENGTH = 254;
        public static final int USER_ROLE_LENGTH = 20;
        public static final int OUTBOX_STATUS_LENGTH = 20;
        public static final int OUTBOX_DEFAULT_ATTEMPTS = 0;
    }

    public static final class Task {

        private Task() {
        }

        public static final String ID_FIELD = "id";
        public static final String TITLE_FIELD = "title";
        public static final String STATUS_FIELD = "status";
        public static final String CREATED_AT_FIELD = "createdAt";
        public static final String LAST_MODIFIED_AT_FIELD = "lastModifiedAt";
        public static final String EXECUTOR_FIELD = "executor";
        public static final String EXECUTOR_NAME_PATH = "name";
        public static final String EXECUTOR_ID_PATH = "id";
        public static final String SORT_SEPARATOR = ",";
        public static final String DEFAULT_SORT_FIELD = "createdAt";
        public static final String LIKE_PATTERN = "%";
        public static final String UTC_TIME_ZONE = "Europe/Moscow";
        public static final String SQL_DATE_FORMAT = "YYYY-MM-DD HH24:MI:SS.US";
        public static final String TO_CHAR_FUNCTION = "to_char";
        public static final String TIMEZONE_FUNCTION = "timezone";
    }

    public static final class Test {

        private Test() {
        }

        public static final String GRPC_SERVER_RANDOM_PORT = "grpc.server.port=0";
        public static final Long TASK_ID = 1L;
        public static final int PAGE = 0;
        public static final int PAGE_SIZE = 10;
        public static final String TASK_TITLE = "Test task";
        public static final String TASK_DESCRIPTION = "Test description";
        public static final String UPDATED_TASK_TITLE = "Updated task";
        public static final String UPDATED_TASK_DESCRIPTION = "Updated description";
        public static final String EXECUTOR = "executor";
        public static final String NEW_STATUS = "NEW";
        public static final String IN_PROGRESS_STATUS = "IN_PROGRESS";
        public static final String COMPLETED_STATUS = "COMPLETED";
        public static final String CREATED_AT = "2026-12-15 10:00:00";
        public static final String LAST_MODIFIED_AT = "2026-12-15 11:00:00";
        public static final String UPDATED_AT = "2026-12-15 12:00:00";
        public static final String SORT_CREATED_AT_DESC = "createdAt,DESC";
        public static final String SORT_TITLE_ASC = "title,ASC";
        public static final String EMPTY_STRING = "";
        public static final String JSON_ROOT = "$";
        public static final String JSON_ID = "$.id";
        public static final String JSON_TITLE = "$.title";
        public static final String JSON_DESCRIPTION = "$.description";
        public static final String JSON_STATUS = "$.status";
        public static final String JSON_EXECUTOR = "$.executor";
        public static final String JSON_NAME = "$.name";
        public static final String JSON_EMAIL = "$.email";
        public static final String JSON_ROLE = "$.role";
        public static final String JSON_FIRST_ID = "$[0].id";
        public static final String JSON_FIRST_TITLE = "$[0].title";
        public static final String JSON_FIRST_STATUS = "$[0].status";
        public static final String JSON_FIRST_EMAIL = "$[0].email";
        public static final String JSON_FIRST_NAME = "$[0].name";
        public static final String JSON_FIRST_ROLE = "$[0].role";
        public static final String AUDIT_ACTION = "CREATED";
        public static final String AUDIT_DETAILS = "Task created";
        public static final String AUDIT_OCCURRED_AT = "2026-12-16 13:00:00";
        public static final String INVALID_TASK_ID = "invalid";
        public static final Long SECOND_TASK_ID = 2L;
        public static final String SECOND_AUDIT_ACTION = "TASK_UPDATED";
        public static final String SECOND_AUDIT_DETAILS = "Task was updated";
        public static final int EXPECTED_AUDITS_COUNT = 2;
        public static final int EXPECTED_SINGLE_AUDIT_COUNT = 1;
        public static final String JSON_FIRST_TASK_ID = "$[0].taskId";
        public static final String JSON_FIRST_ACTION = "$[0].action";
        public static final String JSON_FIRST_DETAILS = "$[0].details";
        public static final String JSON_FIRST_OCCURRED_AT = "$[0].occurredAt";
        public static final String EMPTY_JSON_ARRAY = "[]";
        public static final String TRUE_RESPONSE = "true";
        public static final String FALSE_RESPONSE = "false";
        public static final String ACCESS_DENIED_FOR_EXECUTOR = "Access Denied";
        public static final String CONFIRM_PASSWORD = "password";
        public static final String INVALID_EMAIL = "invalid-email";
        public static final String INVALID_ROLE = "INVALID_ROLE";
        public static final String INTERNAL_SERVER_ERROR_NAME = "INTERNAL_SERVER_ERROR";
        public static final String NEW_ROLE_PARAMETER = "newRole";
        public static final String JSON_MESSAGE = "$.message";
        public static final String JSON_ERROR = "$.error";
        public static final String JSON_TOKEN = "$.token";
        public static final String JSON_LENGTH = "$.length()";
        public static final String USER_ROLE_ADMIN = "ROLE_ADMIN";
        public static final String USER_ROLE_USER = "ROLE_USER";
        public static final Long ADMIN_ID = 10L;
        public static final Long EXECUTOR_ID = 20L;
        public static final String ADMIN_NAME = "Admin";
        public static final String ADMIN_EMAIL = "admin@test.com";
        public static final String EXECUTOR_NAME = "Test Executor";
        public static final int EXPECTED_EXECUTORS_COUNT = 2;
        public static final String TASK_TIMESTAMP = "2026-12-15T10:00:00Z";
        public static final String SORT_EXECUTOR_ASC = "executor,ASC";
        public static final String INVALID_SORT_VALUE = "title";
        public static final String TEST_EMAIL = "test@mail.com";
        public static final String UNKNOWN_USER_EMAIL = "unknown@gmail.com";
        public static final String ENCODED_PASSWORD = "encodedPassword";
        public static final Long OUTBOX_EVENT_ID = 1L;
        public static final Long OUTBOX_TASK_ID = 10L;
        public static final Long SECOND_OUTBOX_EVENT_ID = 2L;
        public static final Long SECOND_OUTBOX_TASK_ID = 20L;
        public static final int OUTBOX_BATCH_SIZE = 50;
        public static final long OUTBOX_PROCESSING_TIMEOUT = 60_000L;
        public static final String OUTBOX_BATCH_SIZE_FIELD = "batchSize";
        public static final String OUTBOX_PROCESSING_TIMEOUT_FIELD = "processingTimeout";
        public static final int EXPECTED_OUTBOX_EVENTS_COUNT = 2;
        public static final int FIRST_OUTBOX_EVENT_INDEX = 0;
        public static final int SECOND_OUTBOX_EVENT_INDEX = 1;
        public static final String DATABASE_ERROR = "Database error";
        public static final String TEMPORARY_ERROR = "Temporary error";
        public static final String PERMANENT_ERROR = "Permanent error";
        public static final String OUTBOX_EVENT_TYPE_CREATED = "CREATED";
        public static final String OUTBOX_EVENT_TYPE_UPDATED = "UPDATED";
        public static final String OUTBOX_TASK_TITLE = "Test task";
        public static final String UPDATED_OUTBOX_TASK_TITLE = "Updated task";
        public static final int OUTBOX_PREVIOUS_ATTEMPTS = 2;
        public static final int OUTBOX_INITIAL_ATTEMPTS = 0;
        public static final String OUTBOX_EXCHANGE_NAME_FIELD = "exchangeName";
        public static final String OUTBOX_CONFIRM_TIMEOUT_FIELD = "confirmTimeout";
        public static final String OUTBOX_EXCHANGE_NAME = "tasks.exchange";
        public static final long OUTBOX_CONFIRM_TIMEOUT = 5_000L;
        public static final String OUTBOX_INVALID_EVENT_TYPE = "UNKNOWN";
        public static final String OUTBOX_NACK_REASON = "Broker rejected message";
        public static final String OUTBOX_UNKNOWN_EVENT_ERROR = "Unknown event type: UNKNOWN";
        public static final String OUTBOX_RABBIT_ERROR = "RabbitMQ error";
        public static final String RETRY_QUEUE = "tasks.events.retry";
        public static final long CONFIRM_TIMEOUT = 5_000L;
        public static final long DELIVERY_TAG = 1L;
        public static final int INITIAL_RETRY_COUNT = 1;
        public static final int PREVIOUS_RETRY_COUNT = 2;
        public static final int EXPECTED_RETRY_COUNT = 3;
        public static final String RABBIT_NACK_REASON = "NACK";
        public static final byte[] EMPTY_MESSAGE_BODY = {};
        public static final String RETRY_QUEUE_FIELD = "retryQueue";
        public static final String CONFIRM_TIMEOUT_FIELD = "confirmTimeout";
        public static final int CORRELATION_DATA_ARGUMENT_INDEX = 3;
        public static final String MAPPING_ERROR = "Mapping error";
        public static final String VALIDATION_EMAIL = "test@mail.com";
        public static final String VALIDATION_PASSWORD = "password";
        public static final String VALIDATION_DIFFERENT_PASSWORD = "differentPassword";
        public static final String VALIDATION_SORT_FIELD = "createdAt";
        public static final String VALIDATION_SORT_DIRECTION = "DESC";
        public static final String VALIDATION_INVALID_SORT_FIELD = "password";
        public static final String VALIDATION_INVALID_SORT_FORMAT = "createdAt";
        public static final int INVALID_PAGE = -1;
        public static final int INVALID_PAGE_SIZE = 0;
        public static final int TOO_LARGE_PAGE_SIZE = 101;
        public static final int GRPC_PAGE = 1;
        public static final int GRPC_PAGE_SIZE = 10;
        public static final String SECOND_TASK_TITLE = "Second task";
        public static final String SECOND_TASK_DESCRIPTION = "Second description";
        public static final String SECOND_EXECUTOR = "secondExecutor";
        public static final String SEARCH_DATE = "2026-12-15";
        public static final String GRPC_SORT_CREATED_AT_DESC = "createdAt,desc";
        public static final String GRPC_SORT_TITLE_ASC = "title,asc";
        public static final String EXECUTOR_EMAIL = "user@example.com";
        public static final String UPDATED_TASK_STATUS = "IN_PROGRESS";
        public static final String COMPLETED_TASK_STATUS = "COMPLETED";
        public static final Long MISSING_TASK_ID = 999L;
        public static final Long SECOND_USER_ID = 2L;
        public static final String SECOND_USER_NAME = "Second";
        public static final String SECOND_USER_EMAIL = "second@mail.com";
        public static final String ANOTHER_PASSWORD = "anotherPassword";
        public static final String GRAPHQL_ID = "id";
        public static final String GRAPHQL_TITLE = "title";
        public static final String GRAPHQL_DESCRIPTION = "description";
        public static final String GRAPHQL_STATUS = "status";
        public static final String GRAPHQL_EXECUTOR = "executor";
        public static final String GRAPHQL_INPUT = "input";
        public static final String GRAPHQL_CRITERIA = "criteria";
        public static final String GRAPHQL_PAGE = "page";
        public static final String GRAPHQL_ID_VALUE = "1";
        public static final String GRAPHQL_MISSING_ID_VALUE = "999";
        public static final String INVALID_PAGE_VALUE = "invalid";
        public static final Long USER_ID = 1L;
        public static final String USER_ID_VALUE = "1";
        public static final String SECOND_USER_ID_VALUE = "2";
        public static final String USER_NAME = "Denis";
        public static final String USER_EMAIL = "test@mail.com";
        public static final String USER_PASSWORD = "password";
        public static final String SHORT_PASSWORD = "123";
        public static final String USER_TOKEN = "jwt-token";
        public static final String GRAPHQL_NAME = "name";
        public static final String GRAPHQL_EMAIL = "email";
        public static final String GRAPHQL_PASSWORD = "password";
        public static final String GRAPHQL_CONFIRM_PASSWORD = "confirmPassword";
        public static final String GRAPHQL_LOGIN = "login";
        public static final String GRAPHQL_USER_ID = "userId";
        public static final String GRAPHQL_NEW_ROLE = "newRole";
        public static final String GRAPHQL_INVALID_ID_FIELD = "invalid";
        public static final String GRAPHQL_INVALID_ID_VALUE = "invalid";

        public static final String CREATE_TASK_MUTATION = """
                mutation($input: TaskCreationInput!) {
                    createTask(input: $input) {
                        id
                        title
                        description
                        status
                        executor
                    }
                }
                """;

        public static final String CREATE_TASK_ID_MUTATION = """
                mutation($input: TaskCreationInput!) {
                    createTask(input: $input) {
                        id
                    }
                }
                """;

        public static final String CREATE_TASK_WITHOUT_INPUT_MUTATION = """
                mutation {
                    createTask {
                        id
                    }
                }
                """;

        public static final String GET_ALL_TASKS_QUERY = """
                query {
                    getAllTasks(
                        page: 0,
                        size: 10,
                        sort: ["createdAt,DESC"]
                    ) {
                        id
                        title
                        status
                        executor
                    }
                }
                """;

        public static final String GET_ALL_TASKS_WITHOUT_ARGUMENTS_QUERY = """
                query {
                    getAllTasks {
                        id
                        title
                    }
                }
                """;

        public static final String GET_ALL_TASKS_WITHOUT_SORT_QUERY = """
                query {
                    getAllTasks(page: 0, size: 10) {
                        id
                    }
                }
                """;

        public static final String GET_ALL_TASKS_INVALID_PAGE_QUERY = """
                query($page: Int) {
                    getAllTasks(page: $page) {
                        id
                    }
                }
                """;

        public static final String SEARCH_TASKS_QUERY = """
                query($criteria: TaskSearchInput!) {
                    searchTasks(
                        criteria: $criteria,
                        page: 0,
                        size: 10,
                        sort: ["title,ASC"]
                    ) {
                        id
                        title
                        status
                        executor
                    }
                }
                """;

        public static final String SEARCH_TASKS_WITHOUT_ARGUMENTS_QUERY = """
                query($criteria: TaskSearchInput!) {
                    searchTasks(criteria: $criteria) {
                        id
                    }
                }
                """;

        public static final String SEARCH_TASKS_WITHOUT_CRITERIA_QUERY = """
                query {
                    searchTasks {
                        id
                    }
                }
                """;

        public static final String GET_TASK_BY_ID_QUERY = """
                query($id: ID!) {
                    getTaskById(id: $id) {
                        id
                        title
                        description
                        status
                        executor
                    }
                }
                """;

        public static final String GET_TASK_BY_ID_WITHOUT_ARGUMENT_QUERY = """
                query {
                    getTaskById {
                        id
                    }
                }
                """;

        public static final String UPDATE_TASK_MUTATION = """
                mutation($input: TaskEditInput!) {
                    updateTask(input: $input) {
                        id
                        title
                        description
                        status
                        executor
                    }
                }
                """;

        public static final String UPDATE_TASK_ID_MUTATION = """
                mutation($input: TaskEditInput!) {
                    updateTask(input: $input) {
                        id
                    }
                }
                """;

        public static final String UPDATE_TASK_WITHOUT_INPUT_MUTATION = """
                mutation {
                    updateTask {
                        id
                    }
                }
                """;

        public static final String UPDATE_TASK_STATUS_MUTATION = """
                mutation($input: UpdateTaskStatusInput!) {
                    updateTaskStatus(input: $input) {
                        id
                        title
                        status
                    }
                }
                """;

        public static final String UPDATE_TASK_STATUS_ID_MUTATION = """
                mutation($input: UpdateTaskStatusInput!) {
                    updateTaskStatus(input: $input) {
                        id
                    }
                }
                """;

        public static final String UPDATE_TASK_STATUS_WITHOUT_INPUT_MUTATION = """
                mutation {
                    updateTaskStatus {
                        id
                    }
                }
                """;

        public static final String DELETE_TASK_MUTATION = """
                mutation {
                    deleteTask(id: "1")
                }
                """;

        public static final String DELETE_MISSING_TASK_MUTATION = """
                mutation {
                    deleteTask(id: "999")
                }
                """;

        public static final String DELETE_TASK_WITHOUT_ID_MUTATION = """
                mutation {
                    deleteTask
                }
                """;

        public static final String REGISTER_USER_MUTATION = """
                mutation($input: UserRegisterInput!) {
                    registerUser(input: $input) {
                        id
                        name
                        email
                        role
                        message
                    }
                }
                """;

        public static final String REGISTER_USER_ID_MUTATION = """
                mutation($input: UserRegisterInput!) {
                    registerUser(input: $input) {
                        id
                    }
                }
                """;

        public static final String REGISTER_USER_WITHOUT_INPUT_MUTATION = """
                mutation {
                    registerUser {
                        id
                    }
                }
                """;

        public static final String AUTHENTICATE_USER_MUTATION = """
                mutation($input: UserLoginInput!) {
                    authenticateUser(input: $input) {
                        id
                        name
                        email
                        role
                        token
                    }
                }
                """;

        public static final String AUTHENTICATE_USER_ID_MUTATION = """
                mutation($input: UserLoginInput!) {
                    authenticateUser(input: $input) {
                        id
                    }
                }
                """;

        public static final String AUTHENTICATE_USER_WITHOUT_INPUT_MUTATION = """
                mutation {
                    authenticateUser {
                        id
                    }
                }
                """;

        public static final String USER_BY_ID_QUERY = """
                query($id: ID!) {
                    userById(id: $id) {
                        id
                        name
                        email
                        role
                    }
                }
                """;

        public static final String USER_BY_ID_WITHOUT_ARGUMENT_QUERY = """
                query {
                    userById {
                        id
                    }
                }
                """;

        public static final String USER_BY_ID_ID_QUERY = """
                query {
                    userById(id: "1") {
                        id
                    }
                }
                """;

        public static final String EXECUTORS_QUERY = """
                query {
                    executors {
                        id
                        name
                        email
                        role
                    }
                }
                """;

        public static final String EXECUTORS_ID_QUERY = """
                query {
                    executors {
                        id
                    }
                }
                """;

        public static final String CHANGE_USER_ROLE_MUTATION = """
                mutation($userId: ID!, $newRole: Role!) {
                    changeUserRole(userId: $userId, newRole: $newRole) {
                        id
                        name
                        email
                        role
                    }
                }
                """;

        public static final String CHANGE_USER_ROLE_ID_MUTATION = """
                mutation {
                    changeUserRole(
                        userId: "1",
                        newRole: ROLE_ADMIN
                    ) {
                        id
                    }
                }
                """;

        public static final String CHANGE_USER_ROLE_WITHOUT_USER_ID_MUTATION = """
                mutation {
                    changeUserRole(newRole: ROLE_ADMIN) {
                        id
                    }
                }
                """;

        public static final String CHANGE_USER_ROLE_WITHOUT_ROLE_MUTATION = """
                mutation {
                    changeUserRole(userId: "1") {
                        id
                    }
                }
                """;

        public static final String CHANGE_USER_ROLE_WITH_INVALID_ROLE_MUTATION = """
                mutation {
                    changeUserRole(
                        userId: "1",
                        newRole: INVALID_ROLE
                    ) {
                        id
                    }
                }
                """;

        public static final String DELETE_USER_MUTATION = """
                mutation {
                    deleteUser(userId: "1")
                }
                """;

        public static final String DELETE_USER_WITHOUT_ID_MUTATION = """
                mutation {
                    deleteUser
                }
                """;

        public static final String GRAPHQL_GET_ALL_AUDITS = """
                query {
                    getAllAudits {
                        taskId
                        action
                        details
                        occurredAt
                    }
                }
                """;

        public static final String GRAPHQL_GET_AUDITS_BY_TASK_ID = """
                query {
                    getAuditsByTaskId(taskId: %d) {
                        taskId
                        action
                        details
                        occurredAt
                    }
                }
                """;

        public static final String GRAPHQL_DELETE_AUDITS_BY_TASK_ID = """
                mutation {
                    deleteAuditsByTaskId(taskId: %d)
                }
                """;
    }
}