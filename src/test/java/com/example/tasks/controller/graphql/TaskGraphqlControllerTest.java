package com.example.tasks.controller.graphql;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.enums.TaskStatus;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.TaskNotFoundException;
import com.example.tasks.exceptions.UserNotFoundException;
import com.example.tasks.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.GraphQL.*;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class TaskGraphqlControllerTest {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @MockitoBean
    private TaskService taskService;

    private TaskResponseDto responseDto;

    @BeforeEach
    void setUp() {
        responseDto = createTaskResponseDto();
    }

    @Test
    void createTask_shouldReturnCreatedTask() {
        TaskCreationDto input = createTaskCreationDto();

        when(taskService.create(input)).thenReturn(responseDto);

        graphQlTester.document(CREATE_TASK_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskCreationInput())
                .execute()
                .path(CREATE_TASK_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(CREATE_TASK_TITLE).entity(String.class).isEqualTo(TASK_TITLE)
                .path(CREATE_TASK_DESCRIPTION).entity(String.class).isEqualTo(TASK_DESCRIPTION)
                .path(CREATE_TASK_STATUS).entity(String.class).isEqualTo(NEW_STATUS)
                .path(CREATE_TASK_EXECUTOR).entity(String.class).isEqualTo(EXECUTOR);

        verify(taskService).create(input);
    }

    @Test
    void createTask_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        TaskCreationDto input = createTaskCreationDto();

        when(taskService.create(input)).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        graphQlTester.document(CREATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskCreationInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).create(input);
    }

    @Test
    void createTask_shouldReturnGraphQlErrorWhenInputIsInvalid() {
        graphQlTester.document(CREATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createInvalidTaskCreationInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void createTask_shouldReturnGraphQlErrorWhenInputIsMissing() {
        graphQlTester.document(CREATE_TASK_WITHOUT_INPUT_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void createTask_shouldReturnGraphQlErrorWhenExecutorDoesNotExist() {
        TaskCreationDto input = createTaskCreationDto();

        when(taskService.create(input))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, "email", EXECUTOR)));

        graphQlTester.document(CREATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskCreationInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).create(input);
    }

    @Test
    void getAllTasks_shouldReturnTasks() {
        List<String> sort = List.of(SORT_CREATED_AT_DESC);

        when(taskService.getAll(PAGE, PAGE_SIZE, sort)).thenReturn(List.of(responseDto));

        graphQlTester.document(GET_ALL_TASKS_QUERY)
                .execute()
                .path(GET_ALL_TASKS_FIRST_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(GET_ALL_TASKS_FIRST_TITLE).entity(String.class).isEqualTo(TASK_TITLE)
                .path(GET_ALL_TASKS_FIRST_STATUS).entity(String.class).isEqualTo(NEW_STATUS)
                .path(GET_ALL_TASKS_FIRST_EXECUTOR).entity(String.class).isEqualTo(EXECUTOR);

        verify(taskService).getAll(PAGE, PAGE_SIZE, sort);
    }

    @Test
    void getAllTasks_shouldPassNullWhenArgumentsAreNotProvided() {
        when(taskService.getAll(null, null, null)).thenReturn(List.of(responseDto));

        graphQlTester.document(GET_ALL_TASKS_WITHOUT_ARGUMENTS_QUERY)
                .execute()
                .path(GET_ALL_TASKS_FIRST_ID)
                .entity(String.class)
                .isEqualTo(GRAPHQL_ID_VALUE);

        verify(taskService).getAll(null, null, null);
    }

    @Test
    void getAllTasks_shouldReturnEmptyList() {
        when(taskService.getAll(PAGE, PAGE_SIZE, null)).thenReturn(List.of());

        graphQlTester.document(GET_ALL_TASKS_WITHOUT_SORT_QUERY)
                .execute()
                .path(GET_ALL_TASKS)
                .entityList(Object.class)
                .hasSize(0);

        verify(taskService).getAll(PAGE, PAGE_SIZE, null);
    }

    @Test
    void getAllTasks_shouldReturnGraphQlErrorWhenPageHasInvalidType() {
        graphQlTester.document(GET_ALL_TASKS_INVALID_PAGE_QUERY)
                .variable(GRAPHQL_PAGE, INVALID_PAGE_VALUE)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void searchTasks_shouldReturnFilteredTasks() {
        TaskSearchDto criteria = createTaskSearchDto();
        List<String> sort = List.of(SORT_TITLE_ASC);

        when(taskService.search(criteria, PAGE, PAGE_SIZE, sort)).thenReturn(List.of(responseDto));

        graphQlTester.document(SEARCH_TASKS_QUERY)
                .variable(GRAPHQL_CRITERIA, createTaskSearchInput())
                .execute()
                .path(SEARCH_TASKS_FIRST_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(SEARCH_TASKS_FIRST_TITLE).entity(String.class).isEqualTo(TASK_TITLE)
                .path(SEARCH_TASKS_FIRST_STATUS).entity(String.class).isEqualTo(NEW_STATUS);

        verify(taskService).search(criteria, PAGE, PAGE_SIZE, sort);
    }

    @Test
    void searchTasks_shouldReturnEmptyListWhenNoTasksFound() {
        TaskSearchDto criteria = createEmptyTaskSearchDto();

        when(taskService.search(criteria, null, null, null)).thenReturn(List.of());

        graphQlTester.document(SEARCH_TASKS_WITHOUT_ARGUMENTS_QUERY)
                .variable(GRAPHQL_CRITERIA, Map.of())
                .execute()
                .path(SEARCH_TASKS)
                .entityList(Object.class)
                .hasSize(0);

        verify(taskService).search(criteria, null, null, null);
    }

    @Test
    void searchTasks_shouldReturnGraphQlErrorWhenCriteriaIsMissing() {
        graphQlTester.document(SEARCH_TASKS_WITHOUT_CRITERIA_QUERY)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void getTaskById_shouldReturnTask() {
        when(taskService.getById(TASK_ID)).thenReturn(responseDto);

        graphQlTester.document(GET_TASK_BY_ID_QUERY)
                .variable(GRAPHQL_ID, GRAPHQL_ID_VALUE)
                .execute()
                .path(GET_TASK_BY_ID_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(GET_TASK_BY_ID_TITLE).entity(String.class).isEqualTo(TASK_TITLE)
                .path(GET_TASK_BY_ID_STATUS).entity(String.class).isEqualTo(NEW_STATUS);

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldReturnGraphQlErrorWhenTaskDoesNotExist() {
        when(taskService.getById(MISSING_TASK_ID))
                .thenThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, MISSING_TASK_ID)));

        graphQlTester.document(GET_TASK_BY_ID_QUERY)
                .variable(GRAPHQL_ID, GRAPHQL_MISSING_ID_VALUE)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).getById(MISSING_TASK_ID);
    }

    @Test
    void getTaskById_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        when(taskService.getById(TASK_ID)).thenThrow(new TaskAccessDeniedException(ACCESS_DENIED));

        graphQlTester.document(GET_TASK_BY_ID_QUERY)
                .variable(GRAPHQL_ID, GRAPHQL_ID_VALUE)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldReturnGraphQlErrorWhenIdIsMissing() {
        graphQlTester.document(GET_TASK_BY_ID_WITHOUT_ARGUMENT_QUERY)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTask_shouldReturnUpdatedTask() {
        TaskEditDto input = createTaskEditDto();
        TaskResponseDto updatedTask = createUpdatedTaskResponseDto();

        when(taskService.update(input)).thenReturn(updatedTask);

        graphQlTester.document(UPDATE_TASK_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskEditInput())
                .execute()
                .path(UPDATE_TASK_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(UPDATE_TASK_TITLE).entity(String.class).isEqualTo(UPDATED_TASK_TITLE)
                .path(UPDATE_TASK_STATUS).entity(String.class).isEqualTo(IN_PROGRESS_STATUS);

        verify(taskService).update(input);
    }

    @Test
    void updateTask_shouldReturnGraphQlErrorWhenTaskDoesNotExist() {
        TaskEditDto input = createTaskEditDto(MISSING_TASK_ID);

        when(taskService.update(input))
                .thenThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, MISSING_TASK_ID)));

        graphQlTester.document(UPDATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskEditInput(GRAPHQL_MISSING_ID_VALUE))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).update(input);
    }

    @Test
    void updateTask_shouldReturnGraphQlErrorWhenInputIsInvalid() {
        graphQlTester.document(UPDATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createInvalidTaskEditInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTask_shouldReturnGraphQlErrorWhenInputIsMissing() {
        graphQlTester.document(UPDATE_TASK_WITHOUT_INPUT_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTask_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        TaskEditDto input = createTaskEditDto();

        when(taskService.update(input)).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        graphQlTester.document(UPDATE_TASK_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskEditInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).update(input);
    }

    @Test
    void updateTaskStatus_shouldReturnUpdatedTask() {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();
        TaskResponseDto updatedTask = createCompletedTaskResponseDto();

        when(taskService.updateStatus(input)).thenReturn(updatedTask);

        graphQlTester.document(UPDATE_TASK_STATUS_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskStatusUpdateInput())
                .execute()
                .path(UPDATE_TASK_STATUS_ID).entity(String.class).isEqualTo(GRAPHQL_ID_VALUE)
                .path(UPDATE_TASK_STATUS_STATUS).entity(String.class).isEqualTo(COMPLETED_STATUS);

        verify(taskService).updateStatus(input);
    }

    @Test
    void updateTaskStatus_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        when(taskService.updateStatus(input)).thenThrow(new TaskAccessDeniedException(ACCESS_DENIED));

        graphQlTester.document(UPDATE_TASK_STATUS_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createTaskStatusUpdateInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).updateStatus(input);
    }

    @Test
    void updateTaskStatus_shouldReturnGraphQlErrorWhenInputIsMissing() {
        graphQlTester.document(UPDATE_TASK_STATUS_WITHOUT_INPUT_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void deleteTask_shouldReturnTrue() {
        when(taskService.delete(TASK_ID)).thenReturn(true);

        graphQlTester.document(DELETE_TASK_MUTATION)
                .execute()
                .path(DELETE_TASK)
                .entity(Boolean.class)
                .isEqualTo(true);

        verify(taskService).delete(TASK_ID);
    }

    @Test
    void deleteTask_shouldReturnGraphQlErrorWhenTaskDoesNotExist() {
        when(taskService.delete(MISSING_TASK_ID))
                .thenThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, MISSING_TASK_ID)));

        graphQlTester.document(DELETE_MISSING_TASK_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).delete(MISSING_TASK_ID);
    }

    @Test
    void deleteTask_shouldReturnGraphQlErrorWhenIdIsMissing() {
        graphQlTester.document(DELETE_TASK_WITHOUT_ID_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(taskService);
    }

    @Test
    void deleteTask_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        when(taskService.delete(TASK_ID)).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        graphQlTester.document(DELETE_TASK_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(taskService).delete(TASK_ID);
    }

    private TaskCreationDto createTaskCreationDto() {
        return new TaskCreationDto(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR);
    }

    private TaskEditDto createTaskEditDto() {
        return createTaskEditDto(TASK_ID);
    }

    private TaskEditDto createTaskEditDto(Long taskId) {
        return new TaskEditDto(taskId, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, IN_PROGRESS_STATUS, EXECUTOR);
    }

    private TaskStatusUpdateDto createTaskStatusUpdateDto() {
        return new TaskStatusUpdateDto(TASK_ID, COMPLETED_STATUS);
    }

    private TaskSearchDto createTaskSearchDto() {
        return new TaskSearchDto(null, TASK_TITLE, NEW_STATUS, null, null, EXECUTOR);
    }

    private TaskSearchDto createEmptyTaskSearchDto() {
        return new TaskSearchDto(null, null, null, null, null, null);
    }

    private TaskResponseDto createTaskResponseDto() {
        return new TaskResponseDto(
                TASK_ID,
                TASK_TITLE,
                TASK_DESCRIPTION,
                TaskStatus.NEW,
                CREATED_AT,
                LAST_MODIFIED_AT,
                EXECUTOR
        );
    }

    private TaskResponseDto createUpdatedTaskResponseDto() {
        return new TaskResponseDto(
                TASK_ID,
                UPDATED_TASK_TITLE,
                UPDATED_TASK_DESCRIPTION,
                TaskStatus.IN_PROGRESS,
                CREATED_AT,
                UPDATED_AT,
                EXECUTOR
        );
    }

    private TaskResponseDto createCompletedTaskResponseDto() {
        return new TaskResponseDto(
                TASK_ID,
                TASK_TITLE,
                TASK_DESCRIPTION,
                TaskStatus.COMPLETED,
                CREATED_AT,
                UPDATED_AT,
                EXECUTOR
        );
    }

    private Map<String, Object> createTaskCreationInput() {
        return Map.of(
                GRAPHQL_TITLE, TASK_TITLE,
                GRAPHQL_DESCRIPTION, TASK_DESCRIPTION,
                GRAPHQL_EXECUTOR, EXECUTOR
        );
    }

    private Map<String, Object> createInvalidTaskCreationInput() {
        return Map.of(
                GRAPHQL_TITLE, EMPTY_STRING,
                GRAPHQL_DESCRIPTION, TASK_DESCRIPTION,
                GRAPHQL_EXECUTOR, EXECUTOR
        );
    }

    private Map<String, Object> createTaskSearchInput() {
        return Map.of(
                GRAPHQL_TITLE, TASK_TITLE,
                GRAPHQL_STATUS, NEW_STATUS,
                GRAPHQL_EXECUTOR, EXECUTOR
        );
    }

    private Map<String, Object> createTaskEditInput() {
        return createTaskEditInput(GRAPHQL_ID_VALUE);
    }

    private Map<String, Object> createTaskEditInput(String taskId) {
        return Map.of(
                GRAPHQL_ID, taskId,
                GRAPHQL_TITLE, UPDATED_TASK_TITLE,
                GRAPHQL_DESCRIPTION, UPDATED_TASK_DESCRIPTION,
                GRAPHQL_STATUS, IN_PROGRESS_STATUS,
                GRAPHQL_EXECUTOR, EXECUTOR
        );
    }

    private Map<String, Object> createInvalidTaskEditInput() {
        return Map.of(
                GRAPHQL_ID, GRAPHQL_ID_VALUE,
                GRAPHQL_TITLE, EMPTY_STRING,
                GRAPHQL_DESCRIPTION, UPDATED_TASK_DESCRIPTION,
                GRAPHQL_STATUS, IN_PROGRESS_STATUS,
                GRAPHQL_EXECUTOR, EXECUTOR
        );
    }

    private Map<String, Object> createTaskStatusUpdateInput() {
        return Map.of(
                GRAPHQL_ID, GRAPHQL_ID_VALUE,
                GRAPHQL_STATUS, COMPLETED_STATUS
        );
    }
}
