package com.example.tasks.events;

import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.TaskEventOutboxService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Objects;

import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;
import static com.example.tasks.util.Constants.Rabbit.*;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskEventDlqListenerTest {

    @Mock
    private TaskAuditService taskAuditService;

    @Mock
    private TaskEventOutboxService outboxService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private MessageConverter rabbitMessageConverter;

    @Mock
    private Channel channel;

    @InjectMocks
    private TaskEventDlqListener dlqListener;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dlqListener, RETRY_QUEUE_FIELD, RETRY_QUEUE);
        ReflectionTestUtils.setField(dlqListener, CONFIRM_TIMEOUT_FIELD, CONFIRM_TIMEOUT);
    }

    @Test
    void handle_shouldCreateAuditMarkOutboxAsProcessedAndAcknowledgeMessageWhenProcessingSucceeds() throws Exception {
        Message message = createMessage(OUTBOX_EVENT_ID, null);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        dlqListener.handle(message, channel, DELIVERY_TAG);

        verify(rabbitMessageConverter).fromMessage(message);
        verify(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);
        verify(outboxService).markAsProcessed(OUTBOX_EVENT_ID);
        verify(channel).basicAck(DELIVERY_TAG, false);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void handle_shouldCreateAuditWithoutMarkingOutboxAsProcessedWhenOutboxIdIsMissing() throws Exception {
        Message message = createMessage(null, null);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        dlqListener.handle(message, channel, DELIVERY_TAG);

        verify(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);
        verify(outboxService, never()).markAsProcessed(OUTBOX_EVENT_ID);
        verify(channel).basicAck(DELIVERY_TAG, false);

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void handle_shouldPublishRetryMessageAndAcknowledgeOriginalMessageWhenAuditCreationFails() throws Exception {
        Message message = createMessage(OUTBOX_EVENT_ID, PREVIOUS_RETRY_COUNT);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        RuntimeException exception = new RuntimeException();

        doThrow(exception).when(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);

        mockRetryConfirmation(true, null);

        dlqListener.handle(message, channel, DELIVERY_TAG);

        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);

        verify(rabbitTemplate).send(
                eq(EMPTY_STRING),
                eq(RETRY_QUEUE),
                messageCaptor.capture(),
                any(CorrelationData.class)
        );

        assertEquals(EXPECTED_RETRY_COUNT, messageCaptor.getValue().getMessageProperties()
                .getHeaders()
                .get(RETRY_COUNT_HEADER)
        );

        verify(outboxService, never()).markAsProcessed(OUTBOX_EVENT_ID);
        verify(channel).basicAck(DELIVERY_TAG, false);
    }

    @Test
    void handle_shouldSetInitialRetryCountWhenRetryCountHeaderIsMissing() throws Exception {
        Message message = createMessage(OUTBOX_EVENT_ID, null);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        doThrow(new RuntimeException()).when(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);

        mockRetryConfirmation(true, null);

        dlqListener.handle(message, channel, DELIVERY_TAG);

        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);

        verify(rabbitTemplate).send(
                eq(EMPTY_STRING),
                eq(RETRY_QUEUE),
                messageCaptor.capture(),
                any(CorrelationData.class)
        );

        assertEquals(INITIAL_RETRY_COUNT, messageCaptor.getValue().getMessageProperties()
                .getHeaders()
                .get(RETRY_COUNT_HEADER)
        );

        verify(channel).basicAck(DELIVERY_TAG, false);
    }

    @Test
    void handle_shouldRejectMessageWhenRabbitDoesNotConfirmRetryPublication() throws Exception {
        Message message = createMessage(OUTBOX_EVENT_ID, null);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        doThrow(new RuntimeException()).when(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);

        mockRetryConfirmation(false, RABBIT_NACK_REASON);

        dlqListener.handle(message, channel, DELIVERY_TAG);

        verify(rabbitTemplate).send(
                eq(EMPTY_STRING),
                eq(RETRY_QUEUE),
                any(Message.class),
                any(CorrelationData.class)
        );

        verify(channel).basicNack(DELIVERY_TAG, false, true);
        verify(channel, never()).basicAck(DELIVERY_TAG, false);
    }

    @Test
    void handle_shouldRejectMessageWhenRetryPublicationFails() throws Exception {
        Message message = createMessage(OUTBOX_EVENT_ID, null);
        TaskEvent event = createTaskEvent();

        when(rabbitMessageConverter.fromMessage(message)).thenReturn(event);

        doThrow(new RuntimeException()).when(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);

        doThrow(new RuntimeException()).when(rabbitTemplate).send(eq(EMPTY_STRING), eq(RETRY_QUEUE),
                any(Message.class), any(CorrelationData.class));

        dlqListener.handle(message, channel, DELIVERY_TAG);

        verify(channel).basicNack(DELIVERY_TAG, false, true);
        verify(channel, never()).basicAck(DELIVERY_TAG, false);
    }

    private void mockRetryConfirmation(boolean ack, String reason) {
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(CORRELATION_DATA_ARGUMENT_INDEX);

            correlationData.getFuture().complete(new CorrelationData.Confirm(ack, reason));

            return null;
        }).when(rabbitTemplate).send(eq(EMPTY_STRING), eq(RETRY_QUEUE), any(Message.class), any(CorrelationData.class));
    }

    private Message createMessage(Long outboxId, Object retryCount) {
        MessageBuilder builder = MessageBuilder.withBody(EMPTY_MESSAGE_BODY);

        if (Objects.nonNull(outboxId)) {
            builder.setHeader(OUTBOX_ID_HEADER, outboxId);
        }

        if (Objects.nonNull(retryCount)) {
            builder.setHeader(RETRY_COUNT_HEADER, retryCount);
        }

        return builder.build();
    }

    private TaskEvent createTaskEvent() {
        return new TaskEvent(TASK_ID, CREATED_EVENT, TASK_TITLE);
    }
}