package com.example.tasks.controller.grpc;

import com.example.tasks.controller.grpc.handler.GrpcResponseHandler;
import com.example.tasks.proto.*;
import com.example.tasks.service.grpc.UserGrpcService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
public class UserGrpcController extends UserGrpcApiGrpc.UserGrpcApiImplBase {

    private final UserGrpcService userGrpcService;
    private final GrpcResponseHandler responseHandler;

    @Override
    public void registerUser(UserRegisterRequest request, StreamObserver<UserRegisterReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> userGrpcService.registerUser(
                request.getName(),
                request.getPassword(),
                request.getConfirmPassword(),
                request.getEmail()
        ));
    }

    @Override
    public void authenticateUser(UserLoginRequest request, StreamObserver<UserLoginReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> userGrpcService.authenticateUser(
                request.getLogin(),
                request.getPassword()
        ));
    }

    @Override
    public void getUserById(UserIdRequest request, StreamObserver<UserReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> userGrpcService.getUserById(request.getId()));
    }

    @Override
    public void changeUserRole(ChangeUserRoleRequest request, StreamObserver<UserReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> userGrpcService.changeUserRole(
                request.getUserId(),
                request.getNewRole()
        ));
    }

    @Override
    public void deleteUser(UserIdRequest request, StreamObserver<OperationReply> responseObserver) {
        responseHandler.execute(responseObserver, () -> userGrpcService.deleteUser(request.getId()));
    }

    @Override
    public void getAllExecutors(EmptyRequest request, StreamObserver<UserListReply> responseObserver) {
        responseHandler.execute(responseObserver, userGrpcService::getAllExecutors);
    }
}