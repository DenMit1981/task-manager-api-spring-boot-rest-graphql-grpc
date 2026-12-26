package com.example.tasks.service.impl;

import com.example.tasks.events.TaskEvent;
import com.example.tasks.enums.EventStatus;
import com.example.tasks.outbox.OutboxMessage;
import com.example.tasks.entity.TaskEventOutbox;
import com.example.tasks.service.TaskEventOutboxService;
import com.example.tasks.repository.TaskEventOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static com.example.tasks.util.Constants.Errors.OUTBOX_EVENT_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class TaskEventOutboxServiceImpl implements TaskEventOutboxService {

    private final TaskEventOutboxRepository taskEventOutboxRepository;

    @Value("${rabbitmq.outbox.batch-size}")
    private int batchSize;

    @Value("${rabbitmq.outbox.processing-timeout}")
    private long processingTimeout;

    @Transactional
    @Override
    public void save(TaskEvent event) {
        TaskEventOutbox outbox = new TaskEventOutbox();

        outbox.setTaskId(event.taskId());
        outbox.setEventType(event.eventType());
        outbox.setTitle(event.title());

        taskEventOutboxRepository.save(outbox);
    }

    @Transactional
    @Override
    public List<OutboxMessage> claimPendingEvents() {
        taskEventOutboxRepository.releaseExpiredEvents(Instant.now().minusMillis(processingTimeout));

        List<TaskEventOutbox> events = taskEventOutboxRepository.findNextEventsForUpdate(batchSize);

        Instant now = Instant.now();

        return events.stream()
                .map(event -> claimEvent(event, now))
                .toList();
    }

    @Transactional
    @Override
    public void markAsSent(Long id) {
        TaskEventOutbox event = getEvent(id);

        event.setStatus(EventStatus.SENT);
        event.setSentAt(Instant.now());
        event.setLockedAt(null);
        event.setLastError(null);
    }

    @Transactional
    @Override
    public void markAsProcessed(Long id) {
        TaskEventOutbox event = getEvent(id);

        event.setStatus(EventStatus.PROCESSED);
        event.setLockedAt(null);
        event.setLastError(null);
    }

    @Transactional
    @Override
    public void markAsPending(Long id, Exception exception) {
        TaskEventOutbox event = getEvent(id);

        event.setStatus(EventStatus.PENDING);
        event.setLockedAt(null);
        event.setLastError(exception.getMessage());
    }

    @Transactional
    @Override
    public void markAsFailed(Long id, Exception exception) {
        TaskEventOutbox event = getEvent(id);

        event.setStatus(EventStatus.FAILED);
        event.setLockedAt(null);
        event.setLastError(exception.getMessage());
    }

    private OutboxMessage claimEvent(TaskEventOutbox event, Instant now) {
        event.setStatus(EventStatus.PROCESSING);
        event.setLockedAt(now);
        event.setAttempts(event.getAttempts() + 1);

        return new OutboxMessage(event.getId(), event.getTaskId(), event.getEventType(), event.getTitle());
    }

    private TaskEventOutbox getEvent(Long id) {
        return taskEventOutboxRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(String.format(OUTBOX_EVENT_NOT_FOUND, id)));
    }
}