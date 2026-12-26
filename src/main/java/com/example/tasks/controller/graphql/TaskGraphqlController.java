package com.example.tasks.controller.graphql;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class TaskGraphqlController {

    private final TaskService taskService;

    @MutationMapping
    public TaskResponseDto createTask(@Argument("input") @Valid TaskCreationDto input) {
        return taskService.create(input);
    }

    @QueryMapping
    public List<TaskResponseDto> getAllTasks(
            @Argument Integer page,
            @Argument Integer size,
            @Argument List<String> sort) {
        return taskService.getAll(page, size, sort);
    }

    @QueryMapping
    public List<TaskResponseDto> searchTasks(
            @Argument TaskSearchDto criteria,
            @Argument Integer page,
            @Argument Integer size,
            @Argument List<String> sort) {
        return taskService.search(criteria, page, size, sort);
    }

    @QueryMapping
    public TaskResponseDto getTaskById(@Argument Long id) {
        return taskService.getById(id);
    }

    @MutationMapping
    public TaskResponseDto updateTask(@Argument("input") @Valid TaskEditDto input) {
        return taskService.update(input);
    }

    @MutationMapping
    public TaskResponseDto updateTaskStatus(@Argument("input") @Valid TaskStatusUpdateDto input) {
        return taskService.updateStatus(input);
    }

    @MutationMapping
    public boolean deleteTask(@Argument Long id) {
        return taskService.delete(id);
    }
}
