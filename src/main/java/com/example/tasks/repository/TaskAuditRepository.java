package com.example.tasks.repository;

import com.example.tasks.entity.TaskAudit;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TaskAuditRepository extends MongoRepository<TaskAudit, String> {

    List<TaskAudit> findByTaskIdOrderByOccurredAtDesc(Long taskId);

    void deleteByTaskId(Long taskId);

    boolean existsByTaskId(Long taskId);
}