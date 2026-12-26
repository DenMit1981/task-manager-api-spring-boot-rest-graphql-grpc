package com.example.tasks.service;

import com.example.tasks.dto.response.TaskAuditResponseDto;

import java.util.List;

public interface TaskAuditService {

    void create(Long taskId, String action, String details);

    List<TaskAuditResponseDto> getAll();

    List<TaskAuditResponseDto> getByTaskId(Long taskId);

    boolean deleteByTaskId(Long taskId);
}
