package com.example.tasks.service;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.entity.User;
import com.example.tasks.enums.Role;

import java.util.List;

public interface UserService {

    UserRegisterResponseDto registration(UserRegisterRequestDto userRegisterRequestDto);

    UserLoginResponseDto authentication(UserLoginRequestDto userLoginRequestDto);

    UserResponseDto getById(Long userId);

    UserResponseDto changeUserRole(Long userId, Role newRole);

    void deleteById(Long userId);

    List<UserResponseDto> getAllExecutors();

    User getByLogin(String login);

    User getCurrentUser();

    boolean isAdmin();
}
