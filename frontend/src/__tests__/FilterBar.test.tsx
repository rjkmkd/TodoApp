import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { FilterBar } from '../components/FilterBar';

describe('FilterBar', () => {
  const counts = {
    ALL: 5,
    CREATED: 2,
    IN_PROGRESS: 1,
    COMPLETED: 2,
  };

  it('renders all status tabs with their counts', () => {
    render(<FilterBar activeFilter="ALL" counts={counts} onChange={vi.fn()} />);

    expect(screen.getByRole('tab', { name: /all 5/i })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: /created 2/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /in progress 1/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /completed 2/i })).toBeInTheDocument();
  });

  it('calls onChange when a filter tab is clicked', async () => {
    const user = userEvent.setup();
    const onChange = vi.fn();

    render(<FilterBar activeFilter="ALL" counts={counts} onChange={onChange} />);

    await user.click(screen.getByRole('tab', { name: /in progress/i }));
    expect(onChange).toHaveBeenCalledWith('IN_PROGRESS');
  });
});
