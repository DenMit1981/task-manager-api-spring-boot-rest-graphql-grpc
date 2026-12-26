package com.example.tasks.outbox;

import com.example.tasks.events.TaskEvent;
import com.example.tasks.service.TaskEventOutboxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.RABBIT_NACK;
import static com.example.tasks.util.Constants.Rabbit.*;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskEventOutboxProcessorTest {

    @Mock
    private TaskEventOutboxService outboxService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private TaskEventOutboxProcessor outboxProcessor;

    private OutboxMessage event;

    @BeforeEach
    void setUp() {
        setProcessorConfiguration();

        event = createOutboxMessage(OUTBOX_EVENT_ID, OUTBOX_TASK_ID, CREATED_EVENT, OUTBOX_TASK_TITLE);
    }

    @Test
    void processOutbox_shouldPublishEventAndMarkAsSentWhenConfirmationIsReceived() {
        mockPendingEvents(event);
        mockRabbitConfirmation(true, null);

        outboxProcessor.processOutbox();

        verifyPublishedEvent(event);
        verify(outboxService).markAsSent(OUTBOX_EVENT_ID);
        verify(outboxService, never()).markAsPending(any(), any());
        verify(outboxService, never()).markAsFailed(any(), any());
    }

    @Test
    void processOutbox_shouldNotPublishEventsWhenNoPendingEventsExist() {
        mockPendingEvents();

        outboxProcessor.processOutbox();

        verifyNoInteractions(rabbitTemplate);
        verify(outboxService, never()).markAsSent(any());
        verify(outboxService, never()).markAsPending(any(), any());
        verify(outboxService, never()).markAsFailed(any(), any());
    }

    @Test
    void processOutbox_shouldMarkEventAsFailedWhenEventTypeIsUnknown() {
        event = createOutboxMessage(OUTBOX_EVENT_ID, OUTBOX_TASK_ID, OUTBOX_INVALID_EVENT_TYPE, OUTBOX_TASK_TITLE);

        mockPendingEvents(event);

        outboxProcessor.processOutbox();

        ArgumentCaptor<IllegalArgumentException> exceptionCaptor = ArgumentCaptor.forClass(IllegalArgumentException.class);

        verify(outboxService).markAsFailed(eq(OUTBOX_EVENT_ID), exceptionCaptor.capture());

        assertEquals(OUTBOX_UNKNOWN_EVENT_ERROR, exceptionCaptor.getValue().getMessage());

        verifyNoInteractions(rabbitTemplate);
        verify(outboxService, never()).markAsSent(any());
        verify(outboxService, never()).markAsPending(any(), any());
    }

    @Test
    void processOutbox_shouldMarkEventAsPendingWhenRabbitNackIsReceived() {
        mockPendingEvents(event);
        mockRabbitConfirmation(false, OUTBOX_NACK_REASON);

        outboxProcessor.processOutbox();

        ArgumentCaptor<Exception> exceptionCaptor = ArgumentCaptor.forClass(Exception.class);

        verify(outboxService).markAsPending(eq(OUTBOX_EVENT_ID), exceptionCaptor.capture());

        assertInstanceOf(IllegalStateException.class, exceptionCaptor.getValue());

        assertEquals(RABBIT_NACK + OUTBOX_NACK_REASON, exceptionCaptor.getValue().getMessage());

        verify(outboxService, never()).markAsSent(any());
        verify(outboxService, never()).markAsFailed(any(), any());
    }

    @Test
    void processOutbox_shouldMarkEventAsPendingWhenRabbitPublishingFails() {
        mockPendingEvents(event);

        RuntimeException exception = createException();

        doThrow(exception).when(rabbitTemplate).convertAndSend(
                eq(OUTBOX_EXCHANGE_NAME),
                eq(CREATED_ROUTING_KEY),
                any(TaskEvent.class),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );

        outboxProcessor.processOutbox();

        verify(outboxService).markAsPending(OUTBOX_EVENT_ID, exception);

        verify(outboxService, never()).markAsSent(any());
        verify(outboxService, never()).markAsFailed(any(), any());
    }

    @Test
    void processOutbox_shouldSetOutboxIdHeaderWhenPublishingEvent() {
        mockPendingEvents(event);
        mockRabbitConfirmation(true, null);

        ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);

        outboxProcessor.processOutbox();

        verify(rabbitTemplate).convertAndSend(
                eq(OUTBOX_EXCHANGE_NAME),
                eq(CREATED_ROUTING_KEY),
                any(TaskEvent.class),
                postProcessorCaptor.capture(),
                any(CorrelationData.class)
        );

        Message message = createMessage();

        Message processedMessage = postProcessorCaptor.getValue().postProcessMessage(message);

        assertEquals(OUTBOX_EVENT_ID, processedMessage.getMessageProperties().getHeader(OUTBOX_ID_HEADER));
    }

    @Test
    void processOutbox_shouldPropagateExceptionWhenClaimingEventsFails() {
        RuntimeException exception = createException();

        when(outboxService.claimPendingEvents()).thenThrow(exception);

        assertSame(exception, assertThrows(RuntimeException.class, () -> outboxProcessor.processOutbox()));

        verifyNoInteractions(rabbitTemplate);
        verify(outboxService, never()).markAsSent(any());
        verify(outboxService, never()).markAsPending(any(), any());
        verify(outboxService, never()).markAsFailed(any(), any());
    }

    @Test
    void processOutbox_shouldContinueProcessingNextEventWhenPreviousEventFails() {
        OutboxMessage secondEvent = createOutboxMessage(
                SECOND_OUTBOX_EVENT_ID,
                SECOND_OUTBOX_TASK_ID,
                UPDATED_EVENT,
                UPDATED_OUTBOX_TASK_TITLE
        );

        mockPendingEvents(event, secondEvent);

        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(4);
            correlationData.getFuture().complete(createConfirmation(false, OUTBOX_NACK_REASON));
            return null;
        }).when(rabbitTemplate).convertAndSend(
                anyString(),
                anyString(),
                any(TaskEvent.class),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );

        outboxProcessor.processOutbox();

        verify(outboxService).markAsPending(eq(OUTBOX_EVENT_ID), any(Exception.class));

        verify(outboxService).markAsPending(eq(SECOND_OUTBOX_EVENT_ID), any(Exception.class));

        verify(rabbitTemplate, times(EXPECTED_OUTBOX_EVENTS_COUNT))
                .convertAndSend(
                        eq(OUTBOX_EXCHANGE_NAME),
                        anyString(),
                        any(TaskEvent.class),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class)
                );
    }

    private void setProcessorConfiguration() {
        ReflectionTestUtils.setField(outboxProcessor, OUTBOX_EXCHANGE_NAME_FIELD, OUTBOX_EXCHANGE_NAME);
        ReflectionTestUtils.setField(outboxProcessor, OUTBOX_CONFIRM_TIMEOUT_FIELD, OUTBOX_CONFIRM_TIMEOUT
        );
    }

    private OutboxMessage createOutboxMessage(Long eventId, Long taskId, String eventType, String title) {
        return new OutboxMessage(eventId, taskId, eventType, title);
    }

    private RuntimeException createException() {
        return new RuntimeException(OUTBOX_RABBIT_ERROR);
    }

    private Message createMessage() {
        return new Message(new byte[0], new MessageProperties());
    }

    private CorrelationData.Confirm createConfirmation(boolean acknowledged, String reason) {
        return new CorrelationData.Confirm(acknowledged, reason);
    }

    private void mockPendingEvents(OutboxMessage... events) {
        when(outboxService.claimPendingEvents()).thenReturn(List.of(events));
    }

    private void mockRabbitConfirmation(boolean acknowledged, String reason) {
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(4);

            correlationData.getFuture().complete(createConfirmation(acknowledged, reason));

            return null;
        }).when(rabbitTemplate).convertAndSend(
                anyString(),
                anyString(),
                any(TaskEvent.class),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );
    }

    private void verifyPublishedEvent(OutboxMessage expectedEvent) {
        ArgumentCaptor<TaskEvent> eventCaptor = ArgumentCaptor.forClass(TaskEvent.class);

        verify(rabbitTemplate).convertAndSend(
                eq(OUTBOX_EXCHANGE_NAME),
                eq(CREATED_ROUTING_KEY),
                eventCaptor.capture(),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );

        TaskEvent actualEvent = eventCaptor.getValue();

        assertEquals(expectedEvent.taskId(), actualEvent.taskId());
        assertEquals(expectedEvent.eventType(), actualEvent.eventType());
        assertEquals(expectedEvent.title(), actualEvent.title());
    }
}