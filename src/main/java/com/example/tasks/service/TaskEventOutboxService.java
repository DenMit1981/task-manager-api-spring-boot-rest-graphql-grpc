package com.example.tasks.service;

import com.example.tasks.events.TaskEvent;
import com.example.tasks.outbox.OutboxMessage;

import java.util.List;

public interface TaskEventOutboxService {

    void save(TaskEvent event);

    List<OutboxMessage> claimPendingEvents();

    void markAsSent(Long id);

    void markAsProcessed(Long id);

    void markAsPending(Long id, Exception exception);

    void markAsFailed(Long id, Exception exception);
}
