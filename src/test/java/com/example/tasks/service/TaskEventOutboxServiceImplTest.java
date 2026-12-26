package com.example.tasks.service;

import com.example.tasks.entity.TaskEventOutbox;
import com.example.tasks.enums.EventStatus;
import com.example.tasks.events.TaskEvent;
import com.example.tasks.outbox.OutboxMessage;
import com.example.tasks.repository.TaskEventOutboxRepository;
import com.example.tasks.service.impl.TaskEventOutboxServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static com.example.tasks.util.Constants.Errors.OUTBOX_EVENT_NOT_FOUND;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@ExtendWith(MockitoExtension.class)
class TaskEventOutboxServiceImplTest {

    @Mock
    private TaskEventOutboxRepository taskEventOutboxRepository;

    @InjectMocks
    private TaskEventOutboxServiceImpl taskEventOutboxService;

    private TaskEventOutbox event;

    @BeforeEach
    void setUp() {
        setOutboxConfiguration();

        event = createOutboxEvent(OUTBOX_EVENT_ID, OUTBOX_TASK_ID, OUTBOX_EVENT_TYPE_CREATED, OUTBOX_TASK_TITLE);
    }

    @Test
    void save_shouldPersistOutboxEventWhenValidEventIsProvided() {
        TaskEvent taskEvent = createTaskEvent();

        taskEventOutboxService.save(taskEvent);

        ArgumentCaptor<TaskEventOutbox> captor = ArgumentCaptor.forClass(TaskEventOutbox.class);

        verify(taskEventOutboxRepository).save(captor.capture());

        assertOutboxEvent(captor.getValue());
    }

    @Test
    void save_shouldPropagateExceptionWhenRepositoryFails() {
        TaskEvent taskEvent = createTaskEvent();

        RuntimeException exception = createException(DATABASE_ERROR);

        doThrow(exception).when(taskEventOutboxRepository).save(any(TaskEventOutbox.class));

        assertSame(exception, assertThrows(RuntimeException.class, () -> taskEventOutboxService.save(taskEvent)));
    }

    @Test
    void claimPendingEvents_shouldClaimEventsWhenPendingEventsExist() {
        TaskEventOutbox secondEvent = createOutboxEvent(
                SECOND_OUTBOX_EVENT_ID,
                SECOND_OUTBOX_TASK_ID,
                OUTBOX_EVENT_TYPE_UPDATED,
                UPDATED_OUTBOX_TASK_TITLE
        );

        mockPendingEvents(event, secondEvent);

        List<OutboxMessage> result = taskEventOutboxService.claimPendingEvents();

        assertEquals(EXPECTED_OUTBOX_EVENTS_COUNT, result.size());
        assertOutboxMessage(result.get(FIRST_OUTBOX_EVENT_INDEX), event);
        assertOutboxMessage(result.get(SECOND_OUTBOX_EVENT_INDEX), secondEvent);

        assertClaimedEvent(event);
        assertClaimedEvent(secondEvent);
    }

    @Test
    void claimPendingEvents_shouldReturnEmptyListWhenNoPendingEventsExist() {
        mockPendingEvents();

        List<OutboxMessage> result = taskEventOutboxService.claimPendingEvents();

        assertTrue(result.isEmpty());
    }

    @Test
    void claimPendingEvents_shouldIncrementAttemptsForEachEventWhenEventsAreClaimed() {
        event.setAttempts(OUTBOX_PREVIOUS_ATTEMPTS);

        mockPendingEvents(event);

        taskEventOutboxService.claimPendingEvents();

        assertEquals(OUTBOX_PREVIOUS_ATTEMPTS + 1, event.getAttempts());
    }

    @Test
    void claimPendingEvents_shouldPropagateExceptionWhenExpiredEventsReleaseFails() {
        RuntimeException exception = createException(DATABASE_ERROR);

        doThrow(exception).when(taskEventOutboxRepository).releaseExpiredEvents(any(Instant.class));

        assertSame(exception, assertThrows(RuntimeException.class, () -> taskEventOutboxService.claimPendingEvents()));

        verify(taskEventOutboxRepository, never()).findNextEventsForUpdate(OUTBOX_BATCH_SIZE);
    }

    @Test
    void claimPendingEvents_shouldPropagateExceptionWhenRepositoryFails() {
        RuntimeException exception = createException(DATABASE_ERROR);

        doThrow(exception).when(taskEventOutboxRepository).findNextEventsForUpdate(OUTBOX_BATCH_SIZE);

        assertSame(exception, assertThrows(RuntimeException.class, () -> taskEventOutboxService.claimPendingEvents()));
    }

    @Test
    void markAsSent_shouldUpdateEventStatusWhenEventExists() {
        mockEventExists();

        taskEventOutboxService.markAsSent(OUTBOX_EVENT_ID);

        assertEquals(EventStatus.SENT, event.getStatus());
        assertNotNull(event.getSentAt());

        assertEventUnlocked(event);
    }

    @Test
    void markAsSent_shouldThrowExceptionWhenEventDoesNotExist() {
        assertEventNotFound(id -> taskEventOutboxService.markAsSent(id));
    }

