package com.example.tasks.events;

import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.TaskEventOutboxService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.example.tasks.util.Constants.Errors.RABBIT_CONFIRM_FAILED;
import static com.example.tasks.util.Constants.Errors.RABBIT_MESSAGE_RETURNED;
import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Rabbit.OUTBOX_ID_HEADER;
import static com.example.tasks.util.Constants.Rabbit.RETRY_COUNT_HEADER;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskEventDlqListener {

    private final TaskAuditService taskAuditService;
    private final TaskEventOutboxService outboxService;
    private final RabbitTemplate rabbitTemplate;
    private final MessageConverter rabbitMessageConverter;

    @Value("${rabbitmq.queue.retry}")
    private String retryQueue;

    @Value("${rabbitmq.outbox.confirm-timeout}")
    private long confirmTimeout;

    @RabbitListener(queues = "${rabbitmq.queue.dead-letter}",
            containerFactory = "rabbitDlqListenerContainerFactory"
    )
    public void handle(Message message, Channel channel,
                       @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws Exception {
        Long outboxId = getOutboxId(message);

        try {
            processEvent(message, outboxId);

            acknowledgeMessage(channel, deliveryTag);
        } catch (Exception exception) {
            handleProcessingFailure(message, channel, deliveryTag, outboxId, exception);
        }
    }

    private Message createRetryMessage(Message originalMessage) {
        Object currentValue = originalMessage.getMessageProperties()
                .getHeaders()
                .get(RETRY_COUNT_HEADER);

        int retryCount = currentValue instanceof Number number ? number.intValue() : 0;

        return MessageBuilder.fromMessage(originalMessage)
                .setHeader(RETRY_COUNT_HEADER, retryCount + 1)
                .build();
    }

    private void publishAndConfirm(Message message) throws Exception {
        CorrelationData correlationData = new CorrelationData();

        rabbitTemplate.send("", retryQueue, message, correlationData);

        CorrelationData.Confirm confirm = correlationData.getFuture().get(confirmTimeout, TimeUnit.MILLISECONDS);

        if (!confirm.isAck()) {
            throw new IllegalStateException(RABBIT_CONFIRM_FAILED + confirm.getReason());
        }

        if (Objects.nonNull(correlationData.getReturned())) {
            throw new IllegalStateException(RABBIT_MESSAGE_RETURNED);
        }
    }

    private Long getOutboxId(Message message) {
        Object value = message.getMessageProperties()
                .getHeaders()
                .get(OUTBOX_ID_HEADER);

        if (value instanceof Number number) {
            return number.longValue();
        }

        return null;
    }

    private void processEvent(Message message, Long outboxId) {
        TaskEvent event = (TaskEvent) rabbitMessageConverter.fromMessage(message);

        log.warn(DLQ_EVENT_PROCESSING, event.taskId(), outboxId);

        taskAuditService.create(event.taskId(), event.eventType(), event.title());

        markOutboxAsProcessed(outboxId);

        log.info(DLQ_EVENT_PROCESSED, event.taskId(), outboxId);
    }

    private void markOutboxAsProcessed(Long outboxId) {
        if (Objects.nonNull(outboxId)) {
            outboxService.markAsProcessed(outboxId);
        }
    }

    private void handleProcessingFailure(Message message, Channel channel, long deliveryTag,
                                         Long outboxId, Exception exception) throws IOException {
        log.error(DLQ_EVENT_PROCESSING_FAILED, outboxId, exception);

        try {
            retryEvent(message, outboxId);

            acknowledgeMessage(channel, deliveryTag);
        } catch (Exception publishException) {
            log.error(DLQ_RETRY_PUBLISH_FAILED, publishException);

            channel.basicNack(deliveryTag, false, true);
        }
    }

    private void retryEvent(Message message, Long outboxId) throws Exception {
        Message retryMessage = createRetryMessage(message);

        publishAndConfirm(retryMessage);

        log.warn(DLQ_EVENT_RETRY_PUBLISHED, outboxId);
    }

    private void acknowledgeMessage(Channel channel, long deliveryTag) throws IOException {
        channel.basicAck(deliveryTag, false);
    }
}