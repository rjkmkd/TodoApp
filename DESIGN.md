# TODO Application — Software Design Document

## 1. Overview

This document defines the **Functional Requirements**, **Non-Functional Requirements**, **High-Level Design (HLD)**, **Low-Level Design (LLD)**, and **Unit Testing Strategy** for the **TODO Application**.

- **Backend:** Java + Spring Boot (Maven), REST API, JSON file-based persistence (no database connection).
- **Frontend:** React + TypeScript + Vite + Tailwind CSS.
- **Persistence:** Local JSON file (`data/todos.json`) with thread-safe locking and atomic file writes.

---

## 2. Functional Requirements (FR)

| ID | Requirement | Description |
| :--- | :--- | :--- |
| **FR-01** | Create Todo | Users can create a new todo with a required `title`, optional `description`, `priority` (`LOW`, `MEDIUM`, `HIGH`; default `MEDIUM`), `status` (default `CREATED`), and optional `dueDate` (`YYYY-MM-DD`). |
| **FR-02** | View Todos | Users can view all todos in a structured list showing title, description, status badge, priority badge, due date, and overdue indicator (when `dueDate < today` and status is not `COMPLETED`). |
| **FR-03** | Update Todo | Users can edit an existing todo's `title`, `description`, `priority`, `dueDate`, and `status`. |
| **FR-04** | Status Transition | Users can quickly change a todo's status between `CREATED`, `IN_PROGRESS`, and `COMPLETED`. |
| **FR-05** | Delete Todo | Users can delete an existing todo permanently. |
| **FR-06** | Filter by Status | Users can filter the todo list by **All**, **Created**, **In Progress**, and **Completed**, with live item counts per status. |
| **FR-07** | Dark Mode Toggle | Users can toggle between Light and Dark themes via a dedicated button; the preference is persisted in `localStorage` and respects system preference on first visit. |
| **FR-08** | File-Based Persistence | All create, update, and delete operations are immediately persisted to a local JSON file (`todos.json`) and reloaded across application restarts without any database. |
| **FR-09** | Input Validation | Backend and frontend validate required fields (`title` non-blank, max length constraints, valid enum values, valid ISO date format) and return clear error messages on invalid input. |

---

## 3. Non-Functional Requirements (NFR)

| ID | Category | Requirement |
| :--- | :--- | :--- |
| **NFR-01** | Data Integrity & Atomicity | File writes must use an atomic write-to-temp-then-replace strategy (`todos.json.tmp` → `todos.json`) so a mid-write failure never corrupts stored data. |
| **NFR-02** | Concurrency / Thread Safety | Concurrent HTTP requests accessing the JSON file must be synchronized via `ReentrantReadWriteLock` (multiple concurrent readers, exclusive writer). |
| **NFR-03** | Zero External Dependencies | No database server, embedded DB (e.g., H2), or external storage service is required. The storage directory and empty JSON file (`[]`) are auto-created on startup if missing. |
| **NFR-04** | Configurability | Storage file path, server port, and allowed CORS origins are externalized in `application.properties`. |
| **NFR-05** | Performance | Local CRUD API responses should complete in < 50 ms for typical personal workloads (up to ~1,000 todos). |
| **NFR-06** | Usability & Responsiveness | The React UI must be responsive across desktop and mobile viewports, accessible (keyboard navigation, semantic HTML, ARIA labels), and provide clear loading/error/empty states. |
| **NFR-07** | Maintainability & Clean Architecture | Strict separation of concerns: Controller → Service → Repository on the backend; API Client → Hooks/State → Presentational Components on the frontend. |
| **NFR-08** | Testability | Both backend and frontend must include automated unit tests (JUnit 5 + Mockito + MockMvc for backend; Vitest + React Testing Library for frontend) covering core business logic, edge cases, and UI interactions. |

---

## 4. High-Level Design (HLD)

### 4.1 System Architecture

```mermaid
flowchart LR
    User["User (Browser)"]
    FE["React + TypeScript + Tailwind UI\n(Vite Dev Server :5173)"]
    API["Spring Boot REST API\n(Embedded Tomcat :8080)"]
    SVC["TodoService\n(Business Logic & Validation)"]
    REPO["FileTodoRepository\n(ReadWriteLock + Atomic Write)"]
    FS["Local File System\n(data/todos.json)"]

    User --> FE
    FE -->|"HTTP / JSON (/api/todos)"| API
    API --> SVC
    SVC --> REPO
    REPO -->|"Read / Atomic Write"| FS
```

### 4.2 Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Frontend Framework** | React 18+ with TypeScript (Vite) |
| **Styling** | Tailwind CSS (class-based `dark` mode) |
| **Frontend Testing** | Vitest + React Testing Library + `@testing-library/user-event` |
| **Backend Framework** | Spring Boot 3.x (Java 17+), Maven |
| **Serialization** | Jackson (`ObjectMapper` + `JavaTimeModule`) |
| **Validation** | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| **Backend Testing** | JUnit 5 + Mockito + Spring `MockMvc` (`@WebMvcTest`) |

### 4.3 Request Lifecycle (Create Todo Example)

```mermaid
sequenceDiagram
    participant U as User
    participant FE as React App
    participant C as TodoController
    participant S as TodoService
    participant R as FileTodoRepository
    participant F as todos.json

    U->>FE: Submit new todo form
    FE->>C: POST /api/todos (JSON body)
    C->>C: Validate CreateTodoRequest
    C->>S: createTodo(request)
    S->>S: Generate UUID, set status=CREATED, timestamps
    S->>R: save(todo)
    R->>R: Acquire writeLock
    R->>F: Read existing list, append todo
    R->>F: Write todos.json.tmp -> Atomic move to todos.json
    R->>R: Release writeLock
    R-->>S: Saved Todo
    S-->>C: TodoResponse
    C-->>FE: 201 Created (Todo JSON)
    FE-->>U: Update list & counts
```

### 4.4 Directory Structure

```text
TODO APP/
├── DESIGN.md
├── backend/
│   ├── pom.xml
│   ├── data/
│   │   └── todos.json                 # Auto-created at runtime
│   └── src/
│       ├── main/
│       │   ├── java/com/todoapp/
│       │   │   ├── TodoApplication.java
│       │   │   ├── config/
│       │   │   │   └── CorsConfig.java
│       │   │   ├── controller/
│       │   │   │   └── TodoController.java
│       │   │   ├── dto/
│       │   │   │   ├── CreateTodoRequest.java
│       │   │   │   ├── UpdateTodoRequest.java
│       │   │   │   ├── UpdateStatusRequest.java
│       │   │   │   └── ErrorResponse.java
│       │   │   ├── exception/
│       │   │   │   ├── TodoNotFoundException.java
│       │   │   │   ├── StorageException.java
│       │   │   │   └── GlobalExceptionHandler.java
│       │   │   ├── model/
│       │   │   │   ├── Todo.java
│       │   │   │   ├── TodoStatus.java
│       │   │   │   └── TodoPriority.java
│       │   │   ├── repository/
│       │   │   │   ├── TodoRepository.java
│       │   │   │   └── FileTodoRepository.java
│       │   │   └── service/
│       │   │       └── TodoService.java
│       │   └── resources/
│       │       └── application.properties
│       └── test/
│           └── java/com/todoapp/
│               ├── repository/FileTodoRepositoryTest.java
│               ├── service/TodoServiceTest.java
│               └── controller/TodoControllerTest.java
└── frontend/
    ├── package.json
    ├── vite.config.ts
    ├── tsconfig.json
    ├── tailwind.config.js
    └── src/
        ├── main.tsx
        ├── App.tsx
        ├── index.css
        ├── types/
        │   └── todo.ts
        ├── api/
        │   └── todoApi.ts
        ├── hooks/
        │   ├── useTodos.ts
        │   └── useDarkMode.ts
        ├── components/
        │   ├── Header.tsx
        │   ├── TodoForm.tsx
        │   ├── FilterBar.tsx
        │   ├── TodoList.tsx
        │   ├── TodoItem.tsx
        │   └── EditTodoModal.tsx
        └── __tests__/
            ├── App.test.tsx
            ├── TodoForm.test.tsx
            ├── FilterBar.test.tsx
            └── TodoItem.test.tsx
```

---

## 5. Low-Level Design (LLD)

### 5.1 Backend Domain Models & Enums

```mermaid
classDiagram
    class Todo {
        +String id
        +String title
        +String description
        +TodoStatus status
        +TodoPriority priority
        +LocalDate dueDate
        +Instant createdAt
        +Instant updatedAt
    }

    class TodoStatus {
        <<enumeration>>
        CREATED
        IN_PROGRESS
        COMPLETED
    }

    class TodoPriority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
    }

    Todo --> TodoStatus
    Todo --> TodoPriority
```

**JSON Representation (`todos.json`):**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Finish Spring Boot API",
    "description": "Implement file-based repository and unit tests",
    "status": "IN_PROGRESS",
    "priority": "HIGH",
    "dueDate": "2026-12-30",
    "createdAt": "2026-12-25T09:30:00Z",
    "updatedAt": "2026-12-25T10:15:00Z"
  }
]
```

### 5.2 REST API Contract

Base path: `/api/todos`

| Method | Endpoint | Query / Body | Success Response | Error Responses |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/todos` | Optional `?status=CREATED\|IN_PROGRESS\|COMPLETED` | `200 OK` — `Todo[]` (sorted by `createdAt` desc) | `400 Bad Request` (invalid status enum) |
| `GET` | `/api/todos/{id}` | — | `200 OK` — `Todo` | `404 Not Found` |
| `POST` | `/api/todos` | `CreateTodoRequest` | `201 Created` — `Todo` | `400 Bad Request` (validation errors) |
| `PUT` | `/api/todos/{id}` | `UpdateTodoRequest` | `200 OK` — `Todo` | `400 Bad Request`, `404 Not Found` |
| `PATCH` | `/api/todos/{id}/status` | `UpdateStatusRequest` | `200 OK` — `Todo` | `400 Bad Request`, `404 Not Found` |
| `DELETE` | `/api/todos/{id}` | — | `204 No Content` | `404 Not Found` |

#### Request DTOs & Validation Rules

- **`CreateTodoRequest`**:
  - `title`: `@NotBlank`, `@Size(max = 200)`
  - `description`: optional, `@Size(max = 1000)`
  - `priority`: optional (`LOW | MEDIUM | HIGH`), defaults to `MEDIUM` if omitted
  - `dueDate`: optional (`LocalDate`, format `YYYY-MM-DD`)
- **`UpdateTodoRequest`**:
  - `title`: `@NotBlank`, `@Size(max = 200)`
  - `description`: optional, `@Size(max = 1000)`
  - `status`: `@NotNull` (`CREATED | IN_PROGRESS | COMPLETED`)
  - `priority`: `@NotNull` (`LOW | MEDIUM | HIGH`)
  - `dueDate`: optional (`LocalDate`)
- **`UpdateStatusRequest`**:
  - `status`: `@NotNull` (`CREATED | IN_PROGRESS | COMPLETED`)
- **`ErrorResponse`**:
  ```json
  {
    "timestamp": "2026-12-25T09:30:00Z",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
    "fieldErrors": {
      "title": "Title must not be blank"
    }
  }
  ```

### 5.3 File-Based Repository (`FileTodoRepository`)

- Implements `TodoRepository` interface:
  - `List<Todo> findAll()`
  - `Optional<Todo> findById(String id)`
  - `Todo save(Todo todo)` (insert if ID not present, update if ID exists)
  - `boolean deleteById(String id)`
- **Startup Initialization (`@PostConstruct` or constructor):**
  - Resolves `Path storagePath` from `todo.storage.file` property (default `data/todos.json`).
  - Creates parent directories (`Files.createDirectories`) if they do not exist.
  - If the file does not exist or is empty, initializes it with `[]`.
- **Concurrency:**
  - Uses `private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();`.
  - Read operations (`findAll`, `findById`) acquire `lock.readLock()`.
  - Write operations (`save`, `deleteById`) acquire `lock.writeLock()`.
- **Atomic Persistence:**
  1. Serialize the updated `List<Todo>` with pretty-printing to a sibling temp file (`todos.json.tmp`).
  2. Move temp file to target path via `Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)` (with fallback to `REPLACE_EXISTING` if the filesystem does not support `ATOMIC_MOVE`).
  3. Wrap `IOException` into a custom unchecked `StorageException` (mapped to `500 Internal Server Error` in `GlobalExceptionHandler`).

### 5.4 Backend Configuration (`application.properties`)

```properties
server.port=8080
todo.storage.file=data/todos.json
todo.cors.allowed-origins=http://localhost:5173
```

### 5.5 Frontend Component & State Design

```mermaid
flowchart TD
    App["App.tsx\n(Coordinates useTodos + useDarkMode + activeFilter)"]
    Header["Header.tsx\n(Title + Dark Mode Toggle Button)"]
    Form["TodoForm.tsx\n(Create Todo: title, description, priority, dueDate)"]
    Filter["FilterBar.tsx\n(All / Created / In Progress / Completed + Counts)"]
    List["TodoList.tsx\n(Loading, Error, Empty states + renders items)"]
    Item["TodoItem.tsx\n(Badges, Status selector, Edit & Delete actions)"]
    Modal["EditTodoModal.tsx\n(Edit existing todo fields)"]

    App --> Header
    App --> Form
    App --> Filter
    App --> List
    List --> Item
    App --> Modal
```

