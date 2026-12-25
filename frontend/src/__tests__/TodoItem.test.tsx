import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { TodoItem } from '../components/TodoItem';
import type { Todo } from '../types/todo';

const sampleTodo: Todo = {
  id: 'todo-1',
  title: 'Review PR',
  description: 'Check file storage locking',
  status: 'CREATED',
  priority: 'HIGH',
  dueDate: '2026-12-31',
  createdAt: '2026-12-25T10:00:00Z',
  updatedAt: '2026-12-25T10:00:00Z',
};

describe('TodoItem', () => {
  it('renders todo details and badges', () => {
    render(
      <ul>
        <TodoItem
          todo={sampleTodo}
          onStatusChange={vi.fn()}
          onEdit={vi.fn()}
          onDelete={vi.fn()}
        />
      </ul>
    );

    expect(screen.getByText('Review PR')).toBeInTheDocument();
    expect(screen.getByText('Check file storage locking')).toBeInTheDocument();
    expect(screen.getByText('HIGH')).toBeInTheDocument();
    expect(screen.getByText(/due: 2026-12-31/i)).toBeInTheDocument();
  });

  it('triggers status change, edit, and delete callbacks', async () => {
    const user = userEvent.setup();
    const onStatusChange = vi.fn();
    const onEdit = vi.fn();
    const onDelete = vi.fn();

    render(
      <ul>
        <TodoItem
          todo={sampleTodo}
          onStatusChange={onStatusChange}
          onEdit={onEdit}
          onDelete={onDelete}
        />
      </ul>
    );

    await user.selectOptions(screen.getByLabelText(/change status for review pr/i), 'IN_PROGRESS');
    expect(onStatusChange).toHaveBeenCalledWith('todo-1', 'IN_PROGRESS');

    await user.click(screen.getByRole('button', { name: /edit/i }));
    expect(onEdit).toHaveBeenCalledWith(sampleTodo);

    await user.click(screen.getByRole('button', { name: /delete/i }));
    expect(onDelete).toHaveBeenCalledWith('todo-1');
  });
});
