package com.taskflow.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT authentication result")
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) { }
