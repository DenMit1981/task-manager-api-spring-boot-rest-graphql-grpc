package com.example.tasks.events;

import com.example.tasks.service.TaskEventOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static com.example.tasks.util.Constants.Logs.TASK_EVENT_SAVED;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventPublisher {

    private final TaskEventOutboxService outboxService;

    public void publish(TaskEvent event) {
        outboxService.save(event);

        log.info(TASK_EVENT_SAVED, event.taskId(), event.eventType());
    }
}