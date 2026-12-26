package com.example.tasks.mapper;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.entity.TaskAudit;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;
import static com.example.tasks.util.Constants.Mapper.FORMATTER;

@Mapper(componentModel = "spring")
public interface TaskAuditMapper {

    @Mapping(target = "occurredAt", expression = "java(formatDate(audit.getOccurredAt()))")
    TaskAuditResponseDto toDto(TaskAudit audit);

    List<TaskAuditResponseDto> toDtos(List<TaskAudit> audits);

    default String formatDate(Instant occurredAt) {
        if (Objects.isNull(occurredAt)) {
            return EMPTY_STRING;
        }

        return FORMATTER.format(occurredAt);
    }
}