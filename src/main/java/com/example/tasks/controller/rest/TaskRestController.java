package com.example.tasks.controller.rest;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.service.TaskService;
import com.example.tasks.swagger.specs.TaskApiSpec;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Rest.*;

@RestController
@RequestMapping(API_TASKS)
@RequiredArgsConstructor
public class TaskRestController implements TaskApiSpec {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<TaskResponseDto> createTask(@Valid @RequestBody TaskCreationDto input) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.create(input));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponseDto>> getAllTasks(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(taskService.getAll(page, size, convertSort(sort)));
    }

    @PostMapping(TASK_SEARCH)
    public ResponseEntity<List<TaskResponseDto>> searchTasks(
            @RequestBody TaskSearchDto criteria,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(taskService.search(criteria, page, size, convertSort(sort)));
    }

    @GetMapping(TASK_BY_ID)
    public ResponseEntity<TaskResponseDto> getTaskById(@PathVariable Long id) {
        return ResponseEntity.ok(taskService.getById(id));
    }

    @PutMapping
    public ResponseEntity<TaskResponseDto> updateTask(@Valid @RequestBody TaskEditDto input) {
        return ResponseEntity.ok(taskService.update(input));
    }

    @PatchMapping(TASK_STATUS)
    public ResponseEntity<TaskResponseDto> updateTaskStatus(@Valid @RequestBody TaskStatusUpdateDto input) {
        return ResponseEntity.ok(taskService.updateStatus(input));
    }

    @DeleteMapping(TASK_BY_ID)
    public ResponseEntity<Boolean> deleteTask(@PathVariable Long id) {
        return ResponseEntity.ok(taskService.delete(id));
    }

    private List<String> convertSort(String sort) {
        return Objects.isNull(sort) ? null : List.of(sort);
    }
}
