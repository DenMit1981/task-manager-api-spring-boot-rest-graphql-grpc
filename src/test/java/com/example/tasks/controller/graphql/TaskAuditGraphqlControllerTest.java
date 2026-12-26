package com.example.tasks.controller.graphql;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.service.TaskAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Errors.AUDIT_NOT_FOUND;
import static com.example.tasks.util.Constants.GraphQL.*;
import static com.example.tasks.util.Constants.Test.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class TaskAuditGraphqlControllerTest {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @MockitoBean
    private TaskAuditService auditService;

    private TaskAuditResponseDto auditResponse;

    @BeforeEach
    void setUp() {
        auditResponse = createAuditResponseDto();
    }

    @Test
    void getAllAudits_shouldReturnAuditsWhenAuditsExist() {
        when(auditService.getAll()).thenReturn(List.of(auditResponse));

        graphQlTester.document(GRAPHQL_GET_ALL_AUDITS)
                .execute()
                .path(GET_ALL_AUDITS)
                .entityList(Object.class)
                .hasSize(1);

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldReturnEmptyListWhenNoAuditsExist() {
        when(auditService.getAll()).thenReturn(List.of());

        graphQlTester.document(GRAPHQL_GET_ALL_AUDITS)
                .execute()
                .path(GET_ALL_AUDITS)
                .entityList(Object.class)
                .hasSize(0);

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        when(auditService.getAll()).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        graphQlTester.document(GRAPHQL_GET_ALL_AUDITS)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(auditService).getAll();
    }

    @Test
    void getAuditsByTaskId_shouldReturnAuditsWhenAuditsExist() {
        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of(auditResponse));

        graphQlTester.document(String.format(GRAPHQL_GET_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .path(GET_AUDITS_BY_TASK_ID)
                .entityList(Object.class)
                .hasSize(1);

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldReturnEmptyListWhenNoAuditsExist() {
        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of());

        graphQlTester.document(String.format(GRAPHQL_GET_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .path(GET_AUDITS_BY_TASK_ID)
                .entityList(Object.class)
                .hasSize(0);

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldReturnGraphQlErrorWhenExecutorAccessIsDenied() {
        when(auditService.getByTaskId(TASK_ID)).thenThrow(new TaskAccessDeniedException(ACCESS_DENIED));

        graphQlTester.document(String.format(GRAPHQL_GET_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnTrueWhenAuditsAreDeleted() {
        when(auditService.deleteByTaskId(TASK_ID)).thenReturn(true);

        graphQlTester.document(String.format(GRAPHQL_DELETE_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .path(DELETE_AUDITS_BY_TASK_ID)
                .entity(Boolean.class)
                .isEqualTo(true);

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnFalseWhenAuditsAreNotDeleted() {
        when(auditService.deleteByTaskId(TASK_ID)).thenReturn(false);

        graphQlTester.document(String.format(GRAPHQL_DELETE_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .path(DELETE_AUDITS_BY_TASK_ID)
                .entity(Boolean.class)
                .isEqualTo(false);

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnGraphQlErrorWhenAccessIsDenied() {
        when(auditService.deleteByTaskId(TASK_ID)).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        graphQlTester.document(String.format(GRAPHQL_DELETE_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnGraphQlErrorWhenAuditsAreNotFound() {
        when(auditService.deleteByTaskId(TASK_ID)).
                thenThrow(new AuditNotFoundException(String.format(AUDIT_NOT_FOUND, TASK_ID)));

        graphQlTester.document(String.format(GRAPHQL_DELETE_AUDITS_BY_TASK_ID, TASK_ID))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    private TaskAuditResponseDto createAuditResponseDto() {
        return new TaskAuditResponseDto(TASK_ID, AUDIT_ACTION, AUDIT_DETAILS, AUDIT_OCCURRED_AT);
    }
}


