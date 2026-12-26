package com.example.tasks.swagger.specs;

import com.example.tasks.dto.request.UserLoginRequestDto;
import com.example.tasks.dto.request.UserRegisterRequestDto;
import com.example.tasks.dto.response.UserLoginResponseDto;
import com.example.tasks.dto.response.UserRegisterResponseDto;
import com.example.tasks.dto.response.UserResponseDto;
import com.example.tasks.enums.Role;
import com.example.tasks.swagger.schemas.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Tag(name = "User API", description = "User management and authentication")
public interface UserApiSpec {

    @Operation(
            summary = "Register a new user",
            description = "Creates a new user account"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "User successfully registered",
                    content = @Content(
                            schema = @Schema(implementation = UserRegisterResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Passwords do not match or request validation failed",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Passwords do not match",
                                            value = RestErrorExamples.PASSWORDS_DO_NOT_MATCH
                                    ),
                                    @ExampleObject(
                                            name = "Registration validation error",
                                            value = RestErrorExamples.USER_REGISTER_VALIDATION
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "User with this email already exists",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "User already exists",
                                    value = RestErrorExamples.USER_ALREADY_EXISTS
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    schema = @Schema(implementation = UserRegisterRequestSchema.class)
            )
    )
    ResponseEntity<UserRegisterResponseDto> registerUser(
            @Valid @RequestBody UserRegisterRequestDto input
    );


    @Operation(
            summary = "Authenticate user",
            description = "Authenticates user and returns JWT token"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User successfully authenticated",
                    content = @Content(
                            schema = @Schema(implementation = UserLoginResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Login request validation failed",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Login validation error",
                                    value = RestErrorExamples.USER_LOGIN_VALIDATION
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Incorrect password",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Wrong password",
                                    value = RestErrorExamples.WRONG_PASSWORD
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = @Content(
                    schema = @Schema(implementation = UserLoginRequestSchema.class)
            )
    )
    ResponseEntity<UserLoginResponseDto> authenticateUser(
            @Valid @RequestBody UserLoginRequestDto input
    );


    @Operation(summary = "Get user by ID")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User found",
                    content = @Content(
                            schema = @Schema(implementation = UserResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "User not found",
                                    value = RestErrorExamples.USER_NOT_FOUND
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    ResponseEntity<UserResponseDto> userById(
            @Parameter(description = "User ID", example = "10", required = true)
            @PathVariable Long id
    );


    @Operation(summary = "Get all task executors")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Executors successfully retrieved",
                    content = @Content(
                            array = @ArraySchema(
                                    schema = @Schema(implementation = UserResponseSchema.class)
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    ResponseEntity<List<UserResponseDto>> executors();


    @Operation(summary = "Change user role")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User role successfully changed",
                    content = @Content(
                            schema = @Schema(implementation = UserResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Current user does not have administrator permissions",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Forbidden",
                                    value = RestErrorExamples.FORBIDDEN
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "User not found",
                                    value = RestErrorExamples.USER_NOT_FOUND
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    ResponseEntity<UserResponseDto> changeUserRole(
            @Parameter(description = "User ID", example = "10", required = true)
            @PathVariable Long userId,

            @Parameter(
                    description = "New user role",
                    example = "ROLE_ADMIN",
                    required = true
            )
            @RequestParam Role newRole
    );


    @Operation(summary = "Delete user")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "User successfully deleted"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Current user does not have administrator permissions",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Forbidden",
                                    value = RestErrorExamples.FORBIDDEN
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "User not found",
                                    value = RestErrorExamples.USER_NOT_FOUND
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Unexpected server error",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Internal server error",
                                    value = RestErrorExamples.INTERNAL_SERVER_ERROR
                            )
                    )
            )
    })
    ResponseEntity<Void> deleteUser(
            @Parameter(description = "User ID", example = "10", required = true)
            @PathVariable Long userId
    );
}

