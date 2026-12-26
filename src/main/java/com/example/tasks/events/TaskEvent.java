package com.example.tasks.events;

public record TaskEvent(
        Long taskId,
        String eventType,
        String title
) {
}