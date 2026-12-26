package com.example.tasks.swagger.specs;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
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

@Tag(name = "Task API", description = "Task management")
public interface TaskApiSpec {

    @Operation(summary = "Create a new task")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Task successfully created",
                    content = @Content(
                            schema = @Schema(implementation = TaskResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Task request validation failed",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task creation validation error",
                                    value = RestErrorExamples.TASK_CREATION_VALIDATION
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only administrators can create tasks",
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
                    description = "Task executor not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Executor not found",
                                    value = RestErrorExamples.EXECUTOR_NOT_FOUND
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
                    schema = @Schema(implementation = TaskCreationSchema.class)
            )
    )
    ResponseEntity<TaskResponseDto> createTask(
            @Valid @RequestBody TaskCreationDto input
    );


    @Operation(summary = "Get all tasks")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tasks successfully retrieved",
                    content = @Content(
                            array = @ArraySchema(
                                    schema = @Schema(implementation = TaskResponseSchema.class)
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid pagination or sorting parameters",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Invalid pagination or sorting",
                                    value = RestErrorExamples.INVALID_PAGINATION_OR_SORT
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User does not have permission to retrieve tasks",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Forbidden",
                                    value = RestErrorExamples.FORBIDDEN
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
    ResponseEntity<List<TaskResponseDto>> getAllTasks(
            @Parameter(description = "Page number, starting from 0", example = "0")
            @RequestParam(required = false) Integer page,

            @Parameter(description = "Number of tasks per page, maximum 100", example = "10")
            @RequestParam(required = false) Integer size,

            @Parameter(description = "Sorting: field,direction", example = "createdAt,desc")
            @RequestParam(required = false) String sort
    );


    @Operation(summary = "Search tasks")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Tasks matching search criteria",
                    content = @Content(
                            array = @ArraySchema(
                                    schema = @Schema(implementation = TaskResponseSchema.class)
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid pagination or sorting parameters",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Invalid pagination or sorting",
                                    value = RestErrorExamples.INVALID_PAGINATION_OR_SORT
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User does not have permission to search tasks",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Forbidden",
                                    value = RestErrorExamples.FORBIDDEN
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
                    schema = @Schema(implementation = TaskSearchSchema.class)
            )
    )
    ResponseEntity<List<TaskResponseDto>> searchTasks(
            @RequestBody TaskSearchDto criteria,

            @Parameter(description = "Page number, starting from 0", example = "0")
            @RequestParam(required = false) Integer page,

            @Parameter(description = "Number of tasks per page, maximum 100", example = "10")
            @RequestParam(required = false) Integer size,

            @Parameter(description = "Sorting: field,direction", example = "createdAt,desc")
            @RequestParam(required = false) String sort
    );


    @Operation(summary = "Get task by ID")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Task found",
                    content = @Content(
                            schema = @Schema(implementation = TaskResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User is not assigned to this task",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task access denied",
                                    value = RestErrorExamples.TASK_ACCESS_DENIED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Task not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task not found",
                                    value = RestErrorExamples.TASK_NOT_FOUND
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
    ResponseEntity<TaskResponseDto> getTaskById(
            @Parameter(description = "Task ID", example = "10", required = true)
            @PathVariable Long id
    );


    @Operation(summary = "Update task")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Task successfully updated",
                    content = @Content(
                            schema = @Schema(implementation = TaskResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Task validation failed or task status is invalid",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Task edit validation error",
                                            value = RestErrorExamples.TASK_EDIT_VALIDATION
                                    ),
                                    @ExampleObject(
                                            name = "Invalid task status",
                                            value = RestErrorExamples.INVALID_TASK_STATUS
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only administrators can update tasks",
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
                    description = "Task or assigned executor not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Task not found",
                                            value = RestErrorExamples.TASK_NOT_FOUND
                                    ),
                                    @ExampleObject(
                                            name = "Executor not found",
                                            value = RestErrorExamples.EXECUTOR_NOT_FOUND
                                    )
                            }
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
                    schema = @Schema(implementation = TaskEditSchema.class)
            )
    )
    ResponseEntity<TaskResponseDto> updateTask(
            @Valid @RequestBody TaskEditDto input
    );


    @Operation(summary = "Update task status")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Task status successfully updated",
                    content = @Content(
                            schema = @Schema(implementation = TaskResponseSchema.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Task status update validation failed or status is invalid",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = {
                                    @ExampleObject(
                                            name = "Status update validation error",
                                            value = RestErrorExamples.TASK_STATUS_VALIDATION
                                    ),
                                    @ExampleObject(
                                            name = "Invalid task status",
                                            value = RestErrorExamples.INVALID_TASK_STATUS
                                    )
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User is not allowed to update this task status",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task access denied",
                                    value = RestErrorExamples.TASK_ACCESS_DENIED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Task not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task not found",
                                    value = RestErrorExamples.TASK_NOT_FOUND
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
                    schema = @Schema(implementation = TaskStatusUpdateSchema.class)
            )
    )
    ResponseEntity<TaskResponseDto> updateTaskStatus(
            @Valid @RequestBody TaskStatusUpdateDto input
    );


    @Operation(summary = "Delete task")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Task successfully deleted",
                    content = @Content(schema = @Schema(implementation = Boolean.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Authentication required",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Unauthorized",
                                    value = RestErrorExamples.UNAUTHORIZED
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only administrators can delete tasks",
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
                    description = "Task not found",
                    content = @Content(
                            schema = @Schema(implementation = RestErrorResponseSchema.class),
                            examples = @ExampleObject(
                                    name = "Task not found",
                                    value = RestErrorExamples.TASK_NOT_FOUND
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
    ResponseEntity<Boolean> deleteTask(
            @Parameter(description = "Task ID", example = "10", required = true)
            @PathVariable Long id
    );
}

