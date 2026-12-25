package com.todoapp.repository;

import com.todoapp.model.Todo;

import java.util.List;
import java.util.Optional;

public interface TodoRepository {

    List<Todo> findAll();

    Optional<Todo> findById(String id);

    Todo save(Todo todo);

    boolean deleteById(String id);
}
