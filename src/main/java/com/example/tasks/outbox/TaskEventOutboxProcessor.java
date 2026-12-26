package com.example.tasks.outbox;

import com.example.tasks.events.TaskEvent;
import com.example.tasks.service.TaskEventOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.example.tasks.util.Constants.Errors.*;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Rabbit.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventOutboxProcessor {

    private final TaskEventOutboxService outboxService;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange}")
    private String exchangeName;

    @Value("${rabbitmq.outbox.confirm-timeout}")
    private long confirmTimeout;

    @Scheduled(fixedDelayString = "${rabbitmq.outbox.fixed-delay}")
    public void processOutbox() {
        var events = outboxService.claimPendingEvents();

        for (OutboxMessage event : events) {
            publish(event);
        }
    }

    private void publish(OutboxMessage event) {
        try {
            CorrelationData correlationData = sendEvent(event);

            awaitConfirmation(correlationData);

            outboxService.markAsSent(event.id());

            log.info(OUTBOX_EVENT_PUBLISHED, event.id(), event.taskId(), event.eventType());

        } catch (IllegalArgumentException exception) {
            handleInvalidEvent(event, exception);

        } catch (Exception exception) {
            handlePublishingFailure(event, exception);
        }
    }

    private CorrelationData sendEvent(OutboxMessage event) {
        String routingKey = getRoutingKey(event.eventType());

        TaskEvent taskEvent = new TaskEvent(event.taskId(), event.eventType(), event.title());

        CorrelationData correlationData = new CorrelationData(event.id().toString());

        rabbitTemplate.convertAndSend(exchangeName, routingKey, taskEvent, createPostProcessor(event), correlationData);

        return correlationData;
    }

    private MessagePostProcessor createPostProcessor(OutboxMessage event) {
        return message -> {
            message.getMessageProperties().setHeader(OUTBOX_ID_HEADER, event.id());

            return message;
        };
    }

    private void awaitConfirmation(CorrelationData correlationData) throws Exception {
        CorrelationData.Confirm confirm = correlationData.getFuture().get(confirmTimeout, TimeUnit.MILLISECONDS);

        if (!confirm.isAck()) {
            throw new IllegalStateException(RABBIT_NACK + confirm.getReason());
        }

        checkReturnedMessage(correlationData);
    }

    private void checkReturnedMessage(CorrelationData correlationData) {
        if (Objects.nonNull(correlationData.getReturned())) {
            throw new IllegalStateException(RABBIT_RETURNED_MESSAGE + correlationData.getReturned());
        }
    }

    private void handleInvalidEvent(OutboxMessage event, IllegalArgumentException exception) {
        log.error(INVALID_OUTBOX_EVENT_TYPE, event.id(), exception);

        outboxService.markAsFailed(event.id(), exception);
    }

    private void handlePublishingFailure(OutboxMessage event, Exception exception) {
        log.error(FAILED_TO_PUBLISH_OUTBOX_EVENT, event.id(), exception);

        outboxService.markAsPending(event.id(), exception);
    }

    private String getRoutingKey(String eventType) {
        return switch (eventType) {
            case CREATED_EVENT -> CREATED_ROUTING_KEY;
            case UPDATED_EVENT -> UPDATED_ROUTING_KEY;
            case STATUS_UPDATED_EVENT -> STATUS_UPDATED_ROUTING_KEY;
            case DELETED_EVENT -> DELETED_ROUTING_KEY;
            default -> throw new IllegalArgumentException(UNKNOWN_EVENT_TYPE + eventType);
        };
    }
}