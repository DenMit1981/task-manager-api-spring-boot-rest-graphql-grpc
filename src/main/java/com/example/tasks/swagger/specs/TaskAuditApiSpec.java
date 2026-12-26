package com.example.tasks.swagger.specs;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.swagger.schemas.RestErrorExamples;
import com.example.tasks.swagger.schemas.RestErrorResponseSchema;
import com.example.tasks.swagger.schemas.TaskAuditResponseSchema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Tag(name = "Task Audit API", description = "Task audit history management")
public interface TaskAuditApiSpec {

    @Operation(summary = "Get all task audit records")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Audit records successfully retrieved",
                    content = @Content(
                            array = @ArraySchema(
                                    schema = @Schema(implementation = TaskAuditResponseSchema.class)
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
                    description = "Only administrators can retrieve all audit records",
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
    ResponseEntity<List<TaskAuditResponseDto>> getAllAudits();


    @Operation(summary = "Get audit records by task ID")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Audit records for the specified task",
                    content = @Content(
                            array = @ArraySchema(
                                    schema = @Schema(implementation = TaskAuditResponseSchema.class)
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
                    description = "User is not assigned to the specified task",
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
    ResponseEntity<List<TaskAuditResponseDto>> getAuditsByTaskId(
            @Parameter(description = "Task ID", example = "10", required = true)
            @PathVariable Long taskId
    );


    @Operation(summary = "Delete task audit records by task ID")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Audit records for the specified task successfully deleted",
                    content = @Content(
                            schema = @Schema(implementation = Boolean.class)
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
                    description = "Only administrators can delete audit records",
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
    ResponseEntity<Boolean> deleteAuditsByTaskId(
            @Parameter(description = "Task ID", example = "10", required = true)
            @PathVariable Long taskId
    );
}

