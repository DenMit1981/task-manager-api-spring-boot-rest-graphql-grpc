package com.example.tasks.controller.grpc;

import com.example.tasks.controller.grpc.handler.GrpcResponseHandler;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.exceptions.TaskNotFoundException;
import com.example.tasks.exceptions.UserNotFoundException;
import com.example.tasks.proto.*;
import com.example.tasks.service.grpc.TaskGrpcService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
class TaskGrpcControllerTest {

    @Autowired
    private TaskGrpcController taskGrpcController;

    @MockitoBean
    private TaskGrpcService taskGrpcService;

    @Autowired
    private GrpcResponseHandler responseHandler;

    @Test
    void createTask_shouldCreateTask() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        CreateTaskRequest request = createTaskRequest();

        taskGrpcController.createTask(request, observer);

        verify(taskGrpcService).createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR_EMAIL);

        verify(observer).onCompleted();
    }

    @Test
    void createTask_shouldReturnNotFoundWhenUserDoesNotExist() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        CreateTaskRequest request = createTaskRequest();

        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, "email", EXECUTOR_EMAIL)))
                .when(taskGrpcService)
                .createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR_EMAIL);

        taskGrpcController.createTask(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void createTask_shouldReturnForbiddenWhenAccessIsDenied() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        CreateTaskRequest request = createTaskRequest();

        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR))
                .when(taskGrpcService).createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR_EMAIL);

        taskGrpcController.createTask(request, observer);

        verifyGrpcError(observer, Status.Code.PERMISSION_DENIED);
    }

    @Test
    void createTask_shouldReturnInvalidArgumentWhenTitleIsInvalid() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        CreateTaskRequest request = createTaskRequest();

        doThrow(new IllegalArgumentException(VALIDATION_FAILED))
                .when(taskGrpcService).createTask(TASK_TITLE, TASK_DESCRIPTION, EXECUTOR_EMAIL);

        taskGrpcController.createTask(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void getAllTasks_shouldReturnTasks() {
        StreamObserver<TaskListReply> observer = mock(StreamObserver.class);

        GetTasksRequest request = createGetTasksRequest();

        taskGrpcController.getAllTasks(request, observer);

        verify(taskGrpcService).getAllTasks(GRPC_PAGE, GRPC_PAGE_SIZE, List.of(GRPC_SORT_CREATED_AT_DESC));

        verify(observer).onCompleted();
    }

    @Test
    void getAllTasks_shouldPassNullWhenPageAndSizeAreNotSpecified() {
        StreamObserver<TaskListReply> observer = mock(StreamObserver.class);

        GetTasksRequest request = GetTasksRequest.newBuilder().build();

        taskGrpcController.getAllTasks(request, observer);

        verify(taskGrpcService).getAllTasks(null, null, List.of());

        verify(observer).onCompleted();
    }

    @Test
    void searchTasks_shouldReturnTasks() {
        StreamObserver<TaskListReply> observer = mock(StreamObserver.class);

        SearchTasksRequest request = createSearchTasksRequest();

        taskGrpcController.searchTasks(request, observer);

        verify(taskGrpcService).searchTasks(
                same(request),
                eq(GRPC_PAGE),
                eq(GRPC_PAGE_SIZE),
                eq(List.of(GRPC_SORT_TITLE_ASC))
        );

        verify(observer).onCompleted();
    }

    @Test
    void searchTasks_shouldPassNullWhenPageAndSizeAreNotSpecified() {
        StreamObserver<TaskListReply> observer = mock(StreamObserver.class);

        SearchTasksRequest request = SearchTasksRequest.newBuilder().build();

        taskGrpcController.searchTasks(request, observer);

        verify(taskGrpcService).searchTasks(same(request), isNull(), isNull(), eq(List.of()));

        verify(observer).onCompleted();
    }

    @Test
    void getTaskById_shouldReturnTask() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        taskGrpcController.getTaskById(request, observer);

        verify(taskGrpcService).getTaskById(TASK_ID);

        verify(observer).onCompleted();
    }

    @Test
    void getTaskById_shouldReturnNotFoundWhenTaskDoesNotExist() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, TASK_ID)))
                .when(taskGrpcService).getTaskById(TASK_ID);

        taskGrpcController.getTaskById(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void getTaskById_shouldReturnForbiddenWhenExecutorAccessesAnotherTask() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        doThrow(new TaskAccessDeniedException(ACCESS_DENIED)).when(taskGrpcService).getTaskById(TASK_ID);

        taskGrpcController.getTaskById(request, observer);

        verifyGrpcError(observer, Status.Code.PERMISSION_DENIED);
    }

    @Test
    void updateTask_shouldUpdateTask() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskRequest request = createUpdateTaskRequest();

        taskGrpcController.updateTask(request, observer);

        verify(taskGrpcService).updateTask(
                TASK_ID,
                UPDATED_TASK_TITLE,
                UPDATED_TASK_DESCRIPTION,
                UPDATED_TASK_STATUS,
                EXECUTOR_EMAIL
        );

        verify(observer).onCompleted();
    }

    @Test
    void updateTask_shouldReturnNotFoundWhenTaskDoesNotExist() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskRequest request = createUpdateTaskRequest();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, TASK_ID)))
                .when(taskGrpcService)
                .updateTask(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, UPDATED_TASK_STATUS, EXECUTOR_EMAIL);

        taskGrpcController.updateTask(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void updateTask_shouldReturnNotFoundWhenUserDoesNotExist() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskRequest request = createUpdateTaskRequest();

        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, "email", EXECUTOR_EMAIL)))
                .when(taskGrpcService)
                .updateTask(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, UPDATED_TASK_STATUS, EXECUTOR_EMAIL);

        taskGrpcController.updateTask(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void updateTask_shouldReturnForbiddenWhenAccessIsDenied() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskRequest request = createUpdateTaskRequest();

        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR))
                .when(taskGrpcService)
                .updateTask(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, UPDATED_TASK_STATUS, EXECUTOR_EMAIL);

        taskGrpcController.updateTask(request, observer);

        verifyGrpcError(observer, Status.Code.PERMISSION_DENIED);
    }

    @Test
    void updateTask_shouldReturnInvalidArgumentWhenTitleIsInvalid() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskRequest request = createUpdateTaskRequest();

        doThrow(new IllegalArgumentException(VALIDATION_FAILED))
                .when(taskGrpcService)
                .updateTask(TASK_ID, UPDATED_TASK_TITLE, UPDATED_TASK_DESCRIPTION, UPDATED_TASK_STATUS, EXECUTOR_EMAIL);

        taskGrpcController.updateTask(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void updateTaskStatus_shouldUpdateTaskStatus() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskStatusRequest request = createUpdateTaskStatusRequest();

        taskGrpcController.updateTaskStatus(request, observer);

        verify(taskGrpcService).updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS);

        verify(observer).onCompleted();
    }

    @Test
    void updateTaskStatus_shouldReturnNotFoundWhenTaskDoesNotExist() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskStatusRequest request = createUpdateTaskStatusRequest();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, TASK_ID)))
                .when(taskGrpcService)
                .updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS);

        taskGrpcController.updateTaskStatus(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void updateTaskStatus_shouldReturnForbiddenWhenExecutorCannotAccessTask() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskStatusRequest request = createUpdateTaskStatusRequest();

        doThrow(new TaskAccessDeniedException(ACCESS_DENIED))
                .when(taskGrpcService)
                .updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS);

        taskGrpcController.updateTaskStatus(request, observer);

        verifyGrpcError(observer, Status.Code.PERMISSION_DENIED);
    }

    @Test
    void updateTaskStatus_shouldReturnInvalidArgumentWhenStatusIsInvalid() {
        StreamObserver<TaskReply> observer = mock(StreamObserver.class);

        UpdateTaskStatusRequest request = createUpdateTaskStatusRequest();

        doThrow(new IllegalArgumentException(VALIDATION_FAILED))
                .when(taskGrpcService)
                .updateTaskStatus(TASK_ID, COMPLETED_TASK_STATUS);

        taskGrpcController.updateTaskStatus(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void deleteTask_shouldDeleteTask() {
        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        taskGrpcController.deleteTask(request, observer);

        verify(taskGrpcService).deleteTask(TASK_ID);

        verify(observer).onCompleted();
    }

    @Test
    void deleteTask_shouldReturnNotFoundWhenTaskDoesNotExist() {
        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        doThrow(new TaskNotFoundException(String.format(TASK_NOT_FOUND, ID_FIELD, TASK_ID)))
                .when(taskGrpcService).deleteTask(TASK_ID);

        taskGrpcController.deleteTask(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void deleteTask_shouldReturnForbiddenWhenAccessIsDenied() {
        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        TaskIdRequest request = createTaskIdRequest();

        doThrow(new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR)).when(taskGrpcService).deleteTask(TASK_ID);

        taskGrpcController.deleteTask(request, observer);

        verifyGrpcError(observer, Status.Code.PERMISSION_DENIED);
    }

    private void verifyGrpcError(StreamObserver<?> observer, Status.Code expectedCode) {
        ArgumentCaptor<Throwable> exceptionCaptor = ArgumentCaptor.forClass(Throwable.class);

        verify(observer).onError(exceptionCaptor.capture());

        assertThat(exceptionCaptor.getValue()).isInstanceOf(StatusRuntimeException.class);

        StatusRuntimeException exception = (StatusRuntimeException) exceptionCaptor.getValue();

        assertThat(exception.getStatus().getCode()).isEqualTo(expectedCode);

        verify(observer, never()).onCompleted();
    }

    private GetTasksRequest createGetTasksRequest() {
        return GetTasksRequest.newBuilder()
                .setPage(GRPC_PAGE)
                .setSize(GRPC_PAGE_SIZE)
                .addSort(GRPC_SORT_CREATED_AT_DESC)
                .build();
    }

    private SearchTasksRequest createSearchTasksRequest() {
        return SearchTasksRequest.newBuilder()
                .setPage(GRPC_PAGE)
                .setSize(GRPC_PAGE_SIZE)
                .addSort(GRPC_SORT_TITLE_ASC)
                .build();
    }

    private TaskIdRequest createTaskIdRequest() {
        return TaskIdRequest.newBuilder()
                .setId(TASK_ID)
                .build();
    }

    private CreateTaskRequest createTaskRequest() {
        return CreateTaskRequest.newBuilder()
                .setTitle(TASK_TITLE)
                .setDescription(TASK_DESCRIPTION)
                .setExecutor(EXECUTOR_EMAIL)
                .build();
    }

    private UpdateTaskRequest createUpdateTaskRequest() {
        return UpdateTaskRequest.newBuilder()
                .setId(TASK_ID)
                .setTitle(UPDATED_TASK_TITLE)
                .setDescription(UPDATED_TASK_DESCRIPTION)
                .setStatus(UPDATED_TASK_STATUS)
                .setExecutor(EXECUTOR_EMAIL)
                .build();
    }

    private UpdateTaskStatusRequest createUpdateTaskStatusRequest() {
        return UpdateTaskStatusRequest.newBuilder()
                .setId(TASK_ID)
                .setStatus(COMPLETED_TASK_STATUS)
                .build();
    }
}
