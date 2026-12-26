package com.example.tasks.service.grpc;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.enums.TaskStatus;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.proto.OperationReply;
import com.example.tasks.proto.SearchTasksRequest;
import com.example.tasks.proto.TaskListReply;
import com.example.tasks.proto.TaskReply;
import com.example.tasks.service.TaskService;
import com.example.tasks.service.ValidationService;
import com.example.tasks.service.grpc.impl.TaskGrpcServiceImpl;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Grpc.DEFAULT_TASK_ID;
import static com.example.tasks.util.Constants.Grpc.TASK_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskGrpcServiceImplTest {

    @Mock
    private TaskService taskService;

    @Mock
    private ValidationService validationService;

    @InjectMocks
    private TaskGrpcServiceImpl taskGrpcService;

    @Test
    void createTask_shouldValidateAndReturnTaskReply() {
        TaskCreationDto dto = createTaskCreationDto();
        TaskResponseDto response = createTaskResponseDto();

        when(taskService.create(dto)).thenReturn(response);

        TaskReply result = taskGrpcService.createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR);

        assertTaskReply(result, response);

        verify(validationService).validate(dto);
        verify(taskService).create(dto);
    }

    @Test
    void createTask_shouldThrowConstraintViolationExceptionWhenValidationFails() {
        TaskCreationDto dto = createTaskCreationDto();
        ConstraintViolationException exception = createValidationException();

        doThrow(exception).when(validationService).validate(dto);

        assertThrows(
                ConstraintViolationException.class,
                () -> taskGrpcService.createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR)
        );

        verify(validationService).validate(dto);
        verifyNoInteractions(taskService);
    }

    @Test
    void createTask_shouldThrowAccessDeniedExceptionWhenUserHasNoAdminRole() {
        TaskCreationDto dto = createTaskCreationDto();

        doThrow(createSpringAccessDeniedException()).when(taskService).create(dto);

        assertThrows(
                AccessDeniedException.class,
                () -> taskGrpcService.createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR)
        );

        verify(validationService).validate(dto);
        verify(taskService).create(dto);
    }

    @Test
    void getAllTasks_shouldReturnTaskListReply() {
        List<TaskResponseDto> tasks = List.of(createTaskResponseDto());

        when(taskService.getAll(PAGE, PAGE_SIZE, List.of(SORT_CREATED_AT_DESC))).thenReturn(tasks);

        TaskListReply result = taskGrpcService.getAllTasks(PAGE, PAGE_SIZE, List.of(SORT_CREATED_AT_DESC));

        assertEquals(1, result.getTasksCount());
        assertTaskReply(result.getTasks(0), tasks.getFirst());

        verify(taskService).getAll(PAGE, PAGE_SIZE, List.of(SORT_CREATED_AT_DESC));
    }

    @Test
    void getAllTasks_shouldReturnEmptyTaskList() {
        when(taskService.getAll(PAGE, PAGE_SIZE, null)).thenReturn(List.of());

        TaskListReply result = taskGrpcService.getAllTasks(PAGE, PAGE_SIZE, null);

        assertEquals(0, result.getTasksCount());

        verify(taskService).getAll(PAGE, PAGE_SIZE, null);
    }

    @Test
    void getAllTasks_shouldThrowIllegalArgumentExceptionWhenPaginationIsInvalid() {
        doThrow(new IllegalArgumentException(INVALID_PAGINATION_PARAMETERS))
                .when(taskService).getAll(INVALID_PAGE, PAGE_SIZE, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> taskGrpcService.getAllTasks(INVALID_PAGE, PAGE_SIZE, null)
        );

        verify(taskService).getAll(INVALID_PAGE, PAGE_SIZE, null);
    }

    @Test
    void getAllTasks_shouldThrowIllegalArgumentExceptionWhenSortIsInvalid() {
        List<String> sort = List.of(INVALID_PAGE_VALUE);

        doThrow(new IllegalArgumentException(INVALID_SORT_FORMAT + INVALID_PAGE))
                .when(taskService).getAll(PAGE, PAGE_SIZE, sort);

        assertThrows(
                IllegalArgumentException.class,
                () -> taskGrpcService.getAllTasks(PAGE, PAGE_SIZE, sort)
        );

        verify(taskService).getAll(PAGE, PAGE_SIZE, sort);
    }

    @Test
    void getAllTasks_shouldConvertAllTasksToReplies() {
        TaskResponseDto firstTask = createTaskResponseDto();
        TaskResponseDto secondTask = createSecondTaskResponseDto();

        when(taskService.getAll(PAGE, PAGE_SIZE, null)).thenReturn(List.of(firstTask, secondTask));

        TaskListReply result = taskGrpcService.getAllTasks(PAGE, PAGE_SIZE, null);

        assertEquals(2, result.getTasksCount());
        assertTaskReply(result.getTasks(0), firstTask);
        assertTaskReply(result.getTasks(1), secondTask);

        verify(taskService).getAll(PAGE, PAGE_SIZE, null);
    }

    @Test
    void searchTasks_shouldConvertRequestAndReturnTaskListReply() {
        SearchTasksRequest request = createSearchTasksRequest();
        TaskSearchDto criteria = createTaskSearchDto();

        List<TaskResponseDto> tasks = List.of(createTaskResponseDto());

        when(taskService.search(criteria, PAGE, PAGE_SIZE, null)).thenReturn(tasks);

        TaskListReply result = taskGrpcService.searchTasks(request, PAGE, PAGE_SIZE, null);

        assertEquals(1, result.getTasksCount());
        assertTaskReply(result.getTasks(0), tasks.getFirst());

        verify(taskService).search(criteria, PAGE, PAGE_SIZE, null);
    }

    @Test
    void searchTasks_shouldConvertEmptyRequestToEmptyCriteria() {
        SearchTasksRequest request = SearchTasksRequest.newBuilder().build();
        TaskSearchDto criteria = createEmptyTaskSearchDto();

        when(taskService.search(criteria, PAGE, PAGE_SIZE, null)).thenReturn(List.of());

        TaskListReply result = taskGrpcService.searchTasks(request, PAGE, PAGE_SIZE, null);

        assertEquals(0, result.getTasksCount());

        verify(taskService).search(criteria, PAGE, PAGE_SIZE, null);
    }

    @Test
    void searchTasks_shouldThrowIllegalArgumentExceptionWhenPaginationIsInvalid() {
        SearchTasksRequest request = SearchTasksRequest.newBuilder().build();
        TaskSearchDto criteria = createEmptyTaskSearchDto();

        doThrow(new IllegalArgumentException(INVALID_PAGINATION_PARAMETERS))
                .when(taskService).search(criteria, INVALID_PAGE, PAGE_SIZE, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> taskGrpcService.searchTasks(request, INVALID_PAGE, PAGE_SIZE, null)
        );

        verify(taskService).search(criteria, INVALID_PAGE, PAGE_SIZE, null);
    }

    @Test
    void getTaskById_shouldReturnTaskReply() {
        TaskResponseDto response = createTaskResponseDto();

        when(taskService.getById(TASK_ID)).thenReturn(response);

        TaskReply result = taskGrpcService.getTaskById(TASK_ID);

        assertTaskReply(result, response);

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldThrowTaskAccessDeniedExceptionWhenUserIsNotAssignedToTask() {
        doThrow(createAccessDeniedException()).when(taskService).getById(TASK_ID);

        assertThrows(TaskAccessDeniedException.class, () -> taskGrpcService.getTaskById(TASK_ID));

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldReplaceNullFieldsWithEmptyValues() {
        TaskResponseDto response = createEmptyTaskResponseDto();

        when(taskService.getById(TASK_ID)).thenReturn(response);

        TaskReply result = taskGrpcService.getTaskById(TASK_ID);

        assertEquals(DEFAULT_TASK_ID, result.getId());
        assertEquals(EMPTY_STRING, result.getTitle());
        assertEquals(EMPTY_STRING, result.getDescription());
        assertEquals(EMPTY_STRING, result.getStatus());
        assertEquals(EMPTY_STRING, result.getCreatedAt());
        assertEquals(EMPTY_STRING, result.getLastModifiedAt());
        assertEquals(EMPTY_STRING, result.getExecutor());

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void updateTask_shouldValidateAndReturnTaskReply() {
        TaskEditDto dto = createTaskEditDto();
        TaskResponseDto response = createUpdatedTaskResponseDto();

        when(taskService.update(dto)).thenReturn(response);

        TaskReply result = taskGrpcService.updateTask(
                TASK_ID,
                UPDATED_TASK_TITLE,
                UPDATED_TASK_DESCRIPTION,
                UPDATED_TASK_STATUS,
                EXECUTOR
        );

        assertTaskReply(result, response);

        verify(validationService).validate(dto);
        verify(taskService).update(dto);
    }

    @Test
    void updateTask_shouldThrowConstraintViolationExceptionWhenValidationFails() {
        TaskEditDto dto = createTaskEditDto();
        ConstraintViolationException exception = createValidationException();

        doThrow(exception).when(validationService).validate(dto);

        assertThrows(
                ConstraintViolationException.class,
                () -> taskGrpcService.updateTask(
                        TASK_ID,
                        UPDATED_TASK_TITLE,
                        UPDATED_TASK_DESCRIPTION,
                        UPDATED_TASK_STATUS,
                        EXECUTOR
                )
        );

        verify(validationService).validate(dto);
        verifyNoInteractions(taskService);
    }

    @Test
    void updateTask_shouldThrowAccessDeniedExceptionWhenUserHasNoAdminRole() {
        TaskEditDto dto = createTaskEditDto();

        doThrow(createSpringAccessDeniedException()).when(taskService).update(dto);

        assertThrows(
                AccessDeniedException.class,
                () -> taskGrpcService.updateTask(
                        TASK_ID,
                        UPDATED_TASK_TITLE,
                        UPDATED_TASK_DESCRIPTION,
                        UPDATED_TASK_STATUS,
                        EXECUTOR
                )
        );

        verify(validationService).validate(dto);
        verify(taskService).update(dto);
    }

    @Test
    void updateTaskStatus_shouldValidateAndReturnTaskReply() {
        TaskStatusUpdateDto dto = createTaskStatusUpdateDto();
        TaskResponseDto response = createCompletedTaskResponseDto();

        when(taskService.updateStatus(dto)).thenReturn(response);

        TaskReply result = taskGrpcService.updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS);

        assertTaskReply(result, response);

        verify(validationService).validate(dto);
        verify(taskService).updateStatus(dto);
    }

    @Test
    void updateTaskStatus_shouldThrowConstraintViolationExceptionWhenValidationFails() {
        TaskStatusUpdateDto dto = createTaskStatusUpdateDto();
        ConstraintViolationException exception = createValidationException();

        doThrow(exception).when(validationService).validate(dto);

        assertThrows(
                ConstraintViolationException.class,
                () -> taskGrpcService.updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS)
        );

        verify(validationService).validate(dto);
        verifyNoInteractions(taskService);
    }

    @Test
    void updateTaskStatus_shouldThrowTaskAccessDeniedExceptionWhenUserIsNotAssignedToTask() {
        TaskStatusUpdateDto dto = createTaskStatusUpdateDto();

        doThrow(createAccessDeniedException()).when(taskService).updateStatus(dto);

        assertThrows(
                TaskAccessDeniedException.class,
                () -> taskGrpcService.updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS)
        );

        verify(validationService).validate(dto);
        verify(taskService).updateStatus(dto);
    }

    @Test
    void deleteTask_shouldReturnSuccessfulOperationReply() {
        when(taskService.delete(TASK_ID)).thenReturn(true);

        OperationReply result = taskGrpcService.deleteTask(TASK_ID);

        assertTrue(result.getSuccess());
        assertEquals(TASK_DELETED_SUCCESSFULLY, result.getMessage());

        verify(taskService).delete(TASK_ID);
    }

    @Test
    void deleteTask_shouldThrowAccessDeniedExceptionWhenUserHasNoAdminRole() {
        doThrow(createSpringAccessDeniedException()).when(taskService).delete(TASK_ID);

        assertThrows(AccessDeniedException.class, () -> taskGrpcService.deleteTask(TASK_ID));

        verify(taskService).delete(TASK_ID);
    }

    private TaskCreationDto createTaskCreationDto() {
        return new TaskCreationDto(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR);
    }

    private TaskEditDto createTaskEditDto() {
        return new TaskEditDto(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, UPDATED_TASK_STATUS, EXECUTOR);
    }

    private TaskStatusUpdateDto createTaskStatusUpdateDto() {
        return new TaskStatusUpdateDto(TASK_ID, COMPLETED_TASK_STATUS);
    }

    private TaskSearchDto createTaskSearchDto() {
        return new TaskSearchDto(TASK_ID, TASK_TITLE, NEW_STATUS, SEARCH_DATE, SEARCH_DATE, EXECUTOR);
    }

    private TaskSearchDto createEmptyTaskSearchDto() {
        return new TaskSearchDto(null, null, null, null, null, null);
    }

    private SearchTasksRequest createSearchTasksRequest() {
        return SearchTasksRequest.newBuilder()
                .setId(TASK_ID)
                .setTitle(TASK_TITLE)
                .setStatus(NEW_STATUS)
                .setCreatedAt(SEARCH_DATE)
                .setLastModifiedAt(SEARCH_DATE)
                .setExecutor(EXECUTOR)
                .build();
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

    private TaskResponseDto createSecondTaskResponseDto() {
        return new TaskResponseDto(
                SECOND_TASK_ID,
                SECOND_TASK_TITLE,
                SECOND_TASK_DESCRIPTION,
                TaskStatus.IN_PROGRESS,
                CREATED_AT,
                LAST_MODIFIED_AT,
                SECOND_EXECUTOR
        );
    }

    private TaskResponseDto createEmptyTaskResponseDto() {
        return new TaskResponseDto(null, null, null, null, null, null, null);
    }

    private ConstraintViolationException createValidationException() {
        return new ConstraintViolationException(Set.of());
    }

    private TaskAccessDeniedException createAccessDeniedException() {
        return new TaskAccessDeniedException(ACCESS_DENIED);
    }

    private AccessDeniedException createSpringAccessDeniedException() {
        return new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR);
    }

    private void assertTaskReply(TaskReply actual, TaskResponseDto expected) {
        assertEquals(
                Objects.isNull(expected.id()) ? DEFAULT_TASK_ID : expected.id(),
                actual.getId()
        );
        assertEquals(
                Objects.isNull(expected.title()) ? EMPTY_STRING : expected.title(),
                actual.getTitle()
        );
        assertEquals(
                Objects.isNull(expected.description()) ? EMPTY_STRING : expected.description(),
                actual.getDescription()
        );
        assertEquals(
                Objects.isNull(expected.status()) ? EMPTY_STRING : expected.status().name(),
                actual.getStatus()
        );
        assertEquals(
                Objects.isNull(expected.createdAt()) ? EMPTY_STRING : expected.createdAt(),
                actual.getCreatedAt()
        );
        assertEquals(
                Objects.isNull(expected.lastModifiedAt()) ? EMPTY_STRING : expected.lastModifiedAt(),
                actual.getLastModifiedAt()
        );
        assertEquals(
                Objects.isNull(expected.executor()) ? EMPTY_STRING : expected.executor(),
                actual.getExecutor()
        );
    }
}
