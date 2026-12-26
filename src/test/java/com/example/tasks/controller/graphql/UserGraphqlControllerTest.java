package com.example.tasks.controller.graphql;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.exceptions.PasswordMismatchException;
import com.example.tasks.exceptions.UserIsPresentException;
import com.example.tasks.exceptions.UserNotFoundException;
import com.example.tasks.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.GraphQL.*;
import static com.example.tasks.util.Constants.Logs.SUCCESSFUL_REGISTRATION;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureHttpGraphQlTester
class UserGraphqlControllerTest {

    @Autowired
    private HttpGraphQlTester graphQlTester;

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
    void registerUser_shouldReturnRegisteredUser() {
        UserRegisterRequestDto input = createUserRegisterRequestDto();

        when(userService.registration(input)).thenReturn(registerResponseDto);

        graphQlTester.document(REGISTER_USER_MUTATION)
                .variable(GRAPHQL_INPUT, createValidRegistrationInput())
                .execute()
                .path(REGISTER_USER_ID).entity(String.class).isEqualTo(USER_ID_VALUE)
                .path(REGISTER_USER_NAME).entity(String.class).isEqualTo(USER_NAME)
                .path(REGISTER_USER_EMAIL).entity(String.class).isEqualTo(USER_EMAIL)
                .path(REGISTER_USER_ROLE).entity(String.class).isEqualTo(USER_ROLE_USER)
                .path(REGISTER_USER_MESSAGE).entity(String.class).isEqualTo(String.format(SUCCESSFUL_REGISTRATION, USER_NAME));

        verify(userService).registration(input);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenNameIsEmpty() {
        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createRegistrationInput(EMPTY_STRING, USER_PASSWORD, USER_PASSWORD, USER_EMAIL))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenPasswordIsEmpty() {
        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createRegistrationInput(USER_NAME, EMPTY_STRING, USER_PASSWORD, USER_EMAIL))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenPasswordIsTooShort() {
        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createRegistrationInput(USER_NAME, SHORT_PASSWORD, SHORT_PASSWORD, USER_EMAIL))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenConfirmPasswordIsMissing() {
        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, Map.of(
                        GRAPHQL_NAME, USER_NAME,
                        GRAPHQL_PASSWORD, USER_PASSWORD,
                        GRAPHQL_EMAIL, USER_EMAIL
                ))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenEmailIsInvalid() {
        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createRegistrationInput(USER_NAME, USER_PASSWORD, USER_PASSWORD, INVALID_EMAIL))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenInputIsMissing() {
        graphQlTester.document(REGISTER_USER_WITHOUT_INPUT_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenEmailAlreadyExists() {
        UserRegisterRequestDto input = createUserRegisterRequestDto();

        when(userService.registration(input))
                .thenThrow(new UserIsPresentException(String.format(USER_ALREADY_EXISTS, USER_EMAIL)));

        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createValidRegistrationInput())
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(userService).registration(input);
    }

    @Test
    void registerUser_shouldReturnGraphQlErrorWhenPasswordsDoNotMatch() {
        UserRegisterRequestDto input = new UserRegisterRequestDto(USER_NAME, USER_PASSWORD, ANOTHER_PASSWORD, USER_EMAIL);

        when(userService.registration(input)).thenThrow(new PasswordMismatchException(PASSWORDS_DO_NOT_MATCH));

        graphQlTester.document(REGISTER_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createRegistrationInput(USER_NAME, USER_PASSWORD, ANOTHER_PASSWORD, USER_EMAIL))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(userService).registration(input);
    }

    @Test
    void authenticateUser_shouldReturnAuthenticatedUser() {
        UserLoginRequestDto input = createUserLoginRequestDto();

        when(userService.authentication(input)).thenReturn(loginResponseDto);

        graphQlTester.document(AUTHENTICATE_USER_MUTATION)
                .variable(GRAPHQL_INPUT, createLoginInput())
                .execute()
                .path(AUTHENTICATE_USER_ID).entity(String.class).isEqualTo(USER_ID_VALUE)
                .path(AUTHENTICATE_USER_NAME).entity(String.class).isEqualTo(USER_NAME)
                .path(AUTHENTICATE_USER_EMAIL).entity(String.class).isEqualTo(USER_EMAIL)
                .path(AUTHENTICATE_USER_ROLE).entity(String.class).isEqualTo(USER_ROLE_USER)
                .path(AUTHENTICATE_USER_TOKEN).entity(String.class).isEqualTo(USER_TOKEN);

        verify(userService).authentication(input);
    }

    @Test
    void authenticateUser_shouldReturnGraphQlErrorWhenLoginIsEmpty() {
        graphQlTester.document(AUTHENTICATE_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createLoginInput(EMPTY_STRING, USER_PASSWORD))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnGraphQlErrorWhenPasswordIsEmpty() {
        graphQlTester.document(AUTHENTICATE_USER_ID_MUTATION)
                .variable(GRAPHQL_INPUT, createLoginInput(USER_EMAIL, EMPTY_STRING))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnGraphQlErrorWhenInputIsMissing() {
        graphQlTester.document(AUTHENTICATE_USER_WITHOUT_INPUT_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void userById_shouldReturnUser() {
        when(userService.getById(USER_ID)).thenReturn(userResponseDto);

        graphQlTester.document(USER_BY_ID_QUERY)
                .variable(GRAPHQL_ID, USER_ID_VALUE)
                .execute()
                .path(USER_BY_ID_ID).entity(String.class).isEqualTo(USER_ID_VALUE)
                .path(USER_BY_ID_NAME).entity(String.class).isEqualTo(USER_NAME)
                .path(USER_BY_ID_EMAIL).entity(String.class).isEqualTo(USER_EMAIL)
                .path(USER_BY_ID_ROLE).entity(String.class).isEqualTo(USER_ROLE_USER);

        verify(userService).getById(USER_ID);
    }

    @Test
    void userById_shouldReturnGraphQlErrorWhenIdIsMissing() {
        graphQlTester.document(USER_BY_ID_WITHOUT_ARGUMENT_QUERY)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void userById_shouldReturnGraphQlErrorWhenIdHasInvalidType() {
        graphQlTester.document(USER_BY_ID_QUERY)
                .variable(GRAPHQL_ID, Map.of(GRAPHQL_INVALID_ID_FIELD, GRAPHQL_INVALID_ID_VALUE))
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void userById_shouldReturnGraphQlErrorWhenUserDoesNotExist() {
        when(userService.getById(USER_ID))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        graphQlTester.document(USER_BY_ID_ID_QUERY)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(userService).getById(USER_ID);
    }

    @Test
    void executors_shouldReturnExecutors() {
        UserResponseDto secondUserResponseDto = createSecondUserResponseDto();

        when(userService.getAllExecutors()).thenReturn(List.of(userResponseDto, secondUserResponseDto));

        graphQlTester.document(EXECUTORS_QUERY)
                .execute()
                .path(EXECUTORS_FIRST_ID).entity(String.class).isEqualTo(USER_ID_VALUE)
                .path(EXECUTORS_FIRST_NAME).entity(String.class).isEqualTo(USER_NAME)
                .path(EXECUTORS_FIRST_EMAIL).entity(String.class).isEqualTo(USER_EMAIL)
                .path(EXECUTORS_FIRST_ROLE).entity(String.class).isEqualTo(USER_ROLE_USER)
                .path(EXECUTORS_SECOND_ID).entity(String.class).isEqualTo(SECOND_USER_ID_VALUE)
                .path(EXECUTORS_SECOND_NAME).entity(String.class).isEqualTo(SECOND_USER_NAME);

        verify(userService).getAllExecutors();
    }

    @Test
    void executors_shouldReturnEmptyListWhenNoExecutorsExist() {
        when(userService.getAllExecutors()).thenReturn(List.of());

        graphQlTester.document(EXECUTORS_ID_QUERY)
                .execute()
                .path(EXECUTORS)
                .entityList(Object.class)
                .hasSize(0);

        verify(userService).getAllExecutors();
    }

    @Test
    void changeUserRole_shouldReturnUserWithUpdatedRole() {
        UserResponseDto updatedUserResponseDto = createAdminUserResponseDto();

        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenReturn(updatedUserResponseDto);

        graphQlTester.document(CHANGE_USER_ROLE_MUTATION)
                .variable(GRAPHQL_USER_ID, USER_ID_VALUE)
                .variable(GRAPHQL_NEW_ROLE, USER_ROLE_ADMIN)
                .execute()
                .path(CHANGE_USER_ROLE_ID).entity(String.class).isEqualTo(USER_ID_VALUE)
                .path(CHANGE_USER_ROLE_NAME).entity(String.class).isEqualTo(USER_NAME)
                .path(CHANGE_USER_ROLE_EMAIL).entity(String.class).isEqualTo(USER_EMAIL)
                .path(CHANGE_USER_ROLE_ROLE).entity(String.class).isEqualTo(USER_ROLE_ADMIN);

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldReturnGraphQlErrorWhenUserIdIsMissing() {
        graphQlTester.document(CHANGE_USER_ROLE_WITHOUT_USER_ID_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldReturnGraphQlErrorWhenRoleIsMissing() {
        graphQlTester.document(CHANGE_USER_ROLE_WITHOUT_ROLE_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldReturnGraphQlErrorWhenRoleIsInvalid() {
        graphQlTester.document(CHANGE_USER_ROLE_WITH_INVALID_ROLE_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldReturnGraphQlErrorWhenUserDoesNotExist() {
        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        graphQlTester.document(CHANGE_USER_ROLE_ID_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void deleteUser_shouldReturnTrueWhenUserIsDeleted() {
        graphQlTester.document(DELETE_USER_MUTATION)
                .execute()
                .path(DELETE_USER)
                .entity(Boolean.class)
                .isEqualTo(true);

        verify(userService).deleteById(USER_ID);
    }

    @Test
    void deleteUser_shouldReturnGraphQlErrorWhenUserIdIsMissing() {
        graphQlTester.document(DELETE_USER_WITHOUT_ID_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verifyNoInteractions(userService);
    }

    @Test
    void deleteUser_shouldReturnGraphQlErrorWhenUserDoesNotExist() {
        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)))
                .when(userService).deleteById(USER_ID);

        graphQlTester.document(DELETE_USER_MUTATION)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());

        verify(userService).deleteById(USER_ID);
    }

    private UserRegisterRequestDto createUserRegisterRequestDto() {
        return new UserRegisterRequestDto(USER_NAME, USER_PASSWORD, USER_PASSWORD, USER_EMAIL);
    }

    private UserLoginRequestDto createUserLoginRequestDto() {
        return new UserLoginRequestDto(USER_EMAIL, USER_PASSWORD);
    }

    private UserResponseDto createSecondUserResponseDto() {
        return new UserResponseDto(SECOND_USER_ID, SECOND_USER_NAME, SECOND_USER_EMAIL, Role.ROLE_USER);
    }

    private UserResponseDto createAdminUserResponseDto() {
        return new UserResponseDto(USER_ID, USER_NAME, USER_EMAIL, Role.ROLE_ADMIN);
    }

    private Map<String, String> createValidRegistrationInput() {
        return createRegistrationInput(USER_NAME, USER_PASSWORD, USER_PASSWORD, USER_EMAIL);
    }

    private Map<String, String> createRegistrationInput(String name, String password,
                                                        String confirmPassword, String email) {
        return Map.of(
                GRAPHQL_NAME, name,
                GRAPHQL_PASSWORD, password,
                GRAPHQL_CONFIRM_PASSWORD, confirmPassword,
                GRAPHQL_EMAIL, email
        );
    }

    private Map<String, String> createLoginInput() {
        return createLoginInput(USER_EMAIL, USER_PASSWORD);
    }

    private Map<String, String> createLoginInput(String login, String password) {
        return Map.of(
                GRAPHQL_LOGIN, login,
                GRAPHQL_PASSWORD, password
        );
    }
}
