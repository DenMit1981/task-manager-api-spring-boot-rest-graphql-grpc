package com.example.tasks.service.grpc;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.proto.AuditListReply;
import com.example.tasks.proto.AuditReply;
import com.example.tasks.proto.OperationReply;
import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.grpc.impl.TaskAuditGrpcServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Errors.AUDIT_NOT_FOUND;
import static com.example.tasks.util.Constants.Grpc.AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Grpc.DEFAULT_TASK_ID;
import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskAuditGrpcServiceImplTest {

    @Mock
    private TaskAuditService auditService;

    @InjectMocks
    private TaskAuditGrpcServiceImpl taskAuditGrpcService;

    @Test
    void getAllAudits_shouldReturnAuditListReply() {
        TaskAuditResponseDto firstAudit = createAudit();
        TaskAuditResponseDto secondAudit = createSecondAudit();

        when(auditService.getAll()).thenReturn(List.of(firstAudit, secondAudit));

        AuditListReply reply = taskAuditGrpcService.getAllAudits();

        assertEquals(EXPECTED_AUDITS_COUNT, reply.getAuditsCount());
        assertAudit(reply.getAudits(0), firstAudit);
        assertAudit(reply.getAudits(1), secondAudit);

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldReturnEmptyListWhenNoAuditsExist() {
        when(auditService.getAll()).thenReturn(List.of());

        AuditListReply reply = taskAuditGrpcService.getAllAudits();

        assertTrue(reply.getAuditsList().isEmpty());

        verify(auditService).getAll();
    }

    @Test
    void getAllAudits_shouldThrowAccessDeniedExceptionWhenUserIsNotAdmin() {
        when(auditService.getAll()).thenThrow(createAccessDeniedException());

        assertThrows(AccessDeniedException.class, () -> taskAuditGrpcService.getAllAudits());

        verify(auditService).getAll();
    }

    @Test
    void getAuditsByTaskId_shouldReturnAuditListReply() {
        TaskAuditResponseDto audit = createAudit();

        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of(audit));

        AuditListReply reply = taskAuditGrpcService.getAuditsByTaskId(TASK_ID);

        assertEquals(EXPECTED_SINGLE_AUDIT_COUNT, reply.getAuditsCount());
        assertAudit(reply.getAudits(0), audit);

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldReturnEmptyListWhenNoAuditsExist() {
        when(auditService.getByTaskId(TASK_ID)).thenReturn(List.of());

        AuditListReply reply = taskAuditGrpcService.getAuditsByTaskId(TASK_ID);

        assertTrue(reply.getAuditsList().isEmpty());

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void getAuditsByTaskId_shouldThrowTaskAccessDeniedExceptionWhenUserIsNotExecutor() {
        when(auditService.getByTaskId(TASK_ID)).thenThrow(createTaskAccessDeniedException());

        assertThrows(TaskAccessDeniedException.class, () -> taskAuditGrpcService.getAuditsByTaskId(TASK_ID));

        verify(auditService).getByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnSuccessfulOperationReplyWhenServiceSucceeds() {
        when(auditService.deleteByTaskId(TASK_ID)).thenReturn(true);

        OperationReply reply = taskAuditGrpcService.deleteAuditsByTaskId(TASK_ID);

        assertSuccessfulDeleteReply(reply);

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldThrowAccessDeniedExceptionWhenUserIsNotAdmin() {
        when(auditService.deleteByTaskId(TASK_ID)).thenThrow(createAccessDeniedException());

        assertThrows(AccessDeniedException.class, () -> taskAuditGrpcService.deleteAuditsByTaskId(TASK_ID));

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteAuditsByTaskId_shouldThrowAuditNotFoundExceptionWhenAuditsDoNotExist() {
        when(auditService.deleteByTaskId(TASK_ID)).thenThrow(createAuditNotFoundException());

        assertThrows(AuditNotFoundException.class, () -> taskAuditGrpcService.deleteAuditsByTaskId(TASK_ID));

        verify(auditService).deleteByTaskId(TASK_ID);
    }

    private TaskAuditResponseDto createAudit() {
        return new TaskAuditResponseDto(TASK_ID, AUDIT_ACTION, AUDIT_DETAILS, AUDIT_OCCURRED_AT);
    }

    private TaskAuditResponseDto createSecondAudit() {
        return new TaskAuditResponseDto(SECOND_TASK_ID, SECOND_AUDIT_ACTION, SECOND_AUDIT_DETAILS, AUDIT_OCCURRED_AT);
    }

    private AccessDeniedException createAccessDeniedException() {
        return new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR);
    }

    private TaskAccessDeniedException createTaskAccessDeniedException() {
        return new TaskAccessDeniedException(ACCESS_DENIED);
    }

    private AuditNotFoundException createAuditNotFoundException() {
        return new AuditNotFoundException(String.format(AUDIT_NOT_FOUND, TASK_ID));
    }

    private void assertAudit(AuditReply actual, TaskAuditResponseDto expected) {
        assertEquals(
                Objects.isNull(expected.taskId()) ? DEFAULT_TASK_ID : expected.taskId(),
                actual.getTaskId()
        );
        assertEquals(
                Objects.isNull(expected.action()) ? EMPTY_STRING : expected.action(),
                actual.getAction()
        );
        assertEquals(
                Objects.isNull(expected.details()) ? EMPTY_STRING : expected.details(),
                actual.getDetails()
        );
        assertEquals(
                Objects.isNull(expected.occurredAt()) ? EMPTY_STRING : expected.occurredAt(),
                actual.getOccurredAt()
        );
    }

    private void assertSuccessfulDeleteReply(OperationReply reply) {
        assertTrue(reply.getSuccess());
        assertEquals(String.format(AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY, TASK_ID), reply.getMessage());
    }
}
