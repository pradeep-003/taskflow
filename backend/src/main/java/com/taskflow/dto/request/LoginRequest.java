package com.taskflow.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Account credentials")
public record LoginRequest(
        @NotBlank(message = "Email is required") @Email(message = "Email must be valid") @Size(max = 254) String email,
        @NotBlank(message = "Password is required") @Size(max = 64) String password
) { }
