package com.example.tasks.events;

import com.example.tasks.service.TaskEventOutboxService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.example.tasks.util.Constants.Rabbit.CREATED_EVENT;
import static com.example.tasks.util.Constants.Test.TASK_ID;
import static com.example.tasks.util.Constants.Test.TASK_TITLE;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskEventPublisherTest {

    @Mock
    private TaskEventOutboxService outboxService;

    @InjectMocks
    private TaskEventPublisher taskEventPublisher;

    @Test
    void publish_shouldSaveEventToOutbox() {
        TaskEvent event = createTaskEvent();

        taskEventPublisher.publish(event);

        verify(outboxService).save(event);
        verifyNoMoreInteractions(outboxService);
    }

    @Test
    void publish_shouldPropagateExceptionWhenSavingEventFails() {
        TaskEvent event = createTaskEvent();
        RuntimeException exception = new RuntimeException();

        doThrow(exception).when(outboxService).save(event);

        assertThrows(RuntimeException.class, () -> taskEventPublisher.publish(event));

        verify(outboxService).save(event);
        verifyNoMoreInteractions(outboxService);
    }

    private TaskEvent createTaskEvent() {
        return new TaskEvent(TASK_ID, CREATED_EVENT, TASK_TITLE);
    }
}