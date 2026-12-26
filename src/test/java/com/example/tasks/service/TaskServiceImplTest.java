package com.example.tasks.service;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.entity.Task;
import com.example.tasks.entity.User;
import com.example.tasks.enums.TaskStatus;
import com.example.tasks.events.TaskEvent;
import com.example.tasks.events.TaskEventPublisher;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.TaskNotFoundException;
import com.example.tasks.mapper.TaskMapper;
import com.example.tasks.repository.TaskRepository;
import com.example.tasks.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.example.tasks.util.Constants.Task.EXECUTOR_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static com.example.tasks.util.Constants.Validation.ALLOWED_SORT_FIELDS;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskEventPublisher eventPublisher;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private UserService userService;

    @Mock
    private ValidationService validationService;

    @InjectMocks
    private TaskServiceImpl taskService;

    private User admin;
    private User executor;
    private Task task;
    private TaskResponseDto responseDto;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(ADMIN_ID);
        admin.setName(ADMIN_NAME);
        admin.setEmail(ADMIN_EMAIL);

        executor = new User();
        executor.setId(EXECUTOR_ID);
        executor.setName(EXECUTOR_NAME);
        executor.setEmail(EXECUTOR_EMAIL);

        task = new Task(TASK_TITLE, TASK_DESCRIPTION);
        task.setId(TASK_ID);
        task.setAdmin(admin);
        task.setExecutor(executor);
        task.setStatus(TaskStatus.NEW);
        task.setCreatedAt(Instant.parse(TASK_TIMESTAMP));
        task.setLastModifiedAt(Instant.parse(TASK_TIMESTAMP));

        responseDto = createTaskResponseDto();
    }

    @Test
    void create_shouldCreateTaskAndPublishEventWhenInputIsValid() {
        TaskCreationDto input = createTaskCreationDto();

        when(userService.getCurrentUser()).thenReturn(admin);
        when(userService.getByLogin(EXECUTOR_EMAIL)).thenReturn(executor);
        when(taskMapper.toEntity(input)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        TaskResponseDto result = taskService.create(input);

        assertEquals(responseDto, result);
        assertEquals(admin, task.getAdmin());
        assertEquals(executor, task.getExecutor());

        verify(taskRepository).save(task);
        verify(eventPublisher).publish(any(TaskEvent.class));
        verify(taskMapper).toDto(task);
    }

    @Test
    void getAll_shouldReturnAllTasksForAdminWhenAdminRequestsTasks() {
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findAll(any(Pageable.class))).thenReturn(taskPage);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        List<TaskResponseDto> result = taskService.getAll(PAGE, PAGE_SIZE, null);

        assertEquals(1, result.size());
        assertEquals(responseDto, result.get(0));

        verify(taskRepository).findAll(any(Pageable.class));
        verify(taskRepository, never()).findAllByExecutor_Email(anyString(), any(Pageable.class));
    }

    @Test
    void getAll_shouldReturnOnlyExecutorTasksWhenRegularUserRequestsTasks() {
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.findAllByExecutor_Email(eq(EXECUTOR_EMAIL), any(Pageable.class))).thenReturn(taskPage);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        List<TaskResponseDto> result = taskService.getAll(PAGE, PAGE_SIZE, null);

        assertEquals(1, result.size());
        assertEquals(responseDto, result.get(0));

        verify(taskRepository).findAllByExecutor_Email(eq(EXECUTOR_EMAIL), any(Pageable.class));
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void getAll_shouldUseUnpagedWhenPaginationArgumentsAreNull() {
        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        List<TaskResponseDto> result = taskService.getAll(null, null, null);

        assertTrue(result.isEmpty());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(taskRepository).findAll(pageableCaptor.capture());

        assertFalse(pageableCaptor.getValue().isPaged());
    }

    @Test
    void search_shouldReturnTasksForAdminWhenAdminSearchesTasks() {
        TaskSearchDto criteria = createTaskSearchDto();
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(taskPage);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        List<TaskResponseDto> result = taskService.search(criteria, PAGE, PAGE_SIZE, null);

        assertEquals(1, result.size());
        assertEquals(responseDto, result.get(0));

        verify(taskRepository).findAll(any(Specification.class), any(Pageable.class));
        verify(userService, never()).getCurrentUser();
    }

    @Test
    void search_shouldRestrictTasksToCurrentExecutorWhenRegularUserSearchesTasks() {
        TaskSearchDto criteria = createEmptyTaskSearchDto();
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(taskPage);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        List<TaskResponseDto> result = taskService.search(criteria, PAGE, PAGE_SIZE, null);

        assertEquals(1, result.size());

        verify(userService).getCurrentUser();
        verify(taskRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void search_shouldReturnTasksWhenCriteriaIsNull() {
        Page<Task> taskPage = new PageImpl<>(List.of(task));

        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(taskPage);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        List<TaskResponseDto> result = taskService.search(null, PAGE, PAGE_SIZE, null);

        assertEquals(1, result.size());
    }

    @Test
    void getById_shouldReturnTaskForAdminWhenAdminRequestsTask() {
        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        TaskResponseDto result = taskService.getById(TASK_ID);

        assertEquals(responseDto, result);

        verify(taskRepository).findById(TASK_ID);
        verify(taskRepository, never()).existsByIdAndExecutorId(anyLong(), anyLong());
    }

    @Test
    void getById_shouldReturnTaskWhenExecutorIsAssignedToTask() {
        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID)).thenReturn(true);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        TaskResponseDto result = taskService.getById(TASK_ID);

        assertEquals(responseDto, result);

        verify(taskRepository).existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID);
        verify(taskRepository).findById(TASK_ID);
    }

    @Test
    void getById_shouldThrowTaskAccessDeniedExceptionWhenUserIsNotAssignedToTask() {
        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID)).thenReturn(false);

        assertThrows(TaskAccessDeniedException.class, () -> taskService.getById(TASK_ID));

        verify(taskRepository, never()).findById(TASK_ID);
    }

    @Test
    void getById_shouldThrowTaskNotFoundExceptionWhenTaskDoesNotExist() {
        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.getById(TASK_ID));
    }

    @Test
    void update_shouldUpdateTaskAndPublishEventWhenInputIsValid() {
        TaskEditDto input = createTaskEditDto();

        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(userService.getByLogin(EXECUTOR_EMAIL)).thenReturn(executor);
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        TaskResponseDto result = taskService.update(input);

        assertEquals(responseDto, result);
        assertEquals(executor, task.getExecutor());

        verify(taskMapper).updateEntity(input, task);
        verify(taskRepository).save(task);
        verify(eventPublisher).publish(any(TaskEvent.class));
    }

    @Test
    void updateStatus_shouldUpdateStatusAndPublishEventWhenAdminUpdatesStatus() {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));
        when(taskRepository.save(task)).thenReturn(task);
        when(taskMapper.toDto(task)).thenReturn(responseDto);

        TaskResponseDto result = taskService.updateStatus(input);

        assertEquals(responseDto, result);

        verify(taskMapper).updateStatus(input, task);
        verify(taskRepository).save(task);
        verify(eventPublisher).publish(any(TaskEvent.class));
    }

    @Test
    void updateStatus_shouldThrowTaskAccessDeniedExceptionWhenUserIsNotAssignedToTask() {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID)).thenReturn(false);

        assertThrows(TaskAccessDeniedException.class, () -> taskService.updateStatus(input));

        verify(taskRepository, never()).save(any(Task.class));
        verify(eventPublisher, never()).publish(any(TaskEvent.class));
    }

    @Test
    void delete_shouldDeleteTaskAndPublishEventWhenTaskExists() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.of(task));

        boolean result = taskService.delete(TASK_ID);

        assertTrue(result);

        verify(eventPublisher).publish(any(TaskEvent.class));
        verify(taskRepository).delete(task);
    }

    @Test
    void delete_shouldThrowTaskNotFoundExceptionWhenTaskDoesNotExist() {
        when(taskRepository.findById(TASK_ID)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> taskService.delete(TASK_ID));

        verify(taskRepository, never()).delete(any(Task.class));
        verify(eventPublisher, never()).publish(any(TaskEvent.class));
    }

    @Test
    void checkExecutorAccess_shouldAllowAccessWhenCurrentUserIsAdmin() {
        when(userService.isAdmin()).thenReturn(true);

        assertDoesNotThrow(() -> taskService.checkExecutorAccess(TASK_ID));

        verify(taskRepository, never()).existsByIdAndExecutorId(anyLong(), anyLong());
    }

    @Test
    void checkExecutorAccess_shouldAllowAccessWhenUserIsAssignedToTask() {
        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID)).thenReturn(true);

        assertDoesNotThrow(() -> taskService.checkExecutorAccess(TASK_ID));
    }

    @Test
    void checkExecutorAccess_shouldDenyAccessWhenUserIsNotAssignedToTask() {
        when(userService.isAdmin()).thenReturn(false);
        when(userService.getCurrentUser()).thenReturn(executor);
        when(taskRepository.existsByIdAndExecutorId(TASK_ID, EXECUTOR_ID)).thenReturn(false);

        assertThrows(TaskAccessDeniedException.class, () -> taskService.checkExecutorAccess(TASK_ID));
    }

    @Test
    void getAll_shouldThrowIllegalArgumentExceptionWhenPaginationParametersAreInvalid() {
        assertThrows(IllegalArgumentException.class, () -> taskService.getAll(-1, PAGE_SIZE, null));

        verify(validationService).validatePagination(-1, PAGE_SIZE);
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void getAll_shouldThrowIllegalArgumentExceptionWhenSortFormatIsInvalid() {
        doThrow(new IllegalArgumentException()).when(validationService).validateSortFormat(INVALID_SORT_VALUE);

        assertThrows(IllegalArgumentException.class,
                () -> taskService.getAll(PAGE, PAGE_SIZE, List.of(INVALID_SORT_VALUE))
        );

        verify(validationService).validateSortFormat(INVALID_SORT_VALUE);
        verify(taskRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void getAll_shouldSortByExecutorNameWhenSortingByExecutor() {
        when(userService.isAdmin()).thenReturn(true);
        when(taskRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        taskService.getAll(PAGE, PAGE_SIZE, List.of(SORT_EXECUTOR_ASC));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(taskRepository).findAll(pageableCaptor.capture());

        Sort.Order order = pageableCaptor.getValue().getSort().getOrderFor("executor.name");

        assertNotNull(order);
        assertEquals(Sort.Direction.ASC, order.getDirection());

        verify(validationService).validateSortFormat(SORT_EXECUTOR_ASC);
        verify(validationService).validateSortField(EXECUTOR_FIELD, ALLOWED_SORT_FIELDS);
    }

    private TaskCreationDto createTaskCreationDto() {
        return new TaskCreationDto(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR_EMAIL);
    }

    private TaskEditDto createTaskEditDto() {
        return new TaskEditDto(
                TASK_ID,
                UPDATED_TASK_TITLE,
                UPDATED_TASK_DESCRIPTION,
                IN_PROGRESS_STATUS,
                EXECUTOR_EMAIL
        );
    }

    private TaskStatusUpdateDto createTaskStatusUpdateDto() {
        return new TaskStatusUpdateDto(TASK_ID, COMPLETED_STATUS);
    }

    private TaskSearchDto createTaskSearchDto() {
        return new TaskSearchDto(TASK_ID, TASK_TITLE, NEW_STATUS, null, null, EXECUTOR_NAME);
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
                EXECUTOR_NAME
        );
    }
}