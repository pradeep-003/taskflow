package com.taskflow.dto.request;

import com.taskflow.enums.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "A task status change")
public record UpdateTaskStatusRequest(@NotNull(message = "Status is required") TaskStatus status) { }
