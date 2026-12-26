package com.example.tasks.mapper;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;
import com.example.tasks.entity.Task;
import com.example.tasks.entity.User;
import com.example.tasks.enums.TaskStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

import static com.example.tasks.util.Constants.Mapper.*;

@Mapper(componentModel = "spring")
public interface TaskMapper {

    @Mapping(target = "createdAt", expression = "java(formatDate(task.getCreatedAt()))")
    @Mapping(target = "lastModifiedAt", expression = "java(formatDate(task.getLastModifiedAt()))")
    @Mapping(target = "executor", expression = "java(getExecutorName(task.getExecutor()))")
    TaskResponseDto toDto(Task task);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = DEFAULT_TASK_STATUS)
    @Mapping(target = "createdAt", expression = "java(java.time.Instant.now())")
    @Mapping(target = "lastModifiedAt", expression = "java(java.time.Instant.now())")
    @Mapping(target = "admin", ignore = true)
    @Mapping(target = "executor", ignore = true)
    Task toEntity(TaskCreationDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", expression = "java(parseStatus(dto.status()))")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "admin", ignore = true)
    @Mapping(target = "executor", ignore = true)
    void updateEntity(TaskEditDto dto, @MappingTarget Task task);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "title", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "admin", ignore = true)
    @Mapping(target = "executor", ignore = true)
    @Mapping(target = "status", expression = "java(parseStatus(dto.status()))")
    void updateStatus(TaskStatusUpdateDto dto, @MappingTarget Task task);

    default TaskStatus parseStatus(String status) {
        try {
            return TaskStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalArgumentException(INVALID_TASK_STATUS + status + ALLOWED_TASK_STATUSES
                    + Arrays.toString(TaskStatus.values())
            );
        }
    }

    default String formatDate(Instant date) {
        if (Objects.isNull(date)) {
            return EMPTY_STRING;
        }

        return FORMATTER.format(date);
    }

    default String getExecutorName(User executor) {
        return Objects.nonNull(executor) ? executor.getName() : null;
    }
}