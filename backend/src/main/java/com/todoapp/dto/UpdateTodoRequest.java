package com.todoapp.dto;

import com.todoapp.model.TodoPriority;
import com.todoapp.model.TodoStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateTodoRequest(
        @NotBlank(message = "Title must not be blank")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        @NotNull(message = "Status must not be null")
        TodoStatus status,

        @NotNull(message = "Priority must not be null")
        TodoPriority priority,

        LocalDate dueDate
) {
}
