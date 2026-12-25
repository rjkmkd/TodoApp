package com.todoapp.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.todoapp.model.Todo;
import com.todoapp.model.TodoPriority;
import com.todoapp.model.TodoStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class FileTodoRepositoryTest {

    @TempDir
    Path tempDir;

    private ObjectMapper objectMapper;
    private Path storageFile;
    private FileTodoRepository repository;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        storageFile = tempDir.resolve("nested/todos.json");
        repository = new FileTodoRepository(storageFile.toString(), objectMapper);
    }

    @Test
    void shouldInitializeEmptyJsonFileWhenMissing() {
        assertThat(Files.exists(storageFile)).isTrue();
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void shouldSaveAndReadBackTodo() {
        Instant now = Instant.parse("2026-12-25T10:00:00Z");
        Todo todo = new Todo(
                "todo-1",
                "Write tests",
                "Cover file persistence",
                TodoStatus.CREATED,
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 31),
                now,
                now
        );

        repository.save(todo);

        Optional<Todo> found = repository.findById("todo-1");
        assertThat(found).isPresent();
        assertThat(found.get()).isEqualTo(todo);
        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void shouldUpdateExistingTodoWithSameId() {
        Instant created = Instant.parse("2026-12-25T10:00:00Z");
        Todo original = new Todo(
                "todo-1",
                "Original title",
                "Old description",
                TodoStatus.CREATED,
                TodoPriority.LOW,
                null,
                created,
                created
        );
        repository.save(original);

        Instant updatedAt = Instant.parse("2026-12-25T11:00:00Z");
        Todo updated = new Todo(
                "todo-1",
                "Updated title",
                "New description",
                TodoStatus.IN_PROGRESS,
                TodoPriority.HIGH,
                LocalDate.of(2026, 12, 28),
                created,
                updatedAt
        );
        repository.save(updated);

        List<Todo> all = repository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.getFirst()).isEqualTo(updated);
    }

    @Test
    void shouldDeleteExistingTodoAndReturnFalseForUnknownId() {
        Instant now = Instant.parse("2026-12-25T10:00:00Z");
        repository.save(new Todo(
                "todo-1", "Task 1", null, TodoStatus.CREATED, TodoPriority.MEDIUM, null, now, now
        ));

        assertThat(repository.deleteById("missing-id")).isFalse();
        assertThat(repository.deleteById("todo-1")).isTrue();
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void shouldHandleConcurrentSavesSafely() throws Exception {
        int taskCount = 20;
        try (ExecutorService executor = Executors.newFixedThreadPool(6)) {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < taskCount; i++) {
                int index = i;
                tasks.add(() -> {
                    Instant now = Instant.now();
                    repository.save(new Todo(
                            "todo-" + index,
                            "Task " + index,
                            "Concurrent write",
                            TodoStatus.CREATED,
                            TodoPriority.MEDIUM,
                            null,
                            now,
                            now
                    ));
                    return null;
                });
            }

            List<Future<Void>> futures = executor.invokeAll(tasks);
            for (Future<Void> future : futures) {
                future.get();
            }
        }

        assertThat(repository.findAll()).hasSize(taskCount);
    }
}
