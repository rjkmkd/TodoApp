package com.todoapp.service;

import com.todoapp.dto.CreateTodoRequest;
import com.todoapp.dto.UpdateTodoRequest;
import com.todoapp.exception.TodoNotFoundException;
import com.todoapp.model.Todo;
import com.todoapp.model.TodoPriority;
import com.todoapp.model.TodoStatus;
import com.todoapp.repository.TodoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class TodoService {

    private final TodoRepository todoRepository;

    public TodoService(TodoRepository todoRepository) {
        this.todoRepository = todoRepository;
    }

    public List<Todo> getTodos(TodoStatus statusFilter) {
        return todoRepository.findAll().stream()
                .filter(todo -> statusFilter == null || todo.getStatus() == statusFilter)
                .sorted(Comparator.comparing(
                        Todo::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .toList();
    }

    public Todo getTodoById(String id) {
        return todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));
    }

    public Todo createTodo(CreateTodoRequest request) {
        Instant now = Instant.now();
        Todo todo = new Todo(
                UUID.randomUUID().toString(),
                request.title().trim(),
                normalizeDescription(request.description()),
                TodoStatus.CREATED,
                request.priority() != null ? request.priority() : TodoPriority.MEDIUM,
                request.dueDate(),
                now,
                now
        );
        return todoRepository.save(todo);
    }

    public Todo updateTodo(String id, UpdateTodoRequest request) {
        Todo existing = getTodoById(id);
        existing.setTitle(request.title().trim());
        existing.setDescription(normalizeDescription(request.description()));
        existing.setStatus(request.status());
        existing.setPriority(request.priority());
        existing.setDueDate(request.dueDate());
        existing.setUpdatedAt(Instant.now());
        return todoRepository.save(existing);
    }

    public Todo updateStatus(String id, TodoStatus status) {
        Todo existing = getTodoById(id);
        existing.setStatus(status);
        existing.setUpdatedAt(Instant.now());
        return todoRepository.save(existing);
    }

    public void deleteTodo(String id) {
        boolean deleted = todoRepository.deleteById(id);
        if (!deleted) {
            throw new TodoNotFoundException(id);
        }
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
