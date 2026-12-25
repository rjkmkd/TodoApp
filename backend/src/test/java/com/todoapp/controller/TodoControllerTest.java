package com.todoapp.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.todoapp.dto.CreateTodoRequest;
import com.todoapp.dto.UpdateStatusRequest;
import com.todoapp.dto.UpdateTodoRequest;
import com.todoapp.exception.GlobalExceptionHandler;
import com.todoapp.exception.TodoNotFoundException;
import com.todoapp.model.Todo;
import com.todoapp.model.TodoPriority;
import com.todoapp.model.TodoStatus;
import com.todoapp.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TodoController.class)
@Import(GlobalExceptionHandler.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TodoService todoService;

    private Todo sampleTodo(String id, TodoStatus status) {
        Instant now = Instant.parse("2026-12-25T10:00:00Z");
        return new Todo(
                id,
                "Prepare demo",
                "Walk through API and UI",
                status,
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 30),
                now,
                now
        );
    }

    @Test
    void shouldGetAllTodosAndFilterByStatus() throws Exception {
        when(todoService.getTodos(null)).thenReturn(List.of(sampleTodo("1", TodoStatus.CREATED)));
        when(todoService.getTodos(TodoStatus.IN_PROGRESS)).thenReturn(List.of(sampleTodo("2", TodoStatus.IN_PROGRESS)));

        mockMvc.perform(get("/api/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("1"))
                .andExpect(jsonPath("$[0].status").value("CREATED"));

        mockMvc.perform(get("/api/todos").param("status", "IN_PROGRESS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("2"))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));
    }

    @Test
    void shouldCreateTodoWhenValid() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest(
                "Prepare demo",
                "Walk through API and UI",
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 30)
        );
        when(todoService.createTodo(any(CreateTodoRequest.class))).thenReturn(sampleTodo("1", TodoStatus.CREATED));

        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("1"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void shouldReturnBadRequestWhenTitleIsBlank() throws Exception {
        CreateTodoRequest request = new CreateTodoRequest("   ", "desc", TodoPriority.LOW, null);

        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title must not be blank"));
    }

    @Test
    void shouldUpdateTodoAndReturnNotFoundWhenMissing() throws Exception {
        UpdateTodoRequest request = new UpdateTodoRequest(
                "Updated",
                "Updated desc",
                TodoStatus.COMPLETED,
                TodoPriority.MEDIUM,
                LocalDate.of(2026, 12, 31)
        );
        when(todoService.updateTodo(eq("1"), any(UpdateTodoRequest.class)))
                .thenReturn(sampleTodo("1", TodoStatus.COMPLETED));
        when(todoService.updateTodo(eq("missing"), any(UpdateTodoRequest.class)))
                .thenThrow(new TodoNotFoundException("missing"));

        mockMvc.perform(put("/api/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(put("/api/todos/missing")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldPatchTodoStatus() throws Exception {
        UpdateStatusRequest request = new UpdateStatusRequest(TodoStatus.IN_PROGRESS);
        when(todoService.updateStatus("1", TodoStatus.IN_PROGRESS))
                .thenReturn(sampleTodo("1", TodoStatus.IN_PROGRESS));

        mockMvc.perform(patch("/api/todos/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void shouldDeleteTodoAndReturnNotFoundWhenMissing() throws Exception {
        doNothing().when(todoService).deleteTodo("1");
        doThrow(new TodoNotFoundException("missing")).when(todoService).deleteTodo("missing");

        mockMvc.perform(delete("/api/todos/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/todos/missing"))
                .andExpect(status().isNotFound());
    }
}
