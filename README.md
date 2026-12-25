# TODO Application

A full-stack TODO application built with **Spring Boot** (file-based JSON storage, no database required) and **React + TypeScript + Tailwind CSS**.

For full requirements, HLD, LLD, and test specifications, see [DESIGN.md](./DESIGN.md).

---

## Features

- Create, view, edit, and delete todos with:
  - **Title** (required)
  - **Description** (optional)
  - **Priority** (`LOW`, `MEDIUM`, `HIGH`)
  - **Due Date** (`YYYY-MM-DD`) with automatic overdue indicator
  - **Status** (`CREATED`, `IN_PROGRESS`, `COMPLETED`)
- Filter todos by **All**, **Created**, **In Progress**, and **Completed** with live item counts.
- **Dark Mode** toggle persisted in `localStorage`.
- **File-based JSON persistence** (`backend/data/todos.json`) using `ReentrantReadWriteLock` and atomic temp-file writes.
- Automated unit tests for both backend (**JUnit 5 + Mockito + MockMvc**) and frontend (**Vitest + React Testing Library**).

---

## Project Structure

```text
TODO APP/
├── .github/workflows/ci.yml   # GitHub Actions CI (backend + frontend tests)
├── DESIGN.md                  # FR, NFR, HLD, LLD, and testing strategy
├── README.md
├── backend/                   # Spring Boot 3 (Java 21, Maven)
└── frontend/                  # React + TypeScript + Vite + Tailwind CSS
```

---

## Prerequisites

- **Java 21+**
- **Apache Maven 3.9+**
- **Node.js 20+** and **npm**

---

## Running Locally

### 1. Start the Backend (Port `8080`)
```bash
cd backend
mvn spring-boot:run
```
- API base URL: `http://localhost:8080/api/todos`
- Storage file is auto-created at `backend/data/todos.json` (configurable via `todo.storage.file` in `backend/src/main/resources/application.properties`).

### 2. Start the Frontend (Port `5173`)
In a separate terminal:
```bash
cd frontend
npm install
npm run dev
```
- Open `http://localhost:5173` in your browser.
- Vite proxies `/api` requests to `http://localhost:8080`.

*(Windows PowerShell note: if script execution policy blocks `npm`, use `npm.cmd` instead.)*

---

## Running Unit Tests

### Backend Tests (17 tests)
```bash
cd backend
mvn test
```

### Frontend Tests (8 tests) & Production Build
```bash
cd frontend
npm test
npm run build
```

---

## REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/todos` | List all todos (optional `?status=CREATED\|IN_PROGRESS\|COMPLETED`) |
| `GET` | `/api/todos/{id}` | Get a single todo by ID |
| `POST` | `/api/todos` | Create a new todo |
| `PUT` | `/api/todos/{id}` | Update an existing todo |
| `PATCH` | `/api/todos/{id}/status` | Update a todo's status |
| `DELETE` | `/api/todos/{id}` | Delete a todo |
