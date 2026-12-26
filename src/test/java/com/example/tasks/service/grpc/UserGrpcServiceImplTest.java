package com.example.tasks.service.grpc;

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
import com.example.tasks.service.ValidationService;
import com.example.tasks.service.grpc.impl.UserGrpcServiceImpl;
import io.grpc.StatusRuntimeException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Grpc.DEFAULT_USER_ID;
import static com.example.tasks.util.Constants.Grpc.USER_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Logs.SUCCESSFUL_REGISTRATION;
import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserGrpcServiceImplTest {

    @Mock
    private UserService userService;

    @Mock
    private ValidationService validationService;

    @InjectMocks
    private UserGrpcServiceImpl userGrpcService;

    @Test
    void registerUser_shouldValidateAndReturnUserRegisterReply() {
        UserRegisterRequestDto dto = createUserRegisterRequestDto();
        UserRegisterResponseDto user = createUserRegisterResponseDto();

        when(userService.registration(dto)).thenReturn(user);

        UserRegisterReply reply = registerUser(dto);

        assertUserRegisterReply(reply, user);
        verifyUserRegistration(dto);
    }

    @Test
    void registerUser_shouldThrowConstraintViolationExceptionWhenValidationFails() {
        UserRegisterRequestDto dto = createUserRegisterRequestDto();
        ConstraintViolationException exception = createValidationException();

        doThrow(exception).when(validationService).validate(dto);

        assertThrows(ConstraintViolationException.class, () -> registerUser(dto));

        verify(validationService).validate(dto);
        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldThrowUserIsPresentExceptionWhenEmailAlreadyExists() {
        UserRegisterRequestDto dto = createUserRegisterRequestDto();
        UserIsPresentException exception = createUserIsPresentException();

        when(userService.registration(dto)).thenThrow(exception);

        assertThrows(UserIsPresentException.class, () -> registerUser(dto));

        verifyUserRegistration(dto);
    }

    @Test
    void registerUser_shouldThrowPasswordMismatchExceptionWhenPasswordsDoNotMatch() {
        UserRegisterRequestDto dto = createUserRegisterRequestDtoWithDifferentPasswords();
        PasswordMismatchException exception = createPasswordMismatchException();

        when(userService.registration(dto)).thenThrow(exception);

        assertThrows(PasswordMismatchException.class, () -> registerUser(dto));

        verifyUserRegistration(dto);
    }

    @Test
    void authenticateUser_shouldValidateAndReturnUserLoginReply() {
        UserLoginRequestDto dto = createUserLoginRequestDto();
        UserLoginResponseDto user = createUserLoginResponseDto();

        when(userService.authentication(dto)).thenReturn(user);

        UserLoginReply reply = authenticateUser(dto);

        assertUserLoginReply(reply, user);
        verifyUserAuthentication(dto);
    }

    @Test
    void authenticateUser_shouldThrowConstraintViolationExceptionWhenValidationFails() {
        UserLoginRequestDto dto = createUserLoginRequestDto();
        ConstraintViolationException exception = createValidationException();

        doThrow(exception).when(validationService).validate(dto);

        assertThrows(ConstraintViolationException.class, () -> authenticateUser(dto));

        verify(validationService).validate(dto);
        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldThrowWrongPasswordExceptionWhenCredentialsAreInvalid() {
        UserLoginRequestDto dto = createUserLoginRequestDto();

        when(userService.authentication(dto)).thenThrow(createWrongPasswordException());

        assertThrows(WrongPasswordException.class, () -> authenticateUser(dto));

        verifyUserAuthentication(dto);
    }

    @Test
    void getUserById_shouldReturnUserReply() {
        UserResponseDto user = createUserResponseDto();

        when(userService.getById(USER_ID)).thenReturn(user);

        UserReply reply = userGrpcService.getUserById(USER_ID);

        assertUserReply(reply, user, UserRole.ROLE_USER);
        verify(userService).getById(USER_ID);
    }

    @Test
    void getUserById_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userService.getById(USER_ID)).thenThrow(createUserNotFoundException());

        assertThrows(UserNotFoundException.class, () -> userGrpcService.getUserById(USER_ID));

        verify(userService).getById(USER_ID);
    }

    @Test
    void changeUserRole_shouldReturnUserReplyWhenRoleIsAdmin() {
        UserResponseDto user = createUserResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_ADMIN);

        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenReturn(user);

        UserReply reply = userGrpcService.changeUserRole(USER_ID, UserRole.ROLE_ADMIN);

        assertUserReply(reply, user, UserRole.ROLE_ADMIN);
        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldThrowStatusRuntimeExceptionWhenRoleIsInvalid() {
        assertThrows(StatusRuntimeException.class,
                () -> userGrpcService.changeUserRole(USER_ID, UserRole.ROLE_UNSPECIFIED));

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldThrowAccessDeniedExceptionWhenUserHasNoAdminRole() {
        doThrow(createAccessDeniedException()).when(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);

        assertThrows(AccessDeniedException.class, () -> userGrpcService.changeUserRole(USER_ID, UserRole.ROLE_ADMIN));

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenThrow(createUserNotFoundException());

        assertThrows(UserNotFoundException.class, () -> userGrpcService.changeUserRole(USER_ID, UserRole.ROLE_ADMIN));

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void deleteUser_shouldReturnSuccessfulOperationReply() {
        OperationReply reply = userGrpcService.deleteUser(USER_ID);

        assertTrue(reply.getSuccess());
        assertEquals(USER_DELETED_SUCCESSFULLY, reply.getMessage());

        verify(userService).deleteById(USER_ID);
    }

    @Test
    void deleteUser_shouldThrowAccessDeniedExceptionWhenUserHasNoAdminRole() {
        doThrow(createAccessDeniedException()).when(userService).deleteById(USER_ID);

        assertThrows(AccessDeniedException.class, () -> userGrpcService.deleteUser(USER_ID));

        verify(userService).deleteById(USER_ID);
    }

    @Test
    void deleteUser_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        doThrow(createUserNotFoundException()).when(userService).deleteById(USER_ID);

        assertThrows(UserNotFoundException.class, () -> userGrpcService.deleteUser(USER_ID));

        verify(userService).deleteById(USER_ID);
    }


    @Test
    void getAllExecutors_shouldReturnUserListReply() {
        UserResponseDto firstUser = createUserResponseDto();
        UserResponseDto secondUser = createSecondUserResponseDto();

        when(userService.getAllExecutors()).thenReturn(List.of(firstUser, secondUser));

        UserListReply reply = userGrpcService.getAllExecutors();

        assertEquals(EXPECTED_EXECUTORS_COUNT, reply.getUsersCount());
        assertUserReply(reply.getUsers(0), firstUser, UserRole.ROLE_USER);
        assertUserReply(reply.getUsers(1), secondUser, UserRole.ROLE_ADMIN);

        verify(userService).getAllExecutors();
    }

    @Test
    void getAllExecutors_shouldReturnEmptyListWhenNoExecutorsExist() {
        when(userService.getAllExecutors()).thenReturn(List.of());

        UserListReply reply = userGrpcService.getAllExecutors();

        assertTrue(reply.getUsersList().isEmpty());
        verify(userService).getAllExecutors();
    }

    @Test
    void getAllExecutors_shouldThrowRuntimeExceptionWhenUserServiceFails() {
        when(userService.getAllExecutors()).thenThrow(createRuntimeException());

        assertThrows(IllegalStateException.class, () -> userGrpcService.getAllExecutors());

        verify(userService).getAllExecutors();
    }

    private UserRegisterRequestDto createUserRegisterRequestDto() {
        return new UserRegisterRequestDto(USER_NAME, USER_PASSWORD, USER_PASSWORD, USER_EMAIL);
    }

    private UserRegisterRequestDto createUserRegisterRequestDtoWithDifferentPasswords() {
        return new UserRegisterRequestDto(USER_NAME, USER_PASSWORD, ANOTHER_PASSWORD, USER_EMAIL);
    }

    private UserLoginRequestDto createUserLoginRequestDto() {
        return new UserLoginRequestDto(USER_EMAIL, USER_PASSWORD);
    }

    private UserRegisterResponseDto createUserRegisterResponseDto() {
        return new UserRegisterResponseDto(
                USER_ID,
                USER_NAME,
                USER_EMAIL,
                Role.ROLE_USER,
                String.format(SUCCESSFUL_REGISTRATION, USER_NAME)
        );
    }

    private UserLoginResponseDto createUserLoginResponseDto() {
        return new UserLoginResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_ADMIN, USER_TOKEN);
    }

    private UserResponseDto createUserResponseDto() {
        return createUserResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_USER);
    }

    private UserResponseDto createUserResponseDto(Long id, String name, String email, Role role) {
        return new UserResponseDto(id, name, email, role);
    }

    private UserResponseDto createSecondUserResponseDto() {
        return createUserResponseDto(SECOND_USER_ID, SECOND_USER_NAME, SECOND_USER_EMAIL, Role.ROLE_ADMIN);
    }

    private ConstraintViolationException createValidationException() {
        return new ConstraintViolationException(Set.of());
    }

    private UserIsPresentException createUserIsPresentException() {
        return new UserIsPresentException(String.format(USER_ALREADY_EXISTS, USER_EMAIL));
    }

    private PasswordMismatchException createPasswordMismatchException() {
        return new PasswordMismatchException(PASSWORDS_DO_NOT_MATCH);
    }

    private WrongPasswordException createWrongPasswordException() {
        return new WrongPasswordException(String.format(USER_HAS_ANOTHER_PASSWORD, USER_EMAIL));
    }

    private UserNotFoundException createUserNotFoundException() {
        return new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID));
    }

    private AccessDeniedException createAccessDeniedException() {
        return new AccessDeniedException(ACCESS_DENIED_FOR_EXECUTOR);
    }

    private IllegalStateException createRuntimeException() {
        return new IllegalStateException();
    }

    private UserRegisterReply registerUser(UserRegisterRequestDto dto) {
        return userGrpcService.registerUser(dto.name(), dto.password(), dto.confirmPassword(), dto.email());
    }

    private UserLoginReply authenticateUser(UserLoginRequestDto dto) {
        return userGrpcService.authenticateUser(dto.login(), dto.password());
    }

    private void verifyUserRegistration(UserRegisterRequestDto dto) {
        verify(validationService).validate(dto);
        verify(userService).registration(dto);
    }

    private void verifyUserAuthentication(UserLoginRequestDto dto) {
        verify(validationService).validate(dto);
        verify(userService).authentication(dto);
    }

    private void assertUserRegisterReply(UserRegisterReply actual, UserRegisterResponseDto expected) {
        assertEquals(
                Objects.isNull(expected.id()) ? DEFAULT_USER_ID : expected.id(),
                actual.getId()
        );
        assertEquals(
                Objects.isNull(expected.name()) ? EMPTY_STRING : expected.name(),
                actual.getName()
        );
        assertEquals(
                Objects.isNull(expected.email()) ? EMPTY_STRING : expected.email(),
                actual.getEmail()
        );
        assertEquals(UserRole.ROLE_USER, actual.getRole());
        assertEquals(
                Objects.isNull(expected.message()) ? EMPTY_STRING : expected.message(),
                actual.getMessage()
        );
    }

    private void assertUserLoginReply(UserLoginReply actual, UserLoginResponseDto expected) {
        assertEquals(
                Objects.isNull(expected.id()) ? DEFAULT_USER_ID : expected.id(),
                actual.getId()
        );
        assertEquals(
                Objects.isNull(expected.name()) ? EMPTY_STRING : expected.name(),
                actual.getName()
        );
        assertEquals(
                Objects.isNull(expected.email()) ? EMPTY_STRING : expected.email(),
                actual.getEmail()
        );
        assertEquals(UserRole.ROLE_ADMIN, actual.getRole());
        assertEquals(
                Objects.isNull(expected.token()) ? EMPTY_STRING : expected.token(),
                actual.getToken()
        );
    }

    private void assertUserReply(UserReply actual, UserResponseDto expected, UserRole expectedRole) {
        assertEquals(
                Objects.isNull(expected.id()) ? DEFAULT_USER_ID : expected.id(),
                actual.getId()
        );
        assertEquals(
                Objects.isNull(expected.name()) ? EMPTY_STRING : expected.name(),
                actual.getName()
        );
        assertEquals(
                Objects.isNull(expected.email()) ? EMPTY_STRING : expected.email(),
                actual.getEmail()
        );
        assertEquals(expectedRole, actual.getRole());
    }
}
