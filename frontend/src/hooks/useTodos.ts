import { useCallback, useEffect, useState } from 'react';
import { todoApi } from '../api/todoApi';
import type { CreateTodoPayload, Todo, TodoStatus, UpdateTodoPayload } from '../types/todo';

export function useTodos() {
  const [todos, setTodos] = useState<Todo[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const loadTodos = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await todoApi.list();
      setTodos(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load todos');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadTodos();
  }, [loadTodos]);

  const addTodo = useCallback(async (payload: CreateTodoPayload) => {
    setError(null);
    const created = await todoApi.create(payload);
    setTodos((prev) => [created, ...prev]);
    return created;
  }, []);

  const updateTodo = useCallback(async (id: string, payload: UpdateTodoPayload) => {
    setError(null);
    const updated = await todoApi.update(id, payload);
    setTodos((prev) => prev.map((todo) => (todo.id === id ? updated : todo)));
    return updated;
  }, []);

  const changeStatus = useCallback(async (id: string, status: TodoStatus) => {
    setError(null);
    const updated = await todoApi.updateStatus(id, status);
    setTodos((prev) => prev.map((todo) => (todo.id === id ? updated : todo)));
    return updated;
  }, []);

  const deleteTodo = useCallback(async (id: string) => {
    setError(null);
    await todoApi.remove(id);
    setTodos((prev) => prev.filter((todo) => todo.id !== id));
  }, []);

  return {
    todos,
    loading,
    error,
    reload: loadTodos,
    addTodo,
    updateTodo,
    changeStatus,
    deleteTodo,
  };
}
