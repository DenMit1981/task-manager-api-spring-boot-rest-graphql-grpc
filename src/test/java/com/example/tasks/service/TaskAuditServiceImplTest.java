package com.example.tasks.service;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.entity.TaskAudit;
import com.example.tasks.exceptions.AuditNotFoundException;
import com.example.tasks.exceptions.TaskAccessDeniedException;
import com.example.tasks.mapper.TaskAuditMapper;
import com.example.tasks.repository.TaskAuditRepository;
import com.example.tasks.service.impl.TaskAuditServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.example.tasks.util.Constants.Errors.ACCESS_DENIED;
import static com.example.tasks.util.Constants.Test.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskAuditServiceImplTest {

    @Mock
    private TaskAuditRepository taskAuditRepository;

    @Mock
    private TaskAuditMapper taskAuditMapper;

    @Mock
    private TaskService taskService;

    @Mock
    private UserService userService;

    @InjectMocks
    private TaskAuditServiceImpl taskAuditService;

    @Mock
    private TaskAudit taskAudit;

    @Mock
    private TaskAuditResponseDto responseDto;

    @Test
    void create_shouldSaveAuditWhenValidDataIsProvided() {
        taskAuditService.create(TASK_ID, AUDIT_ACTION, AUDIT_DETAILS);

        verify(taskAuditRepository).save(any(TaskAudit.class));
    }

    @Test
    void create_shouldPropagateExceptionWhenRepositoryFails() {
        doThrow(new RuntimeException(DATABASE_ERROR)).when(taskAuditRepository).save(any(TaskAudit.class));

        assertThrows(RuntimeException.class, () -> taskAuditService.create(TASK_ID, AUDIT_ACTION, AUDIT_DETAILS));

        verify(taskAuditRepository).save(any(TaskAudit.class));
    }

    @Test
    void getAll_shouldReturnAuditsWhenAuditsExist() {
        List<TaskAudit> audits = List.of(taskAudit);
        List<TaskAuditResponseDto> expected = List.of(responseDto);

        when(taskAuditRepository.findAll()).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenReturn(expected);

        List<TaskAuditResponseDto> result = taskAuditService.getAll();

        assertEquals(expected, result);

        verify(taskAuditRepository).findAll();
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getAll_shouldReturnEmptyListWhenNoAuditsExist() {
        List<TaskAudit> audits = List.of();

        when(taskAuditRepository.findAll()).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenReturn(List.of());

        List<TaskAuditResponseDto> result = taskAuditService.getAll();

        assertTrue(result.isEmpty());

        verify(taskAuditRepository).findAll();
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getAll_shouldPropagateExceptionWhenRepositoryFails() {
        when(taskAuditRepository.findAll()).thenThrow(new RuntimeException(DATABASE_ERROR));

        assertThrows(RuntimeException.class, () -> taskAuditService.getAll());

        verify(taskAuditRepository).findAll();
        verifyNoInteractions(taskAuditMapper);
    }

    @Test
    void getAll_shouldPropagateExceptionWhenMapperFails() {
        List<TaskAudit> audits = List.of(taskAudit);

        when(taskAuditRepository.findAll()).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenThrow(new RuntimeException(MAPPING_ERROR));

        assertThrows(RuntimeException.class, () -> taskAuditService.getAll());

        verify(taskAuditRepository).findAll();
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getByTaskId_shouldReturnAuditsForAdminWhenAuditsExist() {
        List<TaskAudit> audits = List.of(taskAudit);
        List<TaskAuditResponseDto> expected = List.of(responseDto);

        when(userService.isAdmin()).thenReturn(true);
        when(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(TASK_ID)).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenReturn(expected);

        List<TaskAuditResponseDto> result = taskAuditService.getByTaskId(TASK_ID);

        assertEquals(expected, result);

        verify(userService).isAdmin();
        verify(taskService, never()).checkExecutorAccess(anyLong());
        verify(taskAuditRepository).findByTaskIdOrderByOccurredAtDesc(TASK_ID);
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getByTaskId_shouldReturnAuditsForExecutorWhenAccessIsGranted() {
        List<TaskAudit> audits = List.of(taskAudit);
        List<TaskAuditResponseDto> expected = List.of(responseDto);

        when(userService.isAdmin()).thenReturn(false);
        when(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(TASK_ID)).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenReturn(expected);

        List<TaskAuditResponseDto> result = taskAuditService.getByTaskId(TASK_ID);

        assertEquals(expected, result);

        verify(userService).isAdmin();
        verify(taskService).checkExecutorAccess(TASK_ID);
        verify(taskAuditRepository).findByTaskIdOrderByOccurredAtDesc(TASK_ID);
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getByTaskId_shouldReturnEmptyListWhenNoAuditsExist() {
        List<TaskAudit> audits = List.of();

        when(userService.isAdmin()).thenReturn(true);
        when(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(TASK_ID)).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenReturn(List.of());

        List<TaskAuditResponseDto> result = taskAuditService.getByTaskId(TASK_ID);

        assertTrue(result.isEmpty());

        verify(userService).isAdmin();
        verify(taskAuditRepository).findByTaskIdOrderByOccurredAtDesc(TASK_ID);
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void getByTaskId_shouldPropagateExceptionWhenExecutorHasNoAccess() {
        when(userService.isAdmin()).thenReturn(false);

        doThrow(new TaskAccessDeniedException(ACCESS_DENIED)).when(taskService).checkExecutorAccess(TASK_ID);

        assertThrows(TaskAccessDeniedException.class, () -> taskAuditService.getByTaskId(TASK_ID));

        verify(userService).isAdmin();
        verify(taskService).checkExecutorAccess(TASK_ID);
        verifyNoInteractions(taskAuditRepository, taskAuditMapper);
    }

    @Test
    void getByTaskId_shouldPropagateExceptionWhenRepositoryFails() {
        when(userService.isAdmin()).thenReturn(true);
        when(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(TASK_ID)).
                thenThrow(new RuntimeException(DATABASE_ERROR));

        assertThrows(RuntimeException.class, () -> taskAuditService.getByTaskId(TASK_ID));

        verify(userService).isAdmin();
        verify(taskAuditRepository).findByTaskIdOrderByOccurredAtDesc(TASK_ID);
        verifyNoInteractions(taskAuditMapper);
    }

    @Test
    void getByTaskId_shouldPropagateExceptionWhenMapperFails() {
        List<TaskAudit> audits = List.of(taskAudit);

        when(userService.isAdmin()).thenReturn(true);
        when(taskAuditRepository.findByTaskIdOrderByOccurredAtDesc(TASK_ID)).thenReturn(audits);
        when(taskAuditMapper.toDtos(audits)).thenThrow(new RuntimeException(MAPPING_ERROR));

        assertThrows(RuntimeException.class, () -> taskAuditService.getByTaskId(TASK_ID));

        verify(userService).isAdmin();
        verify(taskAuditRepository).findByTaskIdOrderByOccurredAtDesc(TASK_ID);
        verify(taskAuditMapper).toDtos(audits);
    }

    @Test
    void deleteByTaskId_shouldDeleteAuditsAndReturnTrueWhenAuditsExist() {
        when(taskAuditRepository.existsByTaskId(TASK_ID)).thenReturn(true);

        boolean result = taskAuditService.deleteByTaskId(TASK_ID);

        assertTrue(result);

        verify(taskAuditRepository).existsByTaskId(TASK_ID);
        verify(taskAuditRepository).deleteByTaskId(TASK_ID);
    }

    @Test
    void deleteByTaskId_shouldThrowAuditNotFoundExceptionWhenAuditsDoNotExist() {
        when(taskAuditRepository.existsByTaskId(TASK_ID)).thenReturn(false);

        assertThrows(AuditNotFoundException.class, () -> taskAuditService.deleteByTaskId(TASK_ID));

        verify(taskAuditRepository).existsByTaskId(TASK_ID);
        verify(taskAuditRepository, never()).deleteByTaskId(anyLong());
    }

    @Test
    void deleteByTaskId_shouldPropagateExceptionWhenRepositoryFailsToDeleteAudits() {
        when(taskAuditRepository.existsByTaskId(TASK_ID)).thenReturn(true);

        doThrow(new RuntimeException(DATABASE_ERROR)).when(taskAuditRepository).deleteByTaskId(TASK_ID);

        assertThrows(RuntimeException.class, () -> taskAuditService.deleteByTaskId(TASK_ID));

        verify(taskAuditRepository).existsByTaskId(TASK_ID);
        verify(taskAuditRepository).deleteByTaskId(TASK_ID);
    }
}
