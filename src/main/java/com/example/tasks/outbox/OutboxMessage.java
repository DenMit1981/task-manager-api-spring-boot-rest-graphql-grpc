package com.example.tasks.outbox;

public record OutboxMessage(
        Long id,
        Long taskId,
        String eventType,
        String title
) {
}