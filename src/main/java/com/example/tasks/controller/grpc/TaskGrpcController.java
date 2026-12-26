package com.example.tasks.controller.grpc;

import com.example.tasks.controller.grpc.handler.GrpcResponseHandler;
import com.example.tasks.proto.*;
import com.example.tasks.service.grpc.TaskGrpcService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
public class TaskGrpcController extends TaskGrpcApiGrpc.TaskGrpcApiImplBase {

    private final TaskGrpcService taskGrpcService;
    private final GrpcResponseHandler responseHandler;

    @Override
    public void getAllTasks(GetTasksRequest request, StreamObserver<TaskListReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.getAllTasks(
                        request.hasPage() ? request.getPage() : null,
                        request.hasSize() ? request.getSize() : null,
                        request.getSortList()
                )
        );
    }

    @Override
    public void searchTasks(SearchTasksRequest request, StreamObserver<TaskListReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.searchTasks(
                        request,
                        request.hasPage() ? request.getPage() : null,
                        request.hasSize() ? request.getSize() : null,
                        request.getSortList()
                )
        );
    }

    @Override
    public void getTaskById(TaskIdRequest request, StreamObserver<TaskReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.getTaskById(request.getId()));
    }

    @Override
    public void createTask(CreateTaskRequest request, StreamObserver<TaskReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.createTask(
                        request.getTitle(),
                        request.getDescription(),
                        request.getExecutor()
                )
        );
    }

    @Override
    public void updateTask(UpdateTaskRequest request, StreamObserver<TaskReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.updateTask(
                        request.getId(),
                        request.getTitle(),
                        request.getDescription(),
                        request.getStatus(),
                        request.getExecutor()
                )
        );
    }

    @Override
    public void updateTaskStatus(UpdateTaskStatusRequest request, StreamObserver<TaskReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.updateTaskStatus(
                request.getId(), request.getStatus()));
    }

    @Override
    public void deleteTask(TaskIdRequest request, StreamObserver<OperationReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> taskGrpcService.deleteTask(request.getId()));
    }
}