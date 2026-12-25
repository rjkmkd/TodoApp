package com.todoapp.service;

import com.todoapp.dto.CreateTodoRequest;
import com.todoapp.dto.UpdateTodoRequest;
import com.todoapp.exception.TodoNotFoundException;
import com.todoapp.model.Todo;
import com.todoapp.model.TodoPriority;
import com.todoapp.model.TodoStatus;
import com.todoapp.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    private TodoService todoService;

    @BeforeEach
    void setUp() {
        todoService = new TodoService(todoRepository);
    }

    @Test
    void shouldCreateTodoWithDefaultsAndTrimmedFields() {
        when(todoRepository.save(any(Todo.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateTodoRequest request = new CreateTodoRequest(
                "  Build API  ",
                "   ",
                null,
                LocalDate.of(2026, 12, 30)
        );

        Todo created = todoService.createTodo(request);

        assertThat(created.getId()).isNotBlank();
        assertThat(created.getTitle()).isEqualTo("Build API");
        assertThat(created.getDescription()).isNull();
        assertThat(created.getStatus()).isEqualTo(TodoStatus.CREATED);
        assertThat(created.getPriority()).isEqualTo(TodoPriority.MEDIUM);
        assertThat(created.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 30));
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getUpdatedAt()).isEqualTo(created.getCreatedAt());
        verify(todoRepository).save(created);
    }

    @Test
    void shouldReturnTodosSortedByCreatedAtDescAndFilterByStatus() {
        Instant older = Instant.parse("2026-12-25T08:00:00Z");
        Instant newer = Instant.parse("2026-12-25T10:00:00Z");

        Todo t1 = new Todo("1", "Older", null, TodoStatus.CREATED, TodoPriority.LOW, null, older, older);
        Todo t2 = new Todo("2", "Newer", null, TodoStatus.IN_PROGRESS, TodoPriority.HIGH, null, newer, newer);

        when(todoRepository.findAll()).thenReturn(List.of(t1, t2));

        List<Todo> all = todoService.getTodos(null);
        assertThat(all).extracting(Todo::getId).containsExactly("2", "1");

        List<Todo> inProgress = todoService.getTodos(TodoStatus.IN_PROGRESS);
        assertThat(inProgress).extracting(Todo::getId).containsExactly("2");
    }

    @Test
    void shouldThrowNotFoundWhenGettingUnknownId() {
        when(todoRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.getTodoById("unknown"))
                .isInstanceOf(TodoNotFoundException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void shouldUpdateTodoFieldsAndPreserveCreatedAt() {
        Instant createdAt = Instant.parse("2026-12-25T08:00:00Z");
        Todo existing = new Todo(
                "todo-1", "Old", "Old desc", TodoStatus.CREATED, TodoPriority.LOW, null, createdAt, createdAt
        );
        when(todoRepository.findById("todo-1")).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTodoRequest request = new UpdateTodoRequest(
                "  New Title  ",
                "  Updated desc  ",
                TodoStatus.COMPLETED,
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 29)
        );

        Todo updated = todoService.updateTodo("todo-1", request);

        assertThat(updated.getTitle()).isEqualTo("New Title");
        assertThat(updated.getDescription()).isEqualTo("Updated desc");
        assertThat(updated.getStatus()).isEqualTo(TodoStatus.COMPLETED);
        assertThat(updated.getPriority()).isEqualTo(TodoPriority.HIGH);
        assertThat(updated.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 29));
        assertThat(updated.getCreatedAt()).isEqualTo(createdAt);
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(createdAt);
    }

    @Test
    void shouldUpdateStatusOnly() {
        Instant createdAt = Instant.parse("2026-12-25T08:00:00Z");
        Todo existing = new Todo(
                "todo-1", "Task", "Desc", TodoStatus.CREATED, TodoPriority.MEDIUM, null, createdAt, createdAt
        );
        when(todoRepository.findById("todo-1")).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenAnswer(inv -> inv.getArgument(0));

        Todo updated = todoService.updateStatus("todo-1", TodoStatus.IN_PROGRESS);

        assertThat(updated.getStatus()).isEqualTo(TodoStatus.IN_PROGRESS);
        assertThat(updated.getTitle()).isEqualTo("Task");
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(createdAt);
    }

    @Test
    void shouldDeleteExistingTodoAndThrowWhenMissing() {
        when(todoRepository.deleteById("todo-1")).thenReturn(true);
        when(todoRepository.deleteById("missing")).thenReturn(false);

        todoService.deleteTodo("todo-1");
        verify(todoRepository).deleteById("todo-1");

        assertThatThrownBy(() -> todoService.deleteTodo("missing"))
                .isInstanceOf(TodoNotFoundException.class);
    }
}
