package com.todoapp.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.todoapp.exception.StorageException;
import com.todoapp.model.Todo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Repository
public class FileTodoRepository implements TodoRepository {

    private static final TypeReference<List<Todo>> TODO_LIST_TYPE = new TypeReference<>() {};

    private final Path storagePath;
    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public FileTodoRepository(
            @Value("${todo.storage.file:data/todos.json}") String storageFilePath,
            ObjectMapper objectMapper
    ) {
        this.storagePath = Path.of(storageFilePath).toAbsolutePath().normalize();
        this.objectMapper = objectMapper;
        initializeStorageFile();
    }

    private void initializeStorageFile() {
        lock.writeLock().lock();
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!Files.exists(storagePath) || Files.size(storagePath) == 0) {
                writeTodosInternal(new ArrayList<>());
            }
        } catch (IOException e) {
            throw new StorageException("Failed to initialize todo storage file: " + storagePath, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public List<Todo> findAll() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(readTodosInternal());
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<Todo> findById(String id) {
        lock.readLock().lock();
        try {
            return readTodosInternal().stream()
                    .filter(todo -> todo.getId().equals(id))
                    .findFirst();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Todo save(Todo todo) {
        lock.writeLock().lock();
        try {
            List<Todo> todos = readTodosInternal();
            boolean updated = false;
            for (int i = 0; i < todos.size(); i++) {
                if (todos.get(i).getId().equals(todo.getId())) {
                    todos.set(i, todo);
                    updated = true;
                    break;
                }
            }
            if (!updated) {
                todos.add(todo);
            }
            writeTodosInternal(todos);
            return todo;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public boolean deleteById(String id) {
        lock.writeLock().lock();
        try {
            List<Todo> todos = readTodosInternal();
            boolean removed = todos.removeIf(todo -> todo.getId().equals(id));
            if (removed) {
                writeTodosInternal(todos);
            }
            return removed;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private List<Todo> readTodosInternal() {
        try {
            if (!Files.exists(storagePath) || Files.size(storagePath) == 0) {
                return new ArrayList<>();
            }
            List<Todo> todos = objectMapper.readValue(storagePath.toFile(), TODO_LIST_TYPE);
            return todos != null ? new ArrayList<>(todos) : new ArrayList<>();
        } catch (IOException e) {
            throw new StorageException("Failed to read todos from storage file: " + storagePath, e);
        }
    }

    private void writeTodosInternal(List<Todo> todos) {
        Path tempFile = storagePath.resolveSibling(storagePath.getFileName().toString() + ".tmp");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(tempFile.toFile(), todos);
            try {
                Files.move(
                        tempFile,
                        storagePath,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Best effort cleanup of temporary file
            }
            throw new StorageException("Failed to write todos to storage file: " + storagePath, e);
        }
    }
}
