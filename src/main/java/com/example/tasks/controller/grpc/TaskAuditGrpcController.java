package com.example.tasks.controller.grpc;

import com.example.tasks.controller.grpc.handler.GrpcResponseHandler;
import com.example.tasks.proto.*;
import com.example.tasks.service.grpc.TaskAuditGrpcService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
public class TaskAuditGrpcController extends AuditGrpcApiGrpc.AuditGrpcApiImplBase {

    private final TaskAuditGrpcService auditGrpcService;
    private final GrpcResponseHandler responseHandler;

    @Override
    public void getAllAudits(EmptyRequest request, StreamObserver<AuditListReply> responseObserver) {
        responseHandler.execute(responseObserver, auditGrpcService::getAllAudits);
    }

    @Override
    public void getAuditsByTaskId(TaskIdRequest request, StreamObserver<AuditListReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> auditGrpcService.getAuditsByTaskId(request.getId()));
    }

    @Override
    public void deleteAuditsByTaskId(TaskIdRequest request, StreamObserver<OperationReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> auditGrpcService.deleteAuditsByTaskId(request.getId()));
    }
}