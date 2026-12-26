package com.example.tasks.controller.rest;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.service.TaskAuditService;
import com.example.tasks.swagger.specs.TaskAuditApiSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.example.tasks.util.Constants.Rest.API_AUDITS;
import static com.example.tasks.util.Constants.Rest.AUDITS_BY_TASK_ID;

@RestController
@RequestMapping(API_AUDITS)
@RequiredArgsConstructor
public class TaskAuditRestController implements TaskAuditApiSpec {

    private final TaskAuditService auditService;

    @GetMapping
    public ResponseEntity<List<TaskAuditResponseDto>> getAllAudits() {
        return ResponseEntity.ok(auditService.getAll());
    }

    @GetMapping(AUDITS_BY_TASK_ID)
    public ResponseEntity<List<TaskAuditResponseDto>> getAuditsByTaskId(@PathVariable Long taskId) {
        return ResponseEntity.ok(auditService.getByTaskId(taskId));
    }

    @DeleteMapping(AUDITS_BY_TASK_ID)
    public ResponseEntity<Boolean> deleteAuditsByTaskId(@PathVariable Long taskId) {
        return ResponseEntity.ok(auditService.deleteByTaskId(taskId));
    }
}