    @Test
    void markAsProcessed_shouldUpdateEventStatusWhenEventExists() {
        assertStatusUpdated(id -> taskEventOutboxService.markAsProcessed(id));
    }

    @Test
    void markAsProcessed_shouldThrowExceptionWhenEventDoesNotExist() {
        assertEventNotFound(id -> taskEventOutboxService.markAsProcessed(id));
    }

    @Test
    void markAsPending_shouldUpdateEventStatusAndErrorWhenEventExists() {
        Exception exception = createException(TEMPORARY_ERROR);

        assertErrorStatusUpdated(EventStatus.PENDING, exception,
                (id, error) -> taskEventOutboxService.markAsPending(id, error));
    }

    @Test
    void markAsPending_shouldThrowExceptionWhenEventDoesNotExist() {
        Exception exception = createException(TEMPORARY_ERROR);

        assertEventNotFound(id -> taskEventOutboxService.markAsPending(id, exception));
    }

    @Test
    void markAsFailed_shouldUpdateEventStatusAndErrorWhenEventExists() {
        Exception exception = createException(PERMANENT_ERROR);

        assertErrorStatusUpdated(EventStatus.FAILED, exception,
                (id, error) -> taskEventOutboxService.markAsFailed(id, error));
    }

    @Test
    void markAsFailed_shouldThrowExceptionWhenEventDoesNotExist() {
        Exception exception = createException(PERMANENT_ERROR);

        assertEventNotFound(id -> taskEventOutboxService.markAsFailed(id, exception));
    }

    private void setOutboxConfiguration() {
        setField(taskEventOutboxService, OUTBOX_BATCH_SIZE_FIELD, OUTBOX_BATCH_SIZE);
        setField(taskEventOutboxService, OUTBOX_PROCESSING_TIMEOUT_FIELD, OUTBOX_PROCESSING_TIMEOUT);
    }

    private TaskEvent createTaskEvent() {
        return new TaskEvent(OUTBOX_TASK_ID, OUTBOX_EVENT_TYPE_CREATED, OUTBOX_TASK_TITLE);
    }

    private TaskEventOutbox createOutboxEvent(Long eventId, Long taskId, String eventType, String title) {
        TaskEventOutbox outboxEvent = new TaskEventOutbox();

        outboxEvent.setId(eventId);
        outboxEvent.setTaskId(taskId);
        outboxEvent.setEventType(eventType);
        outboxEvent.setTitle(title);
        outboxEvent.setStatus(EventStatus.PENDING);
        outboxEvent.setAttempts(OUTBOX_INITIAL_ATTEMPTS);

        return outboxEvent;
    }

    private RuntimeException createException(String message) {
        return new RuntimeException(message);
    }

    private void mockPendingEvents(TaskEventOutbox... events) {
        when(taskEventOutboxRepository.findNextEventsForUpdate(OUTBOX_BATCH_SIZE)).thenReturn(List.of(events));
    }

    private void mockEventExists() {
        when(taskEventOutboxRepository.findById(OUTBOX_EVENT_ID)).thenReturn(Optional.of(event));
    }

    private void assertOutboxEvent(TaskEventOutbox actual) {
        assertEquals(OUTBOX_TASK_ID, actual.getTaskId());
        assertEquals(OUTBOX_EVENT_TYPE_CREATED, actual.getEventType());
        assertEquals(OUTBOX_TASK_TITLE, actual.getTitle());
    }

    private void assertOutboxMessage(OutboxMessage actual, TaskEventOutbox expected) {
        assertEquals(expected.getId(), actual.id());
        assertEquals(expected.getTaskId(), actual.taskId());
        assertEquals(expected.getEventType(), actual.eventType());
        assertEquals(expected.getTitle(), actual.title());
    }

    private void assertClaimedEvent(TaskEventOutbox actual) {
        assertEquals(EventStatus.PROCESSING, actual.getStatus());
        assertNotNull(actual.getLockedAt());
        assertEquals(OUTBOX_INITIAL_ATTEMPTS + 1, actual.getAttempts());
    }

    private void assertEventUnlocked(TaskEventOutbox actual) {
        assertNull(actual.getLockedAt());
        assertNull(actual.getLastError());
    }

    private void assertStatusUpdated(Consumer<Long> action) {
        mockEventExists();

        action.accept(OUTBOX_EVENT_ID);

        assertEquals(EventStatus.PROCESSED, event.getStatus());
        assertEventUnlocked(event);
    }

    private void assertErrorStatusUpdated(EventStatus expectedStatus, Exception exception,
                                          BiConsumer<Long, Exception> action) {
        mockEventExists();

        action.accept(OUTBOX_EVENT_ID, exception);

        assertEquals(expectedStatus, event.getStatus());
        assertEquals(exception.getMessage(), event.getLastError());
        assertNull(event.getLockedAt());
    }

    private void assertEventNotFound(Consumer<Long> action) {
        when(taskEventOutboxRepository.findById(OUTBOX_EVENT_ID)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> action.accept(OUTBOX_EVENT_ID));

        assertEquals(String.format(OUTBOX_EVENT_NOT_FOUND, OUTBOX_EVENT_ID), exception.getMessage());
    }
}
