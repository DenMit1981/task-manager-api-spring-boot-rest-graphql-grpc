package com.example.tasks.entity;

import com.example.tasks.enums.EventStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

import static com.example.tasks.util.Constants.Entity.*;

@Entity
@Table(name = TASK_EVENT_OUTBOX_TABLE)
@Getter
@Setter
@NoArgsConstructor
public class TaskEventOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = TASK_ID_COLUMN, nullable = false)
    private Long taskId;

    @Column(name = EVENT_TYPE_COLUMN, nullable = false)
    private String eventType;

    @Column(name = TITLE_COLUMN)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = STATUS_COLUMN, nullable = false, length = OUTBOX_STATUS_LENGTH)
    private EventStatus status;

    @Column(name = ATTEMPTS_COLUMN, nullable = false)
    private int attempts;

    @Column(name = CREATED_AT_COLUMN, nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = SENT_AT_COLUMN)
    private Instant sentAt;

    @Column(name = LOCKED_AT_COLUMN)
    private Instant lockedAt;

    @Column(name = LAST_ERROR_COLUMN, columnDefinition = TEXT_COLUMN_TYPE)
    private String lastError;

    @PrePersist
    public void prePersist() {
        createdAt = Instant.now();
        status = EventStatus.PENDING;
        attempts = OUTBOX_DEFAULT_ATTEMPTS;
    }
}