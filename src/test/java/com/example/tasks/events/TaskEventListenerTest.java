package com.example.tasks.events;

import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.TaskEventOutboxService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.example.tasks.util.Constants.Rabbit.CREATED_EVENT;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskEventListenerTest {

    @Mock
    private TaskAuditService taskAuditService;

    @Mock
    private TaskEventOutboxService outboxService;

    @InjectMocks
    private TaskEventListener taskEventListener;

    @Test
    void handle_shouldCreateAuditAndMarkOutboxAsProcessedWhenOutboxIdIsPresent() {
        TaskEvent event = createTaskEvent();

        taskEventListener.handle(event, OUTBOX_EVENT_ID);

        verify(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);
        verify(outboxService).markAsProcessed(OUTBOX_EVENT_ID);
        verifyNoMoreInteractions(taskAuditService, outboxService);
    }

    @Test
    void handle_shouldCreateAuditWithoutMarkingOutboxAsProcessedWhenOutboxIdIsNull() {
        TaskEvent event = createTaskEvent();

        taskEventListener.handle(event, null);

        verify(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);
        verify(outboxService, never()).markAsProcessed(OUTBOX_EVENT_ID);
        verifyNoMoreInteractions(taskAuditService, outboxService);
    }

    @Test
    void handle_shouldNotMarkOutboxAsProcessedWhenAuditCreationFails() {
        TaskEvent event = createTaskEvent();
        RuntimeException exception = new RuntimeException();

        doThrow(exception).when(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);

        assertThrows(RuntimeException.class, () -> taskEventListener.handle(event, OUTBOX_EVENT_ID));

        verify(taskAuditService).create(TASK_ID, CREATED_EVENT, TASK_TITLE);
        verify(outboxService, never()).markAsProcessed(OUTBOX_EVENT_ID);
        verifyNoMoreInteractions(taskAuditService, outboxService);
    }

    private TaskEvent createTaskEvent() {
        return new TaskEvent(TASK_ID, CREATED_EVENT, TASK_TITLE);
    }
}