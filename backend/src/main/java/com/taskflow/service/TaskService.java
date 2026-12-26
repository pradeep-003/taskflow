package com.taskflow.service;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.request.UpdateTaskStatusRequest;
import com.taskflow.dto.response.PageResponse;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.enums.TaskPriority;
import com.taskflow.enums.TaskStatus;

public interface TaskService {
    TaskResponse create(String email, CreateTaskRequest request);
    PageResponse<TaskResponse> getAll(String email, String search, TaskStatus status, TaskPriority priority,
                                      int page, int size, String sortBy, String sortDirection);
    TaskResponse getById(String email, Long taskId);
    TaskResponse update(String email, Long taskId, UpdateTaskRequest request);
    TaskResponse updateStatus(String email, Long taskId, UpdateTaskStatusRequest request);
    void delete(String email, Long taskId);
}
