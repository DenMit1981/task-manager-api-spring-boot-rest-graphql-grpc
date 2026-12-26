package com.example.tasks.controller.rest;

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
import com.example.tasks.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Logs.SUCCESSFUL_REGISTRATION;
import static com.example.tasks.util.Constants.Rest.*;
import static com.example.tasks.util.Constants.Task.ID_FIELD;
import static com.example.tasks.util.Constants.Test.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = GRPC_SERVER_RANDOM_PORT)
@AutoConfigureMockMvc(addFilters = false)
class UserRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    private UserRegisterResponseDto registerResponse;
    private UserLoginResponseDto loginResponse;
    private UserResponseDto userResponse;

    @BeforeEach
    void setUp() {
        registerResponse = new UserRegisterResponseDto(USER_ID, USER_NAME, TEST_EMAIL, Role.ROLE_USER,
                String.format(SUCCESSFUL_REGISTRATION, USER_NAME));

        loginResponse = new UserLoginResponseDto(USER_ID, USER_NAME, TEST_EMAIL, Role.ROLE_USER, USER_TOKEN);

        userResponse = createUserResponse(Role.ROLE_USER);
    }

    @Test
    void registerUser_shouldReturnCreatedWhenRegistrationIsSuccessful() throws Exception {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenReturn(registerResponse);

        mockMvc.perform(post(API_USERS + USER_REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(createRegisterRequest(USER_NAME, USER_PASSWORD, CONFIRM_PASSWORD, TEST_EMAIL))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath(JSON_ID).value(USER_ID))
                .andExpect(jsonPath(JSON_NAME).value(USER_NAME))
                .andExpect(jsonPath(JSON_EMAIL).value(TEST_EMAIL))
                .andExpect(jsonPath(JSON_ROLE).value(USER_ROLE_USER))
                .andExpect(jsonPath(JSON_MESSAGE).value(String.format(SUCCESSFUL_REGISTRATION, USER_NAME)));

        verify(userService).registration(any(UserRegisterRequestDto.class));
    }

    @Test
    void registerUser_shouldReturnConflictWhenEmailAlreadyExists() throws Exception {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenThrow(new UserIsPresentException(String.format(USER_ALREADY_EXISTS, TEST_EMAIL)));

        mockMvc.perform(post(API_USERS + USER_REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(createValidRegisterRequest())))
                .andExpect(status().isConflict());

        verify(userService).registration(any(UserRegisterRequestDto.class));
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenPasswordsDoNotMatch() throws Exception {
        when(userService.registration(any(UserRegisterRequestDto.class)))
                .thenThrow(new PasswordMismatchException(PASSWORDS_DO_NOT_MATCH));

        mockMvc.perform(post(API_USERS + USER_REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(createRegisterRequest(USER_NAME, USER_PASSWORD, ANOTHER_PASSWORD, TEST_EMAIL))))
                .andExpect(status().isBadRequest());

        verify(userService).registration(any(UserRegisterRequestDto.class));
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenNameIsBlank() throws Exception {
        performInvalidRegistration(createRegisterRequest(EMPTY_STRING, USER_PASSWORD, CONFIRM_PASSWORD, TEST_EMAIL));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenPasswordIsBlank() throws Exception {
        performInvalidRegistration(createRegisterRequest(USER_NAME, EMPTY_STRING, CONFIRM_PASSWORD, TEST_EMAIL));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenPasswordIsTooShort() throws Exception {
        performInvalidRegistration(createRegisterRequest(USER_NAME, SHORT_PASSWORD, SHORT_PASSWORD, TEST_EMAIL));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenConfirmPasswordIsBlank() throws Exception {
        performInvalidRegistration(createRegisterRequest(USER_NAME, USER_PASSWORD, EMPTY_STRING, TEST_EMAIL));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenEmailIsBlank() throws Exception {
        performInvalidRegistration(createRegisterRequest(USER_NAME, USER_PASSWORD, CONFIRM_PASSWORD, EMPTY_STRING));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
        performInvalidRegistration(createRegisterRequest(USER_NAME, USER_PASSWORD, CONFIRM_PASSWORD, INVALID_EMAIL));

        verifyNoInteractions(userService);
    }

    @Test
    void registerUser_shouldReturnInternalServerErrorWhenRequestBodyIsMissing() throws Exception {
        mockMvc.perform(post(API_USERS + USER_REGISTER)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath(JSON_STATUS).value(500))
                .andExpect(jsonPath(JSON_ERROR).value(INTERNAL_SERVER_ERROR_NAME))
                .andExpect(jsonPath(JSON_MESSAGE).value(UNEXPECTED_ERROR));

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnOkWhenAuthenticationIsSuccessful() throws Exception {
        when(userService.authentication(any(UserLoginRequestDto.class))).thenReturn(loginResponse);

        mockMvc.perform(post(API_USERS + USER_LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(createLoginRequest(TEST_EMAIL, USER_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(USER_ID))
                .andExpect(jsonPath(JSON_NAME).value(USER_NAME))
                .andExpect(jsonPath(JSON_EMAIL).value(TEST_EMAIL))
                .andExpect(jsonPath(JSON_ROLE).value(USER_ROLE_USER))
                .andExpect(jsonPath(JSON_TOKEN).value(USER_TOKEN));

        verify(userService).authentication(any(UserLoginRequestDto.class));
    }

    @Test
    void authenticateUser_shouldReturnUnauthorizedWhenPasswordIsWrong() throws Exception {
        when(userService.authentication(any(UserLoginRequestDto.class)))
                .thenThrow(new WrongPasswordException(String.format(USER_HAS_ANOTHER_PASSWORD, TEST_EMAIL)));

        mockMvc.perform(post(API_USERS + USER_LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(createLoginRequest(TEST_EMAIL, USER_PASSWORD))))
                .andExpect(status().isUnauthorized());

        verify(userService).authentication(any(UserLoginRequestDto.class));
    }

    @Test
    void authenticateUser_shouldReturnBadRequestWhenLoginIsBlank() throws Exception {
        performInvalidAuthentication(createLoginRequest(EMPTY_STRING, USER_PASSWORD));

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnBadRequestWhenLoginIsInvalid() throws Exception {
        performInvalidAuthentication(createLoginRequest(INVALID_EMAIL, USER_PASSWORD));

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnBadRequestWhenPasswordIsBlank() throws Exception {
        performInvalidAuthentication(createLoginRequest(TEST_EMAIL, EMPTY_STRING));

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnBadRequestWhenPasswordIsTooShort() throws Exception {
        performInvalidAuthentication(createLoginRequest(TEST_EMAIL, SHORT_PASSWORD));

        verifyNoInteractions(userService);
    }

    @Test
    void authenticateUser_shouldReturnInternalServerErrorWhenRequestBodyIsMissing() throws Exception {
        mockMvc.perform(post(API_USERS + USER_LOGIN)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath(JSON_STATUS).value(500))
                .andExpect(jsonPath(JSON_ERROR).value(INTERNAL_SERVER_ERROR_NAME))
                .andExpect(jsonPath(JSON_MESSAGE).value(UNEXPECTED_ERROR));

        verifyNoInteractions(userService);
    }

    @Test
    void getUserById_shouldReturnOkWhenUserExists() throws Exception {
        when(userService.getById(USER_ID)).thenReturn(userResponse);

        mockMvc.perform(get(API_USERS + USER_BY_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(USER_ID))
                .andExpect(jsonPath(JSON_NAME).value(USER_NAME))
                .andExpect(jsonPath(JSON_EMAIL).value(TEST_EMAIL))
                .andExpect(jsonPath(JSON_ROLE).value(USER_ROLE_USER));

        verify(userService).getById(USER_ID);
    }

    @Test
    void getUserById_shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        when(userService.getById(USER_ID))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        mockMvc.perform(get(API_USERS + USER_BY_ID, USER_ID))
                .andExpect(status().isNotFound());

        verify(userService).getById(USER_ID);
    }

    @Test
    void getUserById_shouldReturnBadRequestWhenIdIsInvalid() throws Exception {
        mockMvc.perform(get(API_USERS + USER_BY_ID, INVALID_PAGE_VALUE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void getAllExecutors_shouldReturnUsersWhenExecutorsExist() throws Exception {
        when(userService.getAllExecutors()).thenReturn(List.of(userResponse));

        mockMvc.perform(get(API_USERS + USER_EXECUTORS))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_LENGTH).value(1))
                .andExpect(jsonPath(JSON_FIRST_ID).value(USER_ID))
                .andExpect(jsonPath(JSON_FIRST_NAME).value(USER_NAME))
                .andExpect(jsonPath(JSON_FIRST_EMAIL).value(TEST_EMAIL))
                .andExpect(jsonPath(JSON_FIRST_ROLE).value(USER_ROLE_USER));

        verify(userService).getAllExecutors();
    }

    @Test
    void getAllExecutors_shouldReturnEmptyListWhenNoExecutorsExist() throws Exception {
        when(userService.getAllExecutors()).thenReturn(List.of());

        mockMvc.perform(get(API_USERS + USER_EXECUTORS))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_LENGTH).value(0));

        verify(userService).getAllExecutors();
    }

    @Test
    void changeUserRole_shouldReturnOkWhenRoleIsChanged() throws Exception {
        UserResponseDto updatedUser = createUserResponse(Role.ROLE_ADMIN);

        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN)).thenReturn(updatedUser);

        mockMvc.perform(patch(API_USERS + USER_ROLE, USER_ID)
                        .param(NEW_ROLE_PARAMETER, USER_ROLE_ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath(JSON_ID).value(USER_ID))
                .andExpect(jsonPath(JSON_NAME).value(USER_NAME))
                .andExpect(jsonPath(JSON_EMAIL).value(TEST_EMAIL))
                .andExpect(jsonPath(JSON_ROLE).value(USER_ROLE_ADMIN));

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        when(userService.changeUserRole(USER_ID, Role.ROLE_ADMIN))
                .thenThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)));

        mockMvc.perform(patch(API_USERS + USER_ROLE, USER_ID)
                        .param(NEW_ROLE_PARAMETER, USER_ROLE_ADMIN))
                .andExpect(status().isNotFound());

        verify(userService).changeUserRole(USER_ID, Role.ROLE_ADMIN);
    }

    @Test
    void changeUserRole_shouldReturnInternalServerErrorWhenNewRoleIsMissing() throws Exception {
        mockMvc.perform(patch(API_USERS + USER_ROLE, USER_ID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath(JSON_STATUS).value(500))
                .andExpect(jsonPath(JSON_ERROR).value(INTERNAL_SERVER_ERROR_NAME))
                .andExpect(jsonPath(JSON_MESSAGE).value(UNEXPECTED_ERROR));

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldReturnBadRequestWhenNewRoleIsInvalid() throws Exception {
        mockMvc.perform(patch(API_USERS + USER_ROLE, USER_ID)
                        .param(NEW_ROLE_PARAMETER, INVALID_ROLE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void changeUserRole_shouldReturnBadRequestWhenUserIdIsInvalid() throws Exception {
        mockMvc.perform(patch(API_USERS + USER_ROLE, INVALID_PAGE_VALUE)
                        .param(NEW_ROLE_PARAMETER, USER_ROLE_ADMIN))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void deleteUser_shouldReturnNoContentWhenUserIsDeleted() throws Exception {
        mockMvc.perform(delete(API_USERS + USER_BY_ID, USER_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(EMPTY_STRING));

        verify(userService).deleteById(USER_ID);
    }

    @Test
    void deleteUser_shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        doThrow(new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, USER_ID)))
                .when(userService).deleteById(USER_ID);

        mockMvc.perform(delete(API_USERS + USER_BY_ID, USER_ID))
                .andExpect(status().isNotFound());

        verify(userService).deleteById(USER_ID);
    }

    @Test
    void deleteUser_shouldReturnBadRequestWhenIdIsInvalid() throws Exception {
        mockMvc.perform(delete(API_USERS + USER_BY_ID, INVALID_PAGE_VALUE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    private UserRegisterRequestDto createValidRegisterRequest() {
        return createRegisterRequest(USER_NAME, USER_PASSWORD, CONFIRM_PASSWORD, TEST_EMAIL);
    }

    private UserRegisterRequestDto createRegisterRequest(String name, String password, String confirmPassword,
                                                         String email) {
        return new UserRegisterRequestDto(name, password, confirmPassword, email);
    }

    private UserLoginRequestDto createLoginRequest(String login, String password) {
        return new UserLoginRequestDto(login, password);
    }

    private UserResponseDto createUserResponse(Role role) {
        return new UserResponseDto(USER_ID, USER_NAME, TEST_EMAIL, role);
    }

    private String toJson(Object request) throws Exception {
        return objectMapper.writeValueAsString(request);
    }

    private void performInvalidRegistration(UserRegisterRequestDto request) throws Exception {
        mockMvc.perform(post(API_USERS + USER_REGISTER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(request)))
                .andExpect(status().isBadRequest());
    }

    private void performInvalidAuthentication(UserLoginRequestDto request) throws Exception {
        mockMvc.perform(post(API_USERS + USER_LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(request)))
                .andExpect(status().isBadRequest());
    }
}

