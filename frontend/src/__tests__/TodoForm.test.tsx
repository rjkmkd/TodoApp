import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { TodoForm } from '../components/TodoForm';

describe('TodoForm', () => {
  it('submits valid fields and resets form', async () => {
    const user = userEvent.setup();
    const onAdd = vi.fn().mockResolvedValue(undefined);

    render(<TodoForm onAdd={onAdd} />);

    await user.type(screen.getByLabelText(/title/i), 'Build React UI');
    await user.type(screen.getByLabelText(/description/i), 'Add Tailwind and dark mode');
    await user.selectOptions(screen.getByLabelText(/priority/i), 'HIGH');
    await user.type(screen.getByLabelText(/due date/i), '2026-12-31');
    await user.click(screen.getByRole('button', { name: /add todo/i }));

    expect(onAdd).toHaveBeenCalledWith({
      title: 'Build React UI',
      description: 'Add Tailwind and dark mode',
      priority: 'HIGH',
      dueDate: '2026-12-31',
    });

    expect(screen.getByLabelText(/title/i)).toHaveValue('');
    expect(screen.getByLabelText(/description/i)).toHaveValue('');
    expect(screen.getByLabelText(/priority/i)).toHaveValue('MEDIUM');
    expect(screen.getByLabelText(/due date/i)).toHaveValue('');
  });

  it('prevents submission and shows validation error when title is blank', async () => {
    const user = userEvent.setup();
    const onAdd = vi.fn();

    render(<TodoForm onAdd={onAdd} />);

    await user.type(screen.getByLabelText(/title/i), '   ');
    await user.click(screen.getByRole('button', { name: /add todo/i }));

    expect(onAdd).not.toHaveBeenCalled();
    expect(screen.getByRole('alert')).toHaveTextContent(/title is required/i);
  });
});
