import { useMemo, useState } from 'react';
import { EditTodoModal } from './components/EditTodoModal';
import { FilterBar, type StatusCounts } from './components/FilterBar';
import { Header } from './components/Header';
import { TodoForm } from './components/TodoForm';
import { TodoList } from './components/TodoList';
import { useDarkMode } from './hooks/useDarkMode';
import { useTodos } from './hooks/useTodos';
import type { StatusFilter, Todo } from './types/todo';

export default function App() {
  const { isDark, toggleDarkMode } = useDarkMode();
  const { todos, loading, error, reload, addTodo, updateTodo, changeStatus, deleteTodo } =
    useTodos();
  const [activeFilter, setActiveFilter] = useState<StatusFilter>('ALL');
  const [editingTodo, setEditingTodo] = useState<Todo | null>(null);

  const counts = useMemo<StatusCounts>(() => {
    return todos.reduce<StatusCounts>(
      (acc, todo) => {
        acc.ALL += 1;
        acc[todo.status] += 1;
        return acc;
      },
      { ALL: 0, CREATED: 0, IN_PROGRESS: 0, COMPLETED: 0 }
    );
  }, [todos]);

  const filteredTodos = useMemo(() => {
    if (activeFilter === 'ALL') return todos;
    return todos.filter((todo) => todo.status === activeFilter);
  }, [todos, activeFilter]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 transition-colors dark:bg-slate-950 dark:text-slate-100">
      <Header isDark={isDark} onToggleDarkMode={toggleDarkMode} />

      <main className="mx-auto max-w-4xl space-y-6 px-4 py-8 sm:px-6">
        <TodoForm onAdd={addTodo} />

        <section className="space-y-4">
          <FilterBar activeFilter={activeFilter} counts={counts} onChange={setActiveFilter} />
          <TodoList
            todos={filteredTodos}
            loading={loading}
            error={error}
            onRetry={() => void reload()}
            onStatusChange={(id, status) => void changeStatus(id, status)}
            onEdit={setEditingTodo}
            onDelete={(id) => void deleteTodo(id)}
          />
        </section>
      </main>

      {editingTodo && (
        <EditTodoModal
          todo={editingTodo}
          onSave={updateTodo}
          onClose={() => setEditingTodo(null)}
        />
      )}
    </div>
  );
}
