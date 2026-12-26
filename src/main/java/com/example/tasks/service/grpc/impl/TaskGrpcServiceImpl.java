package com.example.tasks.service.grpc.impl;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.proto.OperationReply;
import com.example.tasks.proto.SearchTasksRequest;
import com.example.tasks.proto.TaskListReply;
import com.example.tasks.proto.TaskReply;
import com.example.tasks.service.TaskService;
import com.example.tasks.service.ValidationService;
import com.example.tasks.service.grpc.TaskGrpcService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Grpc.DEFAULT_TASK_ID;
import static com.example.tasks.util.Constants.Grpc.TASK_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskGrpcServiceImpl implements TaskGrpcService {

    private final TaskService taskService;
    private final ValidationService validationService;

    @Override
    public TaskReply createTask(String title, String description, String executor) {
        TaskCreationDto dto = new TaskCreationDto(title, description, executor);

        validationService.validate(dto);

        return toReply(taskService.create(dto));
    }

    @Override
    public TaskListReply getAllTasks(Integer page, Integer size, List<String> sort) {
        return toTaskListReply(taskService.getAll(page, size, sort));
    }

    @Override
    public TaskListReply searchTasks(SearchTasksRequest request, Integer page, Integer size, List<String> sort) {
        TaskSearchDto criteria = toSearchDto(request);

        return toTaskListReply(taskService.search(criteria, page, size, sort));
    }


    @Override
    public TaskReply getTaskById(long id) {
        return toReply(taskService.getById(id));
    }

    @Override
    public TaskReply updateTask(long id, String title, String description, String status, String executor) {
        TaskEditDto dto = new TaskEditDto(id, title, description, status, executor);

        validationService.validate(dto);

        return toReply(taskService.update(dto));
    }

    @Override
    public TaskReply updateTaskStatus(long id, String status) {
        TaskStatusUpdateDto dto = new TaskStatusUpdateDto(id, status);

        validationService.validate(dto);

        return toReply(taskService.updateStatus(dto));
    }

    @Override
    public OperationReply deleteTask(long id) {
        taskService.delete(id);

        return OperationReply.newBuilder()
                .setSuccess(true)
                .setMessage(TASK_DELETED_SUCCESSFULLY)
                .build();
    }

    private TaskReply toReply(TaskResponseDto task) {
        return TaskReply.newBuilder()
                .setId(Objects.isNull(task.id()) ? DEFAULT_TASK_ID : task.id())
                .setTitle(nullToEmpty(task.title()))
                .setDescription(nullToEmpty(task.description()))
                .setStatus(Objects.isNull(task.status()) ? EMPTY_STRING : task.status().name())
                .setCreatedAt(nullToEmpty(task.createdAt()))
                .setLastModifiedAt(nullToEmpty(task.lastModifiedAt()))
                .setExecutor(nullToEmpty(task.executor()))
                .build();
    }

    private TaskSearchDto toSearchDto(SearchTasksRequest request) {
        return new TaskSearchDto(
                request.hasId() ? request.getId() : null,
                request.hasTitle() ? request.getTitle() : null,
                request.hasStatus() ? request.getStatus() : null,
                request.hasCreatedAt() ? request.getCreatedAt() : null,
                request.hasLastModifiedAt() ? request.getLastModifiedAt() : null,
                request.hasExecutor() ? request.getExecutor() : null
        );
    }

    private TaskListReply toTaskListReply(List<TaskResponseDto> tasks) {
        TaskListReply.Builder reply = TaskListReply.newBuilder();

        for (TaskResponseDto task : tasks) {
            reply.addTasks(toReply(task));
        }

        return reply.build();
    }

    private String nullToEmpty(String value) {
        return Objects.isNull(value) ? EMPTY_STRING : value;
    }
}
