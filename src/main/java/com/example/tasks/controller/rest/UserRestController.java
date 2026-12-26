package com.example.tasks.controller.rest;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.service.UserService;
import com.example.tasks.swagger.specs.UserApiSpec;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.example.tasks.util.Constants.Rest.*;

@RestController
@RequestMapping(API_USERS)
@RequiredArgsConstructor
public class UserRestController implements UserApiSpec {

    private final UserService userService;

    @PostMapping(USER_REGISTER)
    public ResponseEntity<UserRegisterResponseDto> registerUser(@Valid @RequestBody UserRegisterRequestDto input) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.registration(input));
    }

    @PostMapping(USER_LOGIN)
    public ResponseEntity<UserLoginResponseDto> authenticateUser(@Valid @RequestBody UserLoginRequestDto input) {
        return ResponseEntity.ok(userService.authentication(input));
    }

    @GetMapping(USER_BY_ID)
    public ResponseEntity<UserResponseDto> userById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @GetMapping(USER_EXECUTORS)
    public ResponseEntity<List<UserResponseDto>> executors() {
        return ResponseEntity.ok(userService.getAllExecutors());
    }

    @PatchMapping(USER_ROLE)
    public ResponseEntity<UserResponseDto> changeUserRole(@PathVariable Long userId, @RequestParam Role newRole) {
        return ResponseEntity.ok(userService.changeUserRole(userId, newRole));
    }

    @DeleteMapping(USER_BY_ID)
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteById(id);

        return ResponseEntity.noContent().build();
    }
}
