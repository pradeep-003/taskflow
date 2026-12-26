package com.taskflow.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Task counts for the authenticated user")
public record DashboardResponse(long totalTasks, long todoTasks, long inProgressTasks, long completedTasks, long overdueTasks) { }
