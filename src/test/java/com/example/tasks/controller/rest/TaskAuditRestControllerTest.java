package com.example.tasks.controller.rest;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.service.TaskAuditService;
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

import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Errors.AUDIT_NOT_FOUND;
import static com.example.tasks.util.Constants.Rest.API_AUDITS;
import static com.example.tasks.util.Constants.Rest.AUDITS_BY_TASK_ID;
import static com.example.tasks.util.Constants.Test.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureMockMvc(addFilters = false)
class TaskAuditRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskAuditService auditService;

    private TaskAuditResponseDto auditResponse;

    @BeforeEach
    void setUp() {
        auditResponse = createAuditResponseDto();
    }

    @Test
    void getAllAudits_shouldReturnAuditsWhenAuditsExist() throws Exception {
        when(auditService.getAll()).thenReturn(List.of(auditResponse));

        mockMvc.perform(get(API_AUDITS))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath(JSON_ROOT).isArray())
                .andExpect(jsonPath(JSON_LENGTH).value(1))
                .andExpect(jsonPath(JSON_FIRST_TASK_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_FIRST_ACTION).value(AUDIT_ACTION))
                .andExpect(jsonPath(JSON_FIRST_DETAILS).value(AUDIT_DETAILS))
                .andExpect(jsonPath(JSON_FIRST_OCCURRED_AT).value(AUDIT_OCCURRED_AT));

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldReturnEmptyListWhenNoAuditsExist() throws Exception {
        when(auditService.getAll()).thenReturn(List.of());

        mockMvc.perform(get(API_AUDITS))
                .andExpect(status().isOk())
                .andExpect(content().json(EMPTY_JSON_ARRAY));

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        when(auditService.getAll()).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        mockMvc.perform(get(API_AUDITS)).andExpect(status().isForbidden());

        verify(auditService).getAll();
    }

    @Test
    void getAuditsByTaskId_shouldReturnAuditsWhenAuditsExist() throws Exception {
        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of(auditResponse));

        mockMvc.perform(get(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath(JSON_ROOT).isArray())
                .andExpect(jsonPath(JSON_LENGTH).value(1))
                .andExpect(jsonPath(JSON_FIRST_TASK_ID).value(TASK_ID))
                .andExpect(jsonPath(JSON_FIRST_ACTION).value(AUDIT_ACTION))
                .andExpect(jsonPath(JSON_FIRST_DETAILS).value(AUDIT_DETAILS))
                .andExpect(jsonPath(JSON_FIRST_OCCURRED_AT).value(AUDIT_OCCURRED_AT));

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldReturnEmptyListWhenNoAuditsExist() throws Exception {
        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of());

        mockMvc.perform(get(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().json(EMPTY_JSON_ARRAY));

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldReturnBadRequestWhenTaskIdIsInvalid() throws Exception {
        mockMvc.perform(get(API_AUDITS + AUDITS_BY_TASK_ID, INVALID_TASK_ID))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(auditService);
    }

    @Test
    void getAuditsByTaskId_shouldReturnForbiddenWhenExecutorAccessIsDenied() throws Exception {
        when(auditService.getByTaskId(TASK_ID)).thenThrow(new TaskAccessDeniedException(ACCESS_DENIED));

        mockMvc.perform(get(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isForbidden());

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnTrueWhenAuditsAreDeleted() throws Exception {
        when(auditService.deleteByTaskId(TASK_ID)).thenReturn(true);

        mockMvc.perform(delete(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(TRUE_RESPONSE));

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnFalseWhenAuditsAreNotDeleted() throws Exception {
        when(auditService.deleteByTaskId(TASK_ID)).thenReturn(false);

        mockMvc.perform(delete(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isOk())
                .andExpect(content().string(FALSE_RESPONSE));

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnForbiddenWhenAccessIsDenied() throws Exception {
        when(auditService.deleteByTaskId(TASK_ID)).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        mockMvc.perform(delete(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isForbidden());

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnNotFoundWhenAuditsDoNotExist() throws Exception {
        when(auditService.deleteByTaskId(TASK_ID))
                .thenThrow(new AuditNotFoundException(String.format(AUDIT_NOT_FOUND, TASK_ID)));

        mockMvc.perform(delete(API_AUDITS + AUDITS_BY_TASK_ID, TASK_ID))
                .andExpect(status().isNotFound());

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnBadRequestWhenTaskIdIsInvalid() throws Exception {
        mockMvc.perform(delete(API_AUDITS + AUDITS_BY_TASK_ID, INVALID_TASK_ID))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(auditService);
    }

    private TaskAuditResponseDto createAuditResponseDto() {
        return new TaskAuditResponseDto(TASK_ID, AUDIT_ACTION, AUDIT_DETAILS, AUDIT_OCCURRED_AT);
    }
}


