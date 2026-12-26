package com.example.tasks.events;

import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.TaskEventOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.Objects;

import static com.example.tasks.util.Constants.Logs.EVENT_PROCESSED;
import static com.example.tasks.util.Constants.Logs.EVENT_RECEIVED;
import static com.example.tasks.util.Constants.Rabbit.OUTBOX_ID_HEADER;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventListener {

    private final TaskAuditService taskAuditService;
    private final TaskEventOutboxService outboxService;

    @RabbitListener(queues = "${rabbitmq.queue.events}", containerFactory = "rabbitListenerContainerFactory")
    public void handle(TaskEvent event, @Header(name = OUTBOX_ID_HEADER, required = false) Long outboxId) {
        log.info(EVENT_RECEIVED, event.taskId(), event.eventType(), outboxId);

        taskAuditService.create(event.taskId(), event.eventType(), event.title());

        if (Objects.nonNull(outboxId)) {
            outboxService.markAsProcessed(outboxId);
        }

        log.info(EVENT_PROCESSED, event.taskId(), outboxId);
    }
}
