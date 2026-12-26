package com.example.tasks.controller.rest;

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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Rest.*;
import static com.example.tasks.util.Constants.Rest.PAGE_PARAMETER;
import static com.example.tasks.util.Constants.Rest.SIZE_PARAMETER;
import static com.example.tasks.util.Constants.Rest.SORT_PARAMETER;
import static com.example.tasks.util.Constants.Test.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureMockMvc(addFilters = false)
class TaskRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    private TaskResponseDto responseDto;

    @BeforeEach
    void setUp() {
        responseDto = createTaskResponseDto(TASK_TITLE, TASK_DESCRIPTION, TaskStatus.NEW, LAST_MODIFIED_AT);
    }

    @Test
    void createTask_shouldReturnCreated() throws Exception {
        TaskCreationDto input = createTaskCreationDto();

        when(taskService.create(input)).thenReturn(responseDto);

        mockMvc.perform(post(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath(JSON_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_TITLE).value(TASK_TITLE))
                .andExpect(jsonPath(JSON_DESCRIPTION).value(TASK_DESCRIPTION))
                .andExpect(jsonPath(JSON_STATUS).value(NEW_STATUS))
                .andExpect(jsonPath(JSON_EXECUTOR).value(EXECUTOR));

        verify(taskService).create(input);
    }

    @Test
    void createTask_shouldReturnBadRequestWhenInputIsInvalid() throws Exception {
        TaskCreationDto input = new TaskCreationDto(EMPTY_STRING, TASK_DESCRIPTION, EXECUTOR);

        mockMvc.perform(post(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void createTask_shouldReturnNotFoundWhenExecutorDoesNotExist() throws Exception {
        TaskCreationDto input = createTaskCreationDto();

        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, "email", EXECUTOR)))
                .when(taskService).create(input);

        mockMvc.perform(post(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isNotFound());

        verify(taskService).create(input);
    }

    @Test
    void createTask_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        TaskCreationDto input = createTaskCreationDto();

        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR))
                .when(taskService).create(input);

        mockMvc.perform(post(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isForbidden());

        verify(taskService).create(input);
    }

    @Test
    void getAllTasks_shouldReturnTasks() throws Exception {
        when(taskService.getAll(PAGE, PAGE_SIZE, List.of(SORT_CREATED_AT_DESC)))
                .thenReturn(List.of(responseDto));

        mockMvc.perform(get(API_TASKS)
                        .param(PAGE_PARAMETER, String.valueOf(PAGE))
                        .param(SIZE_PARAMETER, String.valueOf(PAGE_SIZE))
                        .param(SORT_PARAMETER, SORT_CREATED_AT_DESC))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_FIRST_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_FIRST_TITLE).value(TASK_TITLE))
                .andExpect(jsonPath(JSON_FIRST_STATUS).value(NEW_STATUS));

        verify(taskService).getAll(PAGE, PAGE_SIZE, List.of(SORT_CREATED_AT_DESC));
    }

    @Test
    void getAllTasks_shouldPassNullParametersWhenTheyAreNotProvided() throws Exception {
        when(taskService.getAll(null, null, null))
                .thenReturn(List.of(responseDto));

        mockMvc.perform(get(API_TASKS))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_FIRST_ID).value(TASK_ID));

        verify(taskService).getAll(null, null, null);
    }

    @Test
    void getAllTasks_shouldReturnEmptyList() throws Exception {
        when(taskService.getAll(PAGE, PAGE_SIZE, null))
                .thenReturn(List.of());

        mockMvc.perform(get(API_TASKS)
                        .param(PAGE_PARAMETER, String.valueOf(PAGE))
                        .param(SIZE_PARAMETER, String.valueOf(PAGE_SIZE)))
                .andExpect(status().isOk())
                .andExpect(content().json(EMPTY_JSON_ARRAY));

        verify(taskService).getAll(PAGE, PAGE_SIZE, null);
    }

    @Test
    void searchTasks_shouldReturnFilteredTasks() throws Exception {
        TaskSearchDto criteria = createTaskSearchDto();

        when(taskService.search(criteria, PAGE, PAGE_SIZE, List.of(SORT_TITLE_ASC)))
                .thenReturn(List.of(responseDto));

        mockMvc.perform(post(API_TASKS + TASK_SEARCH)
                        .param(PAGE_PARAMETER, String.valueOf(PAGE))
                        .param(SIZE_PARAMETER, String.valueOf(PAGE_SIZE))
                        .param(SORT_PARAMETER, SORT_TITLE_ASC)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(criteria)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_FIRST_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_FIRST_TITLE).value(TASK_TITLE));

        verify(taskService).search(criteria, PAGE, PAGE_SIZE, List.of(SORT_TITLE_ASC));
    }

    @Test
    void searchTasks_shouldReturnEmptyListWhenNoTasksFound() throws Exception {
        TaskSearchDto criteria = createEmptyTaskSearchDto();

        when(taskService.search(criteria, null, null, null))
                .thenReturn(List.of());

        mockMvc.perform(post(API_TASKS + TASK_SEARCH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(criteria)))
                .andExpect(status().isOk())
                .andExpect(content().json(EMPTY_JSON_ARRAY));

        verify(taskService).search(criteria, null, null, null);
    }

    @Test
    void getTaskById_shouldReturnTask() throws Exception {
        when(taskService.getById(TASK_ID)).thenReturn(responseDto);

        mockMvc.perform(get(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_TITLE).value(TASK_TITLE))
                .andExpect(jsonPath(JSON_STATUS).value(NEW_STATUS));

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldReturnNotFoundWhenTaskDoesNotExist() throws Exception {
        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, "id", TASK_ID))).
                when(taskService).getById(TASK_ID);

        mockMvc.perform(get(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isNotFound());

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void getTaskById_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        doThrow(new TaskAccessDeniedException(ACCESS_DENIED))
                .when(taskService).getById(TASK_ID);

        mockMvc.perform(get(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isForbidden());

        verify(taskService).getById(TASK_ID);
    }

    @Test
    void updateTask_shouldReturnUpdatedTask() throws Exception {
        TaskEditDto input = createTaskEditDto();

        TaskResponseDto updatedTask = createTaskResponseDto(
                UPDATED_TASK_TITLE,
                UPDATED_TASK_DESCRIPTION,
                TaskStatus.IN_PROGRESS,
                UPDATED_AT
        );

        when(taskService.update(input)).thenReturn(updatedTask);

        mockMvc.perform(put(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_TITLE).value(UPDATED_TASK_TITLE))
                .andExpect(jsonPath(JSON_STATUS).value(IN_PROGRESS_STATUS));

        verify(taskService).update(input);
    }

    @Test
    void updateTask_shouldReturnBadRequestWhenInputIsInvalid() throws Exception {
        TaskEditDto input = new TaskEditDto(
                null,
                EMPTY_STRING,
                UPDATED_TASK_DESCRIPTION,
                IN_PROGRESS_STATUS,
                EXECUTOR
        );

        mockMvc.perform(put(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTask_shouldReturnNotFoundWhenTaskDoesNotExist() throws Exception {
        TaskEditDto input = createTaskEditDto();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, "id", TASK_ID)))
                .when(taskService).update(input);

        mockMvc.perform(put(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isNotFound());

        verify(taskService).update(input);
    }

    @Test
    void updateTask_shouldReturnNotFoundWhenExecutorDoesNotExist() throws Exception {
        TaskEditDto input = createTaskEditDto();

        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, "email", EXECUTOR)))
                .when(taskService).update(input);

        mockMvc.perform(put(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isNotFound());

        verify(taskService).update(input);
    }

    @Test
    void updateTask_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        TaskEditDto input = createTaskEditDto();

        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR)).when(taskService).update(input);

        mockMvc.perform(put(API_TASKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isForbidden());

        verify(taskService).update(input);
    }

    @Test
    void updateTaskStatus_shouldReturnUpdatedTask() throws Exception {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        TaskResponseDto updatedTask = createTaskResponseDto(
                TASK_TITLE,
                TASK_DESCRIPTION,
                TaskStatus.COMPLETED,
                UPDATED_AT
        );

        when(taskService.updateStatus(input)).thenReturn(updatedTask);

        mockMvc.perform(patch(API_TASKS + TASK_STATUS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_STATUS).value(COMPLETED_STATUS));

        verify(taskService).updateStatus(input);
    }

    @Test
    void updateTaskStatus_shouldReturnBadRequestWhenInputIsInvalid() throws Exception {
        TaskStatusUpdateDto input = new TaskStatusUpdateDto(null, null);

        mockMvc.perform(patch(API_TASKS + TASK_STATUS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    void updateTaskStatus_shouldReturnNotFoundWhenTaskDoesNotExist() throws Exception {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, "id", TASK_ID)))
                .when(taskService).updateStatus(input);

        mockMvc.perform(patch(API_TASKS + TASK_STATUS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isNotFound());

        verify(taskService).updateStatus(input);
    }

    @Test
    void updateTaskStatus_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        TaskStatusUpdateDto input = createTaskStatusUpdateDto();

        doThrow(new TaskAccessDeniedException(ACCESS_DENIED)).when(taskService).updateStatus(input);

        mockMvc.perform(patch(API_TASKS + TASK_STATUS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(input)))
                .andExpect(status().isForbidden());

        verify(taskService).updateStatus(input);
    }

    @Test
    void deleteTask_shouldReturnTrue() throws Exception {
        when(taskService.delete(TASK_ID)).thenReturn(true);

        mockMvc.perform(delete(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(TRUE_RESPONSE));

        verify(taskService).delete(TASK_ID);
    }

    @Test
    void deleteTask_shouldReturnFalse() throws Exception {
        when(taskService.delete(TASK_ID)).thenReturn(false);

        mockMvc.perform(delete(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(FALSE_RESPONSE));

        verify(taskService).delete(TASK_ID);
    }

    @Test
    void deleteTask_shouldReturnNotFoundWhenTaskDoesNotExist() throws Exception {
        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, "id", TASK_ID)))
                .when(taskService).delete(TASK_ID);

        mockMvc.perform(delete(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isNotFound());

        verify(taskService).delete(TASK_ID);
    }

    @Test
    void deleteTask_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR)).when(taskService).delete(TASK_ID);

        mockMvc.perform(delete(API_TASKS + TASK_BY_ID, TASK_ID))
                .andExpect(status().isForbidden());

        verify(taskService).delete(TASK_ID);
    }

    private TaskCreationDto createTaskCreationDto() {
        return new TaskCreationDto(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR);
    }

    private TaskEditDto createTaskEditDto() {
        return new TaskEditDto(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, IN_PROGRESS_STATUS, EXECUTOR);
    }

    private TaskStatusUpdateDto createTaskStatusUpdateDto() {
        return new TaskStatusUpdateDto(TASK_ID, COMPLETED_STATUS);
    }

    private TaskSearchDto createTaskSearchDto() {
        return new TaskSearchDto(TASK_ID, TASK_TITLE, NEW_STATUS, null, null, EXECUTOR);
    }

    private TaskSearchDto createEmptyTaskSearchDto() {
        return new TaskSearchDto(null, null, null, null, null, null);
    }

    private TaskResponseDto createTaskResponseDto(String title, String description,
                                                  TaskStatus status, String lastModifiedAt) {
        return new TaskResponseDto(TASK_ID, title, description, status, CREATED_AT, lastModifiedAt, EXECUTOR);
    }

    private String toJson(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }
}

