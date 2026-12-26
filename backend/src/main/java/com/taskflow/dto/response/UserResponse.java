package com.taskflow.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Public account details")
public record UserResponse(Long id, String name, String email) { }
