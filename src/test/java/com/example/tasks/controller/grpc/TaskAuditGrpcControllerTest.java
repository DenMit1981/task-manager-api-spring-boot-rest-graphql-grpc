package com.example.tasks.controller.grpc;

import com.example.tasks.controller.grpc.handler.GrpcResponseHandler;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.proto.*;
import com.example.tasks.service.grpc.TaskAuditGrpcService;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Errors.AUDIT_NOT_FOUND;
import static com.example.tasks.util.Constants.Grpc.AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
class TaskAuditGrpcControllerTest {

    @Autowired
    private TaskAuditGrpcController taskAuditGrpcController;

    @MockitoBean
    private TaskAuditGrpcService auditGrpcService;

    @MockitoBean
    private GrpcResponseHandler responseHandler;

    private Object operationResult;

    @BeforeEach
    void setUp() {
        operationResult = null;

        doAnswer(invocation -> {
            GrpcResponseHandler.GrpcOperation<?> operation = invocation.getArgument(1);
            operationResult = operation.execute();
            return null;
        }).when(responseHandler).execute(any(), any());
    }

    @Test
    void getAllAudits_shouldReturnAuditsWhenAuditsExist() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        EmptyRequest request = EmptyRequest.newBuilder().build();

        AuditListReply expectedResponse = createAuditListReply();

        when(auditGrpcService.getAllAudits()).thenReturn(expectedResponse);

        taskAuditGrpcController.getAllAudits(request, responseObserver);

        assertEquals(expectedResponse, operationResult);

        verify(auditGrpcService).getAllAudits();
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void getAllAudits_shouldReturnEmptyListWhenNoAuditsExist() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        EmptyRequest request = EmptyRequest.newBuilder().build();

        AuditListReply expectedResponse = AuditListReply.newBuilder().build();

        when(auditGrpcService.getAllAudits()).thenReturn(expectedResponse);

        taskAuditGrpcController.getAllAudits(request, responseObserver);

        assertEquals(expectedResponse, operationResult);
        assertEquals(0, ((AuditListReply) operationResult).getAuditsCount());

        verify(auditGrpcService).getAllAudits();
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void getAllAudits_shouldThrowAccessDeniedExceptionWhenAccessIsDenied() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        EmptyRequest request = EmptyRequest.newBuilder().build();

        when(auditGrpcService.getAllAudits()).thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        assertThrows(AccessDeniedException.class, () -> taskAuditGrpcController.getAllAudits(request, responseObserver));

        verify(auditGrpcService).getAllAudits();
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void getAuditsByTaskId_shouldReturnAuditsWhenAuditsExist() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        AuditListReply expectedResponse = createAuditListReply();

        when(auditGrpcService.getAuditsByTaskId(TASK_ID)).thenReturn(expectedResponse);

        taskAuditGrpcController.getAuditsByTaskId(request, responseObserver);

        assertEquals(expectedResponse, operationResult);

        verify(auditGrpcService).getAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void getAuditsByTaskId_shouldReturnEmptyListWhenNoAuditsExist() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        AuditListReply expectedResponse = AuditListReply.newBuilder().build();

        when(auditGrpcService.getAuditsByTaskId(TASK_ID)).thenReturn(expectedResponse);

        taskAuditGrpcController.getAuditsByTaskId(request, responseObserver);

        assertEquals(expectedResponse, operationResult);
        assertEquals(0, ((AuditListReply) operationResult).getAuditsCount());

        verify(auditGrpcService).getAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void getAuditsByTaskId_shouldThrowTaskAccessDeniedExceptionWhenExecutorAccessIsDenied() {
        StreamObserver<AuditListReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        when(auditGrpcService.getAuditsByTaskId(TASK_ID)).thenThrow(new TaskAccessDeniedException(ACCESS_DENIED));

        assertThrows(TaskAccessDeniedException.class,
                () -> taskAuditGrpcController.getAuditsByTaskId(request, responseObserver)
        );

        verify(auditGrpcService).getAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void deleteAuditsByTaskId_shouldReturnSuccessWhenAuditsAreDeleted() {
        StreamObserver<OperationReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        OperationReply expectedResponse = OperationReply.newBuilder()
                .setSuccess(true)
                .setMessage(String.format(AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY, TASK_ID))
                .build();

        when(auditGrpcService.deleteAuditsByTaskId(TASK_ID)).thenReturn(expectedResponse);

        taskAuditGrpcController.deleteAuditsByTaskId(request, responseObserver);

        assertEquals(expectedResponse, operationResult);

        verify(auditGrpcService).deleteAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void deleteAuditsByTaskId_shouldThrowAccessDeniedExceptionWhenAccessIsDenied() {
        StreamObserver<OperationReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        when(auditGrpcService.deleteAuditsByTaskId(TASK_ID))
                .thenThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR));

        assertThrows(AccessDeniedException.class,
                () -> taskAuditGrpcController.deleteAuditsByTaskId(request, responseObserver)
        );

        verify(auditGrpcService).deleteAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    @Test
    void deleteAuditsByTaskId_shouldThrowAuditNotFoundExceptionWhenAuditsDoNotExist() {
        StreamObserver<OperationReply> responseObserver = mock(StreamObserver.class);
        TaskIdRequest request = createTaskIdRequest();

        when(auditGrpcService.deleteAuditsByTaskId(TASK_ID))
                .thenThrow(new AuditNotFoundException(String.format(AUDIT_NOT_FOUND, TASK_ID)));

        assertThrows(AuditNotFoundException.class,
                () -> taskAuditGrpcController.deleteAuditsByTaskId(request, responseObserver)
        );

        verify(auditGrpcService).deleteAuditsByTaskId(TASK_ID);
        verify(responseHandler).execute(same(responseObserver), any());
    }

    private TaskIdRequest createTaskIdRequest() {
        return TaskIdRequest.newBuilder()
                .setId(TASK_ID)
                .build();
    }

    private AuditListReply createAuditListReply() {
        AuditReply auditReply = AuditReply.newBuilder()
                .setTaskId(TASK_ID)
                .setAction(AUDIT_ACTION)
                .setDetails(AUDIT_DETAILS)
                .setOccurredAt(AUDIT_OCCURRED_AT)
                .build();

        return AuditListReply.newBuilder()
                .addAudits(auditReply)
                .build();
    }
}