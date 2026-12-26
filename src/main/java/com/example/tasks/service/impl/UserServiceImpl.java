package com.example.tasks.service.impl;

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
import com.example.tasks.service.UserService;
import com.example.tasks.service.ValidationService;
import com.example.tasks.service.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Cache.*;
import static com.example.tasks.util.Constants.Errors.USER_HAS_ANOTHER_PASSWORD;
import static com.example.tasks.util.Constants.Errors.USER_NOT_FOUND;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Security.ADMIN_AUTHORITY;
import static com.example.tasks.util.Constants.Security.ADMIN_PRE_AUTHORIZE;
import static com.example.tasks.util.Constants.Task.ID_FIELD;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final ValidationService validationService;

    @Transactional
    @CacheEvict(value = EXECUTORS, allEntries = true)
    @Override
    public UserRegisterResponseDto registration(UserRegisterRequestDto userRegisterRequestDto) {
        validateUserRegistration(userRegisterRequestDto);

        String password = passwordEncoder.encode(userRegisterRequestDto.password());

        User user = userMapper.toUser(userRegisterRequestDto, password, Role.ROLE_USER);

        userRepository.save(user);

        log.info(USER_REGISTERED, user.getEmail());

        return userMapper.toUserRegisterResponseDto(user, String.format(SUCCESSFUL_REGISTRATION, user.getName()));
    }

    @Transactional
    @Override
    public UserLoginResponseDto authentication(UserLoginRequestDto userLoginRequestDto) {
        authenticateUser(userLoginRequestDto);

        User user = getByLogin(userLoginRequestDto.login());

        String token = jwtService.generateToken(user);

        return userMapper.toUserLoginResponseDto(user, token);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = USERS_BY_ID, key = USER_ID_KEY)
    @Override
    public UserResponseDto getById(Long userId) {
        log.info(USER_BY_ID_LOADING, userId);

        return userMapper.toUserResponseDto(findById(userId));
    }

    @Transactional
    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Caching(evict = {
            @CacheEvict(value = USERS_BY_ID, key = USER_ID_KEY),
            @CacheEvict(value = EXECUTORS, allEntries = true)
    })
    @Override
    public UserResponseDto changeUserRole(Long userId, Role newRole) {
        User user = findById(userId);

        user.setRole(newRole);

        userRepository.save(user);

        log.info(USER_ROLE_CHANGED, user.getEmail(), newRole);

        return userMapper.toUserResponseDto(user);
    }

    @Transactional
    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Caching(evict = {
            @CacheEvict(value = USERS_BY_ID, key = USER_ID_KEY),
            @CacheEvict(value = EXECUTORS, allEntries = true)
    })
    @Override
    public void deleteById(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, userId));
        }

        userRepository.deleteById(userId);

        log.info(USER_DELETED, userId);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = EXECUTORS)
    @Override
    public List<UserResponseDto> getAllExecutors() {
        log.info(EXECUTORS_LOADING);

        return userMapper.toDtos(userRepository.findAllExecutors());
    }

    @Override
    public User getByLogin(String login) {
        return userRepository.findByEmail(login)
                .orElseThrow(() -> new UserNotFoundException(String.format(USER_NOT_FOUND, "email", login)));
    }

    @Override
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        validationService.validateAuthentication(authentication);

        return getByLogin(authentication.getName());
    }

    @Override
    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return Objects.nonNull(authentication) && hasAdminAuthority(authentication);
    }

    private void validateUserRegistration(UserRegisterRequestDto userDto) {
        boolean emailExists = userRepository.existsByEmail(userDto.email());

        validationService.validateUserRegistration(userDto, emailExists);
    }

    private void authenticateUser(UserLoginRequestDto userLoginRequestDto) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(userLoginRequestDto.login(), userLoginRequestDto.password())
            );
        } catch (BadCredentialsException ex) {
            throw new WrongPasswordException(USER_HAS_ANOTHER_PASSWORD.formatted(userLoginRequestDto.login()));
        }
    }

    private boolean hasAdminAuthority(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> ADMIN_AUTHORITY.equals(authority.getAuthority()));
    }

    private User findById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(String.format(USER_NOT_FOUND, ID_FIELD, userId)));
    }
}

