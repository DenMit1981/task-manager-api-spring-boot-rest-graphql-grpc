package com.example.tasks.controller.graphql;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.service.TaskAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class TaskAuditGraphQLController {

    private final TaskAuditService auditService;

    @QueryMapping
    public List<TaskAuditResponseDto> getAllAudits() {
        return auditService.getAll();
    }

    @QueryMapping
    public List<TaskAuditResponseDto> getAuditsByTaskId(@Argument Long taskId) {
        return auditService.getByTaskId(taskId);
    }

    @MutationMapping
    public boolean deleteAuditsByTaskId(@Argument Long taskId) {
        return auditService.deleteByTaskId(taskId);
    }
}