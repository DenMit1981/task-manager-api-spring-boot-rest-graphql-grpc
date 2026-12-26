package com.example.tasks.controller.grpc;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.exceptions.PasswordMismatchException;
import com.example.tasks.exceptions.UserIsPresentException;
import com.example.tasks.exceptions.UserNotFoundException;
import com.example.tasks.exceptions.WrongPasswordException;
import com.example.tasks.proto.*;
import com.example.tasks.service.UserService;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Grpc.USER_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Logs.SUCCESSFUL_REGISTRATION;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
class UserGrpcControllerTest {

    @Autowired
    private UserGrpcController userGrpcController;

    @MockitoBean
    private UserService userService;

    private UserRegisterResponseDto registerResponseDto;
    private UserLoginResponseDto loginResponseDto;
    private UserResponseDto userResponseDto;

    @BeforeEach
    void setUp() {
        registerResponseDto = new UserRegisterResponseDto(USER_ID, USER_NAME, USER_EMAIL,
                Role.ROLE_USER, String.format(SUCCESSFUL_REGISTRATION, USER_NAME));

        loginResponseDto = new UserLoginResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_USER, USER_TOKEN);

        userResponseDto = new UserResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_USER);
    }

    @Test
    void registerUser_shouldReturnReplyWhenRegistrationIsSuccessful() {
        when(userService.registration(any(UserRegisterRequestDto.class))).thenReturn(registerResponseDto);

        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        userGrpcController.registerUser(createRegisterRequest(), observer);

        ArgumentCaptor<UserRegisterReply> captor = ArgumentCaptor.forClass(UserRegisterReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getName()).isEqualTo(USER_NAME);
        assertThat(captor.getValue().getEmail()).isEqualTo(USER_EMAIL);
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.ROLE_USER);
        assertThat(captor.getValue().getMessage()).isEqualTo(String.format(SUCCESSFUL_REGISTRATION, USER_NAME));
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenRegistrationFails() {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenThrow(new RuntimeException(UNEXPECTED_ERROR));

        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        userGrpcController.registerUser(createRegisterRequest(), observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenEmailAlreadyExists() {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenThrow(new UserIsPresentException(String.format(USER_ALREADY_EXISTS, USER_EMAIL)));

        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        userGrpcController.registerUser(createRegisterRequest(), observer);

        verifyGrpcError(observer, Status.Code.ALREADY_EXISTS);
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenPasswordsDoNotMatch() {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenThrow(new PasswordMismatchException(PASSWORDS_DO_NOT_MATCH));

        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        UserRegisterRequest request = UserRegisterRequest.newBuilder()
                .setName(USER_NAME)
                .setPassword(USER_PASSWORD)
                .setConfirmPassword(ANOTHER_PASSWORD)
                .setEmail(USER_EMAIL)
                .build();

        userGrpcController.registerUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenNameIsBlank() {
        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        UserRegisterRequest request = UserRegisterRequest.newBuilder()
                .setName(EMPTY_STRING)
                .setPassword(USER_PASSWORD)
                .setConfirmPassword(USER_PASSWORD)
                .setEmail(USER_EMAIL)
                .build();

        userGrpcController.registerUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenPasswordIsBlank() {
        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        UserRegisterRequest request = UserRegisterRequest.newBuilder()
                .setName(USER_NAME)
                .setPassword(EMPTY_STRING)
                .setConfirmPassword(EMPTY_STRING)
                .setEmail(USER_EMAIL)
                .build();

        userGrpcController.registerUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldPropagateExceptionWhenPasswordIsTooShort() {
        StreamObserver<UserRegisterReply> observer = mock(StreamObserver.class);

        UserRegisterRequest request = UserRegisterRequest.newBuilder()
                .setName(USER_NAME)
                .setPassword(SHORT_PASSWORD)
                .setConfirmPassword(SHORT_PASSWORD)
                .setEmail(USER_EMAIL)
                .build();

        userGrpcController.registerUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnReplyWhenAuthenticationIsSuccessful() {
        when(userService.authentication(any(UserLoginRequestDto.class)))
                .thenReturn(loginResponseDto);

        StreamObserver<UserLoginReply> observer = mock(StreamObserver.class);

        userGrpcController.authenticateUser(createLoginRequest(), observer);

        ArgumentCaptor<UserLoginReply> captor = ArgumentCaptor.forClass(UserLoginReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getName()).isEqualTo(USER_NAME);
        assertThat(captor.getValue().getEmail()).isEqualTo(USER_EMAIL);
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.ROLE_USER);
        assertThat(captor.getValue().getToken()).isEqualTo(USER_TOKEN);
    }

    @Test
    void authenticateUser_shouldPropagateExceptionWhenAuthenticationFails() {
        when(userService.authentication(any(UserLoginRequestDto.class)))
                .thenThrow(new RuntimeException(UNEXPECTED_ERROR));

        StreamObserver<UserLoginReply> observer = mock(StreamObserver.class);

        userGrpcController.authenticateUser(createLoginRequest(), observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    @Test
    void authenticateUser_shouldPropagateExceptionWhenPasswordIsIncorrect() {
        when(userService.authentication(any(UserLoginRequestDto.class)))
                .thenThrow(new WrongPasswordException(String.format(USER_HAS_ANOTHER_PASSWORD, USER_EMAIL)));

        StreamObserver<UserLoginReply> observer = mock(StreamObserver.class);

        userGrpcController.authenticateUser(createLoginRequest(), observer);

        verifyGrpcError(observer, Status.Code.UNAUTHENTICATED);
    }

    @Test
    void authenticateUser_shouldPropagateExceptionWhenLoginIsBlank() {
        StreamObserver<UserLoginReply> observer = mock(StreamObserver.class);

        UserLoginRequest request = UserLoginRequest.newBuilder()
                .setLogin(EMPTY_STRING)
                .setPassword(USER_PASSWORD)
                .build();

        userGrpcController.authenticateUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldPropagateExceptionWhenPasswordIsBlank() {
        StreamObserver<UserLoginReply> observer = mock(StreamObserver.class);

        UserLoginRequest request = UserLoginRequest.newBuilder()
                .setLogin(USER_EMAIL)
                .setPassword(EMPTY_STRING)
                .build();

        userGrpcController.authenticateUser(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void getUserById_shouldReturnUserWhenUserExists() {
        when(userService.getById(USER_ID)).thenReturn(userResponseDto);

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        userGrpcController.getUserById(createUserIdRequest(), observer);

        ArgumentCaptor<UserReply> captor = ArgumentCaptor.forClass(UserReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getName()).isEqualTo(USER_NAME);
        assertThat(captor.getValue().getEmail()).isEqualTo(USER_EMAIL);
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.ROLE_USER);
    }

    @Test
    void getUserById_shouldPropagateExceptionWhenUserDoesNotExist() {
        when(userService.getById(USER_ID))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        userGrpcController.getUserById(createUserIdRequest(), observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void getUserById_shouldPropagateExceptionWhenServiceFails() {
        when(userService.getById(USER_ID)).thenThrow(new RuntimeException(UNEXPECTED_ERROR));

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        userGrpcController.getUserById(createUserIdRequest(), observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    @Test
    void changeUserRole_shouldReturnUserWhenRoleIsChanged() {
        UserResponseDto updatedUser = new UserResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_ADMIN);

        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenReturn(updatedUser);

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        ChangeUserRoleRequest request = ChangeUserRoleRequest.newBuilder()
                .setUserId(USER_ID)
                .setNewRole(UserRole.ROLE_ADMIN)
                .build();

        userGrpcController.changeUserRole(request, observer);

        ArgumentCaptor<UserReply> captor = ArgumentCaptor.forClass(UserReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getRole()).isEqualTo(UserRole.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldPropagateExceptionWhenUserDoesNotExist() {
        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        ChangeUserRoleRequest request = ChangeUserRoleRequest.newBuilder()
                .setUserId(USER_ID)
                .setNewRole(UserRole.ROLE_ADMIN)
                .build();

        userGrpcController.changeUserRole(request, observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void changeUserRole_shouldPropagateExceptionWhenServiceFails() {
        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenThrow(new RuntimeException(UNEXPECTED_ERROR));

        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        ChangeUserRoleRequest request = ChangeUserRoleRequest.newBuilder()
                .setUserId(USER_ID)
                .setNewRole(UserRole.ROLE_ADMIN)
                .build();

        userGrpcController.changeUserRole(request, observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    @Test
    void changeUserRole_shouldPropagateExceptionWhenRoleIsUnspecified() {
        StreamObserver<UserReply> observer = mock(StreamObserver.class);

        ChangeUserRoleRequest request = ChangeUserRoleRequest.newBuilder()
                .setUserId(USER_ID)
                .setNewRole(UserRole.ROLE_UNSPECIFIED)
                .build();

        userGrpcController.changeUserRole(request, observer);

        verifyGrpcError(observer, Status.Code.INVALID_ARGUMENT);
        verifyNoInteractions(userService);
    }

    @Test
    void deleteUser_shouldReturnSuccessWhenUserIsDeleted() {
        doNothing().when(userService).deleteById(USER_ID);

        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        userGrpcController.deleteUser(createUserIdRequest(), observer);

        ArgumentCaptor<OperationReply> captor = ArgumentCaptor.forClass(OperationReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getSuccess()).isTrue();
        assertThat(captor.getValue().getMessage()).isEqualTo(USER_DELETED_SUCCESSFULLY);
    }

    @Test
    void deleteUser_shouldPropagateExceptionWhenUserDoesNotExist() {
        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)))
                .when(userService).deleteById(USER_ID);

        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        userGrpcController.deleteUser(createUserIdRequest(), observer);

        verifyGrpcError(observer, Status.Code.NOT_FOUND);
    }

    @Test
    void deleteUser_shouldPropagateExceptionWhenServiceFails() {
        doThrow(new RuntimeException(UNEXPECTED_ERROR)).when(userService).deleteById(USER_ID);

        StreamObserver<OperationReply> observer = mock(StreamObserver.class);

        userGrpcController.deleteUser(createUserIdRequest(), observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    @Test
    void getAllExecutors_shouldReturnUsersWhenExecutorsExist() {
        UserResponseDto secondUser = new UserResponseDto(SECOND_USER_ID, SECOND_USER_NAME,
                SECOND_USER_EMAIL, Role.ROLE_USER);

        when(userService.getAllExecutors()).thenReturn(List.of(userResponseDto, secondUser));

        StreamObserver<UserListReply> observer = mock(StreamObserver.class);

        userGrpcController.getAllExecutors(EmptyRequest.getDefaultInstance(), observer);

        ArgumentCaptor<UserListReply> captor = ArgumentCaptor.forClass(UserListReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getUsersCount()).isEqualTo(2);
        assertThat(captor.getValue().getUsers(0).getId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getUsers(1).getId()).isEqualTo(SECOND_USER_ID);
    }

    @Test
    void getAllExecutors_shouldReturnEmptyListWhenNoExecutorsExist() {
        when(userService.getAllExecutors()).thenReturn(List.of());

        StreamObserver<UserListReply> observer = mock(StreamObserver.class);

        userGrpcController.getAllExecutors(EmptyRequest.getDefaultInstance(), observer);

        ArgumentCaptor<UserListReply> captor = ArgumentCaptor.forClass(UserListReply.class);

        verify(observer).onNext(captor.capture());
        verify(observer).onCompleted();

        assertThat(captor.getValue().getUsersCount()).isZero();
    }

    @Test
    void getAllExecutors_shouldPropagateExceptionWhenServiceFails() {
        when(userService.getAllExecutors()).thenThrow(new RuntimeException(UNEXPECTED_ERROR));

        StreamObserver<UserListReply> observer = mock(StreamObserver.class);

        userGrpcController.getAllExecutors(EmptyRequest.getDefaultInstance(), observer);

        verifyGrpcError(observer, Status.Code.INTERNAL);
    }

    private UserRegisterRequest createRegisterRequest() {
        return UserRegisterRequest.newBuilder()
                .setName(USER_NAME)
                .setPassword(USER_PASSWORD)
                .setConfirmPassword(USER_PASSWORD)
                .setEmail(USER_EMAIL)
                .build();
    }

    private UserLoginRequest createLoginRequest() {
        return UserLoginRequest.newBuilder()
                .setLogin(USER_EMAIL)
                .setPassword(USER_PASSWORD)
                .build();
    }

    private UserIdRequest createUserIdRequest() {
        return UserIdRequest.newBuilder()
                .setId(USER_ID)
                .build();
    }

    private void verifyGrpcError(StreamObserver<?> observer, Status.Code expectedCode) {
        ArgumentCaptor<Throwable> captor = ArgumentCaptor.forClass(Throwable.class);

        verify(observer).onError(captor.capture());
        verify(observer, never()).onCompleted();

        assertThat(captor.getValue()).isInstanceOf(StatusRuntimeException.class);

        StatusRuntimeException exception = (StatusRuntimeException) captor.getValue();

        assertThat(exception.getStatus().getCode()).isEqualTo(expectedCode);
    }
}