package com.example.tasks.service.grpc.impl;

import com.example.tasks.dto.response.TaskAuditResponseDto;
import com.example.tasks.proto.AuditListReply;
import com.example.tasks.proto.AuditReply;
import com.example.tasks.proto.OperationReply;
import com.example.tasks.service.TaskAuditService;
import com.example.tasks.service.grpc.TaskAuditGrpcService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.example.tasks.util.Constants.Grpc.AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY;
import static com.example.tasks.util.Constants.Grpc.DEFAULT_TASK_ID;
import static com.example.tasks.util.Constants.Mapper.EMPTY_STRING;

@Service
@RequiredArgsConstructor
public class TaskAuditGrpcServiceImpl implements TaskAuditGrpcService {

    private final TaskAuditService auditService;

    @Override
    public AuditListReply getAllAudits() {
        return toAuditListReply(auditService.getAll());
    }

    @Override
    public AuditListReply getAuditsByTaskId(long taskId) {
        return toAuditListReply(auditService.getByTaskId(taskId));
    }

    @Override
    public OperationReply deleteAuditsByTaskId(Long taskId) {
        auditService.deleteByTaskId(taskId);

        return OperationReply.newBuilder()
                .setSuccess(true)
                .setMessage(String.format(AUDITS_BY_TASK_ID_DELETED_SUCCESSFULLY, taskId))
                .build();
    }

    private AuditListReply toAuditListReply(List<TaskAuditResponseDto> audits) {
        AuditListReply.Builder reply = AuditListReply.newBuilder();

        for (TaskAuditResponseDto audit : audits) {
            reply.addAudits(toReply(audit));
        }

        return reply.build();
    }

    private AuditReply toReply(TaskAuditResponseDto audit) {
        return AuditReply.newBuilder()
                .setTaskId(Objects.isNull(audit.taskId()) ? DEFAULT_TASK_ID : audit.taskId())
                .setAction(nullToEmpty(audit.action()))
                .setDetails(nullToEmpty(audit.details()))
                .setOccurredAt(nullToEmpty(audit.occurredAt()))
                .build();
    }

    private String nullToEmpty(String value) {
        return Objects.isNull(value) ? EMPTY_STRING : value;
    }
}