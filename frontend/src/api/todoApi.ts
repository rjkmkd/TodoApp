import type { CreateTodoPayload, Todo, TodoStatus, UpdateTodoPayload } from '../types/todo';

const API_BASE = '/api/todos';

async function handleResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    let message = `Request failed with status ${response.status}`;
    try {
      const data = await response.json();
      if (data?.fieldErrors) {
        const firstError = Object.values(data.fieldErrors)[0];
        if (typeof firstError === 'string') {
          message = firstError;
        }
      } else if (typeof data?.message === 'string') {
        message = data.message;
      }
    } catch {
      // Ignore JSON parsing errors on non-JSON error responses
    }
    throw new Error(message);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

export const todoApi = {
  async list(status?: TodoStatus): Promise<Todo[]> {
    const url = status ? `${API_BASE}?status=${encodeURIComponent(status)}` : API_BASE;
    const response = await fetch(url);
    return handleResponse<Todo[]>(response);
  },

  async create(payload: CreateTodoPayload): Promise<Todo> {
    const response = await fetch(API_BASE, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    return handleResponse<Todo>(response);
  },

  async update(id: string, payload: UpdateTodoPayload): Promise<Todo> {
    const response = await fetch(`${API_BASE}/${encodeURIComponent(id)}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    return handleResponse<Todo>(response);
  },

  async updateStatus(id: string, status: TodoStatus): Promise<Todo> {
    const response = await fetch(`${API_BASE}/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status }),
    });
    return handleResponse<Todo>(response);
  },

  async remove(id: string): Promise<void> {
    const response = await fetch(`${API_BASE}/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    });
    return handleResponse<void>(response);
  },
};