#### Key Frontend Types (`src/types/todo.ts`)
```ts
export type TodoStatus = 'CREATED' | 'IN_PROGRESS' | 'COMPLETED';
export type TodoPriority = 'LOW' | 'MEDIUM' | 'HIGH';
export type StatusFilter = 'ALL' | TodoStatus;

export interface Todo {
  id: string;
  title: string;
  description: string | null;
  status: TodoStatus;
  priority: TodoPriority;
  dueDate: string | null; // YYYY-MM-DD
  createdAt: string;
  updatedAt: string;
}
```

#### Hooks
- **`useTodos()`**: Manages `todos`, `loading`, `error`, and CRUD actions (`addTodo`, `updateTodo`, `changeStatus`, `deleteTodo`) via `todoApi.ts`.
- **`useDarkMode()`**: Reads initial preference from `localStorage.getItem('theme')` or `window.matchMedia('(prefers-color-scheme: dark)')`, toggles the `dark` class on `document.documentElement`, and persists updates to `localStorage`.

#### Vite Dev Proxy (`vite.config.ts`)
- Proxies `/api` requests to `http://localhost:8080` during local development, while Spring Boot also permits `http://localhost:5173` via CORS.

---

## 6. Unit Testing Strategy & Test Cases

### 6.1 Backend Unit Tests (JUnit 5 + Mockito + MockMvc)

1. **`FileTodoRepositoryTest`** (uses JUnit `@TempDir` for isolated temp files — never touches real `data/todos.json`):
   - Initializes an empty JSON file automatically when the file does not exist.
   - `save()` persists a new todo and `findAll()` / `findById()` read it back accurately across calls.
   - `save()` updates an existing todo when called with an existing ID.
   - `deleteById()` removes the matching todo and returns `true`; returns `false` for unknown ID.
   - Handles concurrent read/write operations safely without corrupting the JSON file.
2. **`TodoServiceTest`** (mocks `TodoRepository` with Mockito):
   - `createTodo()` assigns a UUID, defaults status to `CREATED`, defaults priority to `MEDIUM` when null, and sets `createdAt`/`updatedAt`.
   - `getTodos(null)` returns all todos; `getTodos(status)` filters by the requested status.
   - `getTodoById()` throws `TodoNotFoundException` when ID does not exist.
   - `updateTodo()` updates fields and refreshes `updatedAt` while preserving `createdAt`.
   - `updateStatus()` changes only `status` and refreshes `updatedAt`; throws `TodoNotFoundException` if missing.
   - `deleteTodo()` deletes existing todo; throws `TodoNotFoundException` if missing.
3. **`TodoControllerTest`** (`@WebMvcTest(TodoController.class)` + `MockMvc`, mocking `TodoService`):
   - `GET /api/todos` returns `200 OK` with JSON array; supports `?status=IN_PROGRESS`.
   - `POST /api/todos` with valid payload returns `201 Created` with created todo.
   - `POST /api/todos` with blank title returns `400 Bad Request` with `fieldErrors.title`.
   - `PUT /api/todos/{id}` returns `200 OK` on success and `404 Not Found` for unknown ID.
   - `PATCH /api/todos/{id}/status` updates status and returns `200 OK`.
   - `DELETE /api/todos/{id}` returns `204 No Content` on success and `404 Not Found` for unknown ID.

### 6.2 Frontend Unit Tests (Vitest + React Testing Library)

1. **`TodoForm.test.tsx`**:
   - Submits valid title, description, priority, and due date and resets the form.
   - Prevents submission and displays validation feedback when title is empty/whitespace.
2. **`FilterBar.test.tsx`**:
   - Renders `All`, `Created`, `In Progress`, and `Completed` tabs with accurate item counts.
   - Invokes filter change callback when a tab is clicked.
3. **`TodoItem.test.tsx`**:
   - Renders title, description, priority badge, status control, and due date.
   - Triggers status change, edit, and delete callbacks on user interaction.
4. **`App.test.tsx`** (mocks `todoApi`):
   - Loads and displays todos on mount.
   - Filters displayed todos when switching between `All`, `Created`, `In Progress`, and `Completed`.
   - Toggles dark mode class on `document.documentElement` and saves preference in `localStorage` when clicking the dark mode button.
