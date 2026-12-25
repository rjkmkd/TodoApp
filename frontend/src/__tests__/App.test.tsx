import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import { todoApi } from '../api/todoApi';
import type { Todo } from '../types/todo';

vi.mock('../api/todoApi', () => ({
  todoApi: {
    list: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    updateStatus: vi.fn(),
    remove: vi.fn(),
  },
}));

const mockTodos: Todo[] = [
  {
    id: '1',
    title: 'Design database-free storage',
    description: 'Use todos.json',
    status: 'CREATED',
    priority: 'HIGH',
    dueDate: '2026-12-28',
    createdAt: '2026-12-25T10:00:00Z',
    updatedAt: '2026-12-25T10:00:00Z',
  },
  {
    id: '2',
    title: 'Implement React UI',
    description: null,
    status: 'IN_PROGRESS',
    priority: 'MEDIUM',
    dueDate: '2026-12-29',
    createdAt: '2026-12-25T11:00:00Z',
    updatedAt: '2026-12-25T11:00:00Z',
  },
  {
    id: '3',
    title: 'Write design doc',
    description: 'FR, NFR, HLD, LLD',
    status: 'COMPLETED',
    priority: 'LOW',
    dueDate: null,
    createdAt: '2026-12-25T09:00:00Z',
    updatedAt: '2026-12-25T09:30:00Z',
  },
];

describe('App', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    window.localStorage.clear();
    document.documentElement.classList.remove('dark');
    vi.mocked(todoApi.list).mockResolvedValue(mockTodos);
  });

  it('loads todos and filters by Created, In Progress, and Completed', async () => {
    const user = userEvent.setup();
    render(<App />);

    expect(await screen.findByText('Design database-free storage')).toBeInTheDocument();
    expect(screen.getByText('Implement React UI')).toBeInTheDocument();
    expect(screen.getByText('Write design doc')).toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: /created 1/i }));
    expect(screen.getByText('Design database-free storage')).toBeInTheDocument();
    expect(screen.queryByText('Implement React UI')).not.toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: /in progress 1/i }));
    expect(screen.getByText('Implement React UI')).toBeInTheDocument();
    expect(screen.queryByText('Design database-free storage')).not.toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: /completed 1/i }));
    expect(screen.getByText('Write design doc')).toBeInTheDocument();
    expect(screen.queryByText('Implement React UI')).not.toBeInTheDocument();
  });

  it('toggles dark mode class and persists preference in localStorage', async () => {
    const user = userEvent.setup();
    render(<App />);

    await screen.findByText('Design database-free storage');

    const toggleButton = screen.getByRole('button', { name: /switch to dark mode/i });
    await user.click(toggleButton);

    expect(document.documentElement.classList.contains('dark')).toBe(true);
    expect(window.localStorage.getItem('theme')).toBe('dark');

    await user.click(screen.getByRole('button', { name: /switch to light mode/i }));
    expect(document.documentElement.classList.contains('dark')).toBe(false);
    expect(window.localStorage.getItem('theme')).toBe('light');
  });
});
