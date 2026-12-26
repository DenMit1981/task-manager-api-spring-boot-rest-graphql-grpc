package com.example.tasks.service.grpc;

import com.example.tasks.proto.*;

public interface UserGrpcService {

    UserRegisterReply registerUser(String name, String password, String confirmPassword, String email);

    UserLoginReply authenticateUser(String login, String password);

    UserReply getUserById(long id);

    UserReply changeUserRole(long userId, UserRole newRole);

    OperationReply deleteUser(long id);

    UserListReply getAllExecutors();
}
