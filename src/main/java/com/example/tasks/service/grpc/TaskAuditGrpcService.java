package com.example.tasks.service.grpc;

import com.example.tasks.proto.AuditListReply;
import com.example.tasks.proto.OperationReply;

public interface TaskAuditGrpcService {

    AuditListReply getAllAudits();

    AuditListReply getAuditsByTaskId(long taskId);

    OperationReply deleteAuditsByTaskId(Long taskId);
}
