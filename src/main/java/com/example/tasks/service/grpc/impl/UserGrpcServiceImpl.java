package com.example.tasks.service.grpc.impl;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.proto.*;
import com.example.tasks.service.UserService;
import com.example.tasks.service.ValidationService;
import com.example.tasks.service.grpc.UserGrpcService;
import io.grpc.Status;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Grpc.*;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserGrpcServiceImpl implements UserGrpcService {

    private final UserService userService;
    private final ValidationService validationService;

    @Override
    public UserRegisterReply registerUser(String name, String password, String confirmPassword, String email) {
        UserRegisterRequestDto dto = new UserRegisterRequestDto(name, password, confirmPassword, email);

        validationService.validate(dto);

        UserRegisterResponseDto user = userService.registration(dto);

        log.info(USER_REGISTERED_GRPC, user.email());

        return UserRegisterReply.newBuilder()
                .setId(Objects.isNull(user.id()) ? DEFAULT_USER_ID : user.id())
                .setName(nullToEmpty(user.name()))
                .setEmail(nullToEmpty(user.email()))
                .setRole(toProtoRole(user.role()))
                .setMessage(nullToEmpty(user.message()))
                .build();
    }

    @Override
    public UserLoginReply authenticateUser(String login, String password) {
        UserLoginRequestDto dto = new UserLoginRequestDto(login, password);

        validationService.validate(dto);

        UserLoginResponseDto user = userService.authentication(dto);

        log.info(USER_AUTHENTICATED_GRPC, user.email());

        return UserLoginReply.newBuilder()
                .setId(Objects.isNull(user.id()) ? DEFAULT_USER_ID : user.id())
                .setName(nullToEmpty(user.name()))
                .setEmail(nullToEmpty(user.email()))
                .setRole(toProtoRole(user.role()))
                .setToken(nullToEmpty(user.token()))
                .build();
    }

    @Override
    public UserReply getUserById(long id) {
        UserResponseDto user = userService.getById(id);

        log.info(USER_RETRIEVED_GRPC, id);

        return toReply(user);
    }

    @Override
    public UserReply changeUserRole(long userId, UserRole newRole) {
        Role role = parseRole(newRole);

        UserResponseDto user = userService.changeUserRole(userId, role);

        log.info(USER_ROLE_CHANGED_GRPC, userId, role);

        return toReply(user);
    }

    @Override
    public OperationReply deleteUser(long id) {
        userService.deleteById(id);

        log.info(USER_DELETED_GRPC, id);

        return OperationReply.newBuilder()
                .setSuccess(true)
                .setMessage(USER_DELETED_SUCCESSFULLY)
                .build();
    }

    @Override
    public UserListReply getAllExecutors() {
        List<UserResponseDto> users = userService.getAllExecutors();

        log.info(EXECUTORS_RETRIEVED_GRPC, users.size());

        return toUserListReply(users);
    }

    private UserReply toReply(UserResponseDto user) {
        return UserReply.newBuilder()
                .setId(Objects.isNull(user.id()) ? DEFAULT_USER_ID : user.id())
                .setName(nullToEmpty(user.name()))
                .setEmail(nullToEmpty(user.email()))
                .setRole(toProtoRole(user.role()))
                .build();
    }

    private UserListReply toUserListReply(List<UserResponseDto> users) {
        UserListReply.Builder reply = UserListReply.newBuilder();

        for (UserResponseDto user : users) {
            reply.addUsers(toReply(user));
        }

        return reply.build();
    }

    private UserRole toProtoRole(Role role) {
        if (Objects.isNull(role)) {
            return UserRole.ROLE_UNSPECIFIED;
        }

        return switch (role) {
            case ROLE_ADMIN -> UserRole.ROLE_ADMIN;
            case ROLE_USER -> UserRole.ROLE_USER;
        };
    }

    private Role parseRole(UserRole role) {
        return switch (role) {
            case ROLE_ADMIN -> Role.ROLE_ADMIN;
            case ROLE_USER -> Role.ROLE_USER;
            default -> throw Status.INVALID_ARGUMENT
                    .withDescription(INVALID_USER_ROLE + role)
                    .asRuntimeException();
        };
    }

    private String nullToEmpty(String value) {
        return Objects.isNull(value) ? EMPTY_STRING : value;
    }
}