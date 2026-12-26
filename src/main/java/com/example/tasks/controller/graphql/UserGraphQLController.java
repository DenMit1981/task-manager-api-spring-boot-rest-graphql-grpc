package com.example.tasks.controller.graphql;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class UserGraphQLController {

    private final UserService userService;

    @MutationMapping
    public UserRegisterResponseDto registerUser(@Argument("input") @Valid UserRegisterRequestDto input) {
        return userService.registration(input);
    }

    @MutationMapping
    public UserLoginResponseDto authenticateUser(@Argument("input") @Valid UserLoginRequestDto input) {
        return userService.authentication(input);
    }

    @QueryMapping
    public UserResponseDto userById(@Argument Long id) {
        return userService.getById(id);
    }

    @QueryMapping
    public List<UserResponseDto> executors() {
        return userService.getAllExecutors();
    }

    @MutationMapping
    public UserResponseDto changeUserRole(@Argument Long userId, @Argument Role newRole) {
        return userService.changeUserRole(userId, newRole);
    }

    @MutationMapping
    public Boolean deleteUser(@Argument Long userId) {
        userService.deleteById(userId);

        return true;
    }
}
