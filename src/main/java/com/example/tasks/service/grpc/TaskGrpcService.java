package com.example.tasks.service.grpc;

import com.example.tasks.proto.OperationReply;
import com.example.tasks.proto.SearchTasksRequest;
import com.example.tasks.proto.TaskListReply;
import com.example.tasks.proto.TaskReply;

import java.util.List;

public interface TaskGrpcService {

    TaskReply createTask(String title, String description, String executor);

    TaskListReply getAllTasks(Integer page, Integer size, List<String> sort);

    TaskListReply searchTasks(SearchTasksRequest request, Integer page, Integer size, List<String> sort);

    TaskReply getTaskById(long id);

    TaskReply updateTask(long id, String title, String description, String status, String executor);

    TaskReply updateTaskStatus(long id, String status);

    OperationReply deleteTask(long id);
}
