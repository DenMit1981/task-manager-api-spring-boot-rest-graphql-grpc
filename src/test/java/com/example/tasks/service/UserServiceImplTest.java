package com.example.tasks.service;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.entity.User;
import com.example.tasks.enums.Role;
import com.example.tasks.exceptions.UserNotFoundException;
import com.example.tasks.exceptions.WrongPasswordException;
import com.example.tasks.mapper.UserMapper;
import com.example.tasks.repository.UserRepository;
import com.example.tasks.service.impl.UserServiceImpl;
import com.example.tasks.service.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static com.example.tasks.util.Constants.Errors.USER_HAS_ANOTHER_PASSWORD;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ValidationService validationService;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserResponseDto userResponseDto;
    private UserRegisterResponseDto registerResponseDto;
    private UserLoginResponseDto loginResponseDto;

    @BeforeEach
    void setUp() {
        user = mock(User.class);
        userResponseDto = mock(UserResponseDto.class);
        registerResponseDto = mock(UserRegisterResponseDto.class);
        loginResponseDto = mock(UserLoginResponseDto.class);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registration_shouldRegisterUserWhenEmailDoesNotExist() {
        UserRegisterRequestDto request = mock(UserRegisterRequestDto.class);

        when(request.email()).thenReturn(USER_EMAIL);
        when(request.password()).thenReturn(USER_PASSWORD);
        when(passwordEncoder.encode(USER_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(userMapper.toUser(request, ENCODED_PASSWORD, Role.ROLE_USER)).thenReturn(user);
        when(userMapper.toUserRegisterResponseDto(eq(user), anyString())).thenReturn(registerResponseDto);

        UserRegisterResponseDto result = userService.registration(request);

        assertSame(registerResponseDto, result);

        verify(userRepository).existsByEmail(USER_EMAIL);
        verify(validationService).validateUserRegistration(request, false);
        verify(passwordEncoder).encode(USER_PASSWORD);
        verify(userMapper).toUser(request, ENCODED_PASSWORD, Role.ROLE_USER);
        verify(userRepository).save(user);
        verify(userMapper).toUserRegisterResponseDto(eq(user), anyString());
    }

    @Test
    void registration_shouldThrowExceptionWhenEmailAlreadyExists() {
        UserRegisterRequestDto request = mock(UserRegisterRequestDto.class);

        when(request.email()).thenReturn(USER_EMAIL);
        when(userRepository.existsByEmail(USER_EMAIL)).thenReturn(true);

        doThrow(new RuntimeException()).when(validationService).validateUserRegistration(request, true);

        assertThrows(RuntimeException.class, () -> userService.registration(request));

        verify(userRepository).existsByEmail(USER_EMAIL);
        verify(validationService).validateUserRegistration(request, true);
        verifyNoInteractions(passwordEncoder, userMapper);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registration_shouldThrowExceptionWhenValidationFails() {
        UserRegisterRequestDto request = mock(UserRegisterRequestDto.class);

        when(request.email()).thenReturn(USER_EMAIL);

        doThrow(new RuntimeException()).when(validationService).validateUserRegistration(request, false);

        assertThrows(RuntimeException.class, () -> userService.registration(request));

        verify(userRepository).existsByEmail(USER_EMAIL);
        verify(validationService).validateUserRegistration(request, false);
        verifyNoInteractions(passwordEncoder, userMapper);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void authentication_shouldAuthenticateUserWhenCredentialsAreValid() {
        UserLoginRequestDto request = mock(UserLoginRequestDto.class);

        when(request.login()).thenReturn(USER_EMAIL);
        when(request.password()).thenReturn(USER_PASSWORD);
        when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn(USER_TOKEN);
        when(userMapper.toUserLoginResponseDto(user, USER_TOKEN)).thenReturn(loginResponseDto);

        UserLoginResponseDto result = userService.authentication(request);

        assertSame(loginResponseDto, result);

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userRepository).findByEmail(USER_EMAIL);
        verify(jwtService).generateToken(user);
        verify(userMapper).toUserLoginResponseDto(user, USER_TOKEN);
    }

    @Test
    void authentication_shouldThrowWrongPasswordExceptionWhenCredentialsAreInvalid() {
        UserLoginRequestDto request = mock(UserLoginRequestDto.class);

        when(request.login()).thenReturn(USER_EMAIL);
        when(request.password()).thenReturn(ANOTHER_PASSWORD);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException(ANOTHER_PASSWORD));

        WrongPasswordException exception = assertThrows(WrongPasswordException.class,
                () -> userService.authentication(request));

        assertEquals(String.format(USER_HAS_ANOTHER_PASSWORD, USER_EMAIL), exception.getMessage());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verifyNoInteractions(userRepository, jwtService, userMapper);
    }

    @Test
    void authentication_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        UserLoginRequestDto request = mock(UserLoginRequestDto.class);

        when(request.login()).thenReturn(UNKNOWN_USER_EMAIL);
        when(request.password()).thenReturn(USER_PASSWORD);
        when(userRepository.findByEmail(UNKNOWN_USER_EMAIL)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.authentication(request));

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userRepository).findByEmail(UNKNOWN_USER_EMAIL);
        verifyNoInteractions(jwtService, userMapper);
    }

    @Test
    void getById_shouldReturnUserWhenUserExists() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userMapper.toUserResponseDto(user)).thenReturn(userResponseDto);

        UserResponseDto result = userService.getById(USER_ID);

        assertSame(userResponseDto, result);

        verify(userRepository).findById(USER_ID);
        verify(userMapper).toUserResponseDto(user);
    }

    @Test
    void getById_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getById(USER_ID));

        verify(userRepository).findById(USER_ID);
        verifyNoInteractions(userMapper);
    }

    @Test
    void changeUserRole_shouldChangeRoleWhenUserExists() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userMapper.toUserResponseDto(user)).thenReturn(userResponseDto);

        UserResponseDto result = userService.changeUserRole(USER_ID, Role.ROLE_ADMIN);

        assertSame(userResponseDto, result);

        verify(userRepository).findById(USER_ID);
        verify(user).setRole(Role.ROLE_ADMIN);
        verify(userRepository).save(user);
        verify(userMapper).toUserResponseDto(user);
    }

    @Test
    void changeUserRole_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.changeUserRole(USER_ID, Role.ROLE_ADMIN));

        verify(userRepository).findById(USER_ID);
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(userMapper);
    }

    @Test
    void deleteById_shouldDeleteUserWhenUserExists() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);

        assertDoesNotThrow(() -> userService.deleteById(USER_ID));

        verify(userRepository).existsById(USER_ID);
        verify(userRepository).deleteById(USER_ID);
    }

    @Test
    void deleteById_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThrows(UserNotFoundException.class, () -> userService.deleteById(USER_ID));

        verify(userRepository).existsById(USER_ID);
        verify(userRepository, never()).deleteById(anyLong());
    }

    @Test
    void getAllExecutors_shouldReturnExecutorsWhenExecutorsExist() {
        List<User> users = List.of(user);
        List<UserResponseDto> expected = List.of(userResponseDto);

        when(userRepository.findAllExecutors()).thenReturn(users);
        when(userMapper.toDtos(users)).thenReturn(expected);

        List<UserResponseDto> result = userService.getAllExecutors();

        assertEquals(expected, result);

        verify(userRepository).findAllExecutors();
        verify(userMapper).toDtos(users);
    }

    @Test
    void getAllExecutors_shouldReturnEmptyListWhenNoExecutorsExist() {
        when(userRepository.findAllExecutors()).thenReturn(List.of());
        when(userMapper.toDtos(List.of())).thenReturn(List.of());

        List<UserResponseDto> result = userService.getAllExecutors();

        assertTrue(result.isEmpty());

        verify(userRepository).findAllExecutors();
        verify(userMapper).toDtos(List.of());
    }

    @Test
    void getByLogin_shouldReturnUserWhenUserExists() {
        when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.of(user));

        User result = userService.getByLogin(USER_EMAIL);

        assertSame(user, result);

        verify(userRepository).findByEmail(USER_EMAIL);
    }

    @Test
    void getByLogin_shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        when(userRepository.findByEmail(UNKNOWN_USER_EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getByLogin(UNKNOWN_USER_EMAIL));

        verify(userRepository).findByEmail(UNKNOWN_USER_EMAIL);
    }

    @Test
    void getCurrentUser_shouldReturnCurrentUserWhenAuthenticationIsValid() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(USER_EMAIL, null, List.of());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Optional.of(user));

        User result = userService.getCurrentUser();

        assertSame(user, result);

        verify(validationService).validateAuthentication(authentication);
        verify(userRepository).findByEmail(USER_EMAIL);
    }

    @Test
    void getCurrentUser_shouldThrowExceptionWhenAuthenticationIsInvalid() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(USER_EMAIL, null, List.of());

        SecurityContextHolder.getContext().setAuthentication(authentication);

        doThrow(new RuntimeException()).when(validationService).validateAuthentication(authentication);

        assertThrows(RuntimeException.class, () -> userService.getCurrentUser());

        verify(validationService).validateAuthentication(authentication);
        verifyNoInteractions(userRepository);
    }

    @Test
    void getCurrentUser_shouldThrowUserNotFoundExceptionWhenCurrentUserDoesNotExist() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                UNKNOWN_USER_EMAIL,
                null,
                List.of()
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        when(userRepository.findByEmail(UNKNOWN_USER_EMAIL)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getCurrentUser());

        verify(validationService).validateAuthentication(authentication);
        verify(userRepository).findByEmail(UNKNOWN_USER_EMAIL);
    }

    @Test
    void isAdmin_shouldReturnTrueWhenUserHasAdminAuthority() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                USER_EMAIL,
                null,
                List.of(new SimpleGrantedAuthority(USER_ROLE_ADMIN))
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertTrue(userService.isAdmin());
    }

    @Test
    void isAdmin_shouldReturnFalseWhenUserDoesNotHaveAdminAuthority() {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                USER_EMAIL,
                null,
                List.of(new SimpleGrantedAuthority(USER_ROLE_USER))
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertFalse(userService.isAdmin());
    }

    @Test
    void isAdmin_shouldReturnFalseWhenAuthenticationIsNull() {
        SecurityContextHolder.clearContext();

        assertFalse(userService.isAdmin());
    }
}
