package com.example.tasks.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

import static com.example.tasks.util.Constants.Entity.TASK_AUDIT_COLLECTION;

@Document(collection = TASK_AUDIT_COLLECTION)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class TaskAudit {

    @Id
    private String id;

    private Long taskId;

    private String action;

    private String details;

    private Instant occurredAt;

    public TaskAudit(Long taskId, String action, String details) {
        this.taskId = taskId;
        this.action = action;
        this.details = details;
        this.occurredAt = Instant.now();
    }
}
