package com.example.tasks.service;

import com.example.tasks.dto.request.TaskCreationDto;
import com.example.tasks.dto.request.TaskEditDto;
import com.example.tasks.dto.request.TaskSearchDto;
import com.example.tasks.dto.request.TaskStatusUpdateDto;
import com.example.tasks.dto.response.TaskResponseDto;

import java.util.List;

public interface TaskService {

    TaskResponseDto create(TaskCreationDto dto);

    List<TaskResponseDto> getAll(Integer page, Integer size, List<String> sort);

    List<TaskResponseDto> search(TaskSearchDto criteria, Integer page, Integer size, List<String> sort);

    TaskResponseDto getById(Long id);

    TaskResponseDto update(TaskEditDto dto);

    TaskResponseDto updateStatus(TaskStatusUpdateDto dto);

    boolean delete(Long id);

    void checkExecutorAccess(Long taskId);

    void checkTaskExists(Long id);
}
