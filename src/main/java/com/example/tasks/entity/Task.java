package com.example.tasks.entity;

import com.example.tasks.enums.TaskStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;

import static com.example.tasks.util.Constants.Entity.*;

@Entity
@Table(name = TASKS_TABLE)
@NoArgsConstructor
@Getter
@Setter
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false, length = TASK_TITLE_LENGTH)
    private String title;

    @Column(length = TASK_DESCRIPTION_LENGTH)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = TASK_STATUS_LENGTH)
    private TaskStatus status = TaskStatus.NEW;

    @Column(name = CREATED_AT_COLUMN, nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = LAST_MODIFIED_AT_COLUMN, nullable = false)
    private Instant lastModifiedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = ADMIN_ID_COLUMN, foreignKey = @ForeignKey(name = FK_TASKS_ADMIN))
    private User admin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = EXECUTOR_ID_COLUMN, foreignKey = @ForeignKey(name = FK_TASKS_EXECUTOR))
    private User executor;

    public Task(String title, String description) {
        this.title = title;
        this.description = description;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (Objects.isNull(createdAt)) {
            createdAt = now;
        }

        lastModifiedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        lastModifiedAt = Instant.now();
    }
}