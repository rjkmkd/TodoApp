package com.todoapp.dto;

import com.todoapp.model.TodoStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull(message = "Status must not be null")
        TodoStatus status
) {
}
