package com.example.tasks.service.impl;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.entity.TaskAudit;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.mapper.TaskAuditMapper;
import com.example.tasks.repository.TaskAuditRepository;
import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.TaskService;
import com.example.tasks.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.example.tasks.util.Constants.Cache.*;
import static com.example.tasks.util.Constants.Errors.AUDIT_NOT_FOUND;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Security.ADMIN_PRE_AUTHORIZE;
import static com.example.tasks.util.Constants.Security.USER_PRE_AUTHORIZE;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskAuditServiceImpl implements TaskAuditService {

    private final TaskAuditRepository taskAuditRepository;
    private final TaskAuditMapper taskAuditMapper;
    private final TaskService taskService;
    private final UserService userService;

    @CacheEvict(value = {TASK_AUDITS, TASK_AUDITS_BY_TASK_ID}, allEntries = true)
    @Override
    public void create(Long taskId, String action, String details) {
        TaskAudit audit = new TaskAudit(taskId, action, details);

        taskAuditRepository.save(audit);

        log.info(TASK_AUDIT_CREATED, taskId, action);
    }

    @Cacheable(value = TASK_AUDITS)
    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Override
    public List<TaskAuditResponseDto> getAll() {
        log.info(ALL_TASK_AUDITS_LOADING);

        return taskAuditMapper.toDtos(taskAuditRepository.findAll());
    }

    @Cacheable(value = TASK_AUDITS_BY_TASK_ID, key = TASK_AUDITS_BY_TASK_ID_KEY)
    @PreAuthorize(USER_PRE_AUTHORIZE)
    @Override
    public List<TaskAuditResponseDto> getByTaskId(Long taskId) {
        checkTaskAuditAccess(taskId);

        log.info(TASK_AUDITS_LOADING, taskId);

        return taskAuditMapper.toDtos(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(taskId));
    }

    @CacheEvict(value = {TASK_AUDITS, TASK_AUDITS_BY_TASK_ID}, allEntries = true)
    @PreAuthorize(ADMIN_PRE_AUTHORIZE)
    @Override
    public boolean deleteByTaskId(Long taskId) {
        if (!taskAuditRepository.existsByTaskId(taskId)) {
            throw new AuditNotFoundException(String.format(AUDIT_NOT_FOUND, taskId));
        }

        taskAuditRepository.deleteByTaskId(taskId);

        log.info(TASK_AUDITS_BY_TASK_ID_DELETED, taskId);

        return true;
    }

    private void checkTaskAuditAccess(Long taskId) {
        if (!userService.isAdmin()) {
            taskService.checkExecutorAccess(taskId);
        }
    }
}
