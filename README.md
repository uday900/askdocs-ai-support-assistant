# AskDocs — AI Support Assistant

AskDocs is a document-grounded support assistant. A company can upload its knowledge documents and add a chat widget to its website. Visitors can ask questions and receive answers grounded in those documents, with source references. Company admins manage documents, review conversations, and configure the assistant from the web dashboard.

## Features

- Company registration and login with JWT authentication
- Admin dashboard for workspace metrics, knowledge documents, assistant setup, and conversations
- PDF, DOCX, and text document upload and processing
- Semantic search using PostgreSQL with pgvector and Google Gemini embeddings
- Answers grounded in retrieved company documents, with source references
- Unanswered-question and visitor-conversation history
- Embeddable JavaScript chat widget
- Company-scoped data and website-origin checks

## Screenshots

### Chat widget

![AskDocs chat widget](docs/chat_widget.png)

### Company dashboard

![AskDocs company dashboard](docs/company_dashboard.png)

## Architecture

```mermaid
flowchart LR
    Visitor[Website visitor] -->|loads| Widget[widget.js served by backend]
    Widget -->|public chat request + company key| API[Spring Boot API]
    Admin[Company admin] --> Dashboard[React + Vite dashboard]
    Dashboard -->|authenticated API requests| API
    API -->|document and conversation data| DB[(PostgreSQL + pgvector)]
    API -->|embeddings and answer generation| Gemini[Google Gemini via Spring AI]
```

## Tech stack

| Area | Technologies |
|---|---|
| Backend | Java 17, Spring Boot, Spring Security, Spring Data JPA |
| AI and retrieval | Spring AI, Google Gemini, PostgreSQL with pgvector |
| Frontend | React, Vite, Tailwind CSS, Lucide |
| Widget | JavaScript, served by the backend |
| Local database | Docker Compose, PostgreSQL |

## Run locally

### Prerequisites

- Java 17+
- Docker Desktop
- Node.js and npm (Node.js 20.19+ or 22.12+ recommended for Vite 8)
- A Google Gemini API key

### 1. Start PostgreSQL

From the repository root:

```sh
docker compose -f backend/docker-compose.yml up -d
docker compose -f backend/docker-compose.yml ps
```

PostgreSQL is published on `localhost:5433`. The Compose service uses database `askdocs`, username `askdocs`, and password `askdocs123` for local development.

### 2. Configure and run the backend

The backend reads configuration from environment variables; Spring does not load a `.env` file automatically. Set these variables in the terminal where you will run the backend.

**PowerShell (Windows):**

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5433/askdocs"
$env:DB_USERNAME = "askdocs"
$env:DB_PASSWORD = "askdocs123"
$env:GEMINI_API_KEY = "your-google-gemini-api-key"
$env:JWT_SECRET = "replace-with-a-long-random-secret"
$env:ASKDOCS_STORAGE_PATH = ".\storage"
$env:ASKDOCS_WIDGET_SCRIPT_URL = "http://localhost:8080/widget.js"
$env:ASKDOCS_FRONTEND_URL = "http://localhost:5173"

Set-Location backend
.\mvnw.cmd spring-boot:run
```

**macOS/Linux:**

```sh
export DB_URL="jdbc:postgresql://localhost:5433/askdocs"
export DB_USERNAME="askdocs"
export DB_PASSWORD="askdocs123"
export GEMINI_API_KEY="your-google-gemini-api-key"
export JWT_SECRET="replace-with-a-long-random-secret"
export ASKDOCS_STORAGE_PATH="./storage"
export ASKDOCS_WIDGET_SCRIPT_URL="http://localhost:8080/widget.js"
export ASKDOCS_FRONTEND_URL="http://localhost:5173"

cd backend
./mvnw spring-boot:run
```

The backend listens on `http://localhost:8080`. Keep it running while using the frontend.

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL for PostgreSQL |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials (match the local Compose settings unless changed) |
| `GEMINI_API_KEY` | Google Gemini API key for AI and embeddings |
| `JWT_SECRET` | Secret used to sign authentication tokens; use a strong private value |
| `ASKDOCS_STORAGE_PATH` | Local directory for uploaded documents |
| `ASKDOCS_WIDGET_SCRIPT_URL` | Widget script URL used when generating the embed snippet |
| `ASKDOCS_FRONTEND_URL` | Frontend origin; defaults to `http://localhost:5173` |

### 3. Run the frontend

Open a second terminal from the repository root:

```sh
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (by default `http://localhost:5173`). The Vite development server proxies `/api` requests to the backend at `http://localhost:8080`.

### 4. Try AskDocs

1. Register a workspace from the frontend and sign in.
2. Upload documents in the dashboard and wait for processing to finish.
3. Configure the allowed website origin in assistant settings.
4. Copy the generated widget snippet and add it to your website.

The backend also serves the widget script at `http://localhost:8080/widget.js`. API documentation is available at `http://localhost:8080/swagger-ui/index.html`.

## Tests and checks

Run backend tests from the `backend` directory:

```sh
# Windows
.\mvnw.cmd test

# macOS/Linux
./mvnw test
```

Run frontend lint and production build from the `frontend` directory:

```sh
npm run lint
npm run build
```

## Project layout

```text
askdocs-ai-support-assistant/
├── backend/
│   ├── src/main/java/          Spring Boot API
│   ├── src/main/resources/     Application configuration and widget assets
│   ├── src/test/               Backend tests
│   ├── docker-compose.yml      Local PostgreSQL + pgvector
│   └── mvnw / mvnw.cmd         Maven wrapper
├── frontend/
│   └── src/                    React dashboard and landing pages
└── docs/                       Project documents and sample data
```

## Author

**Darla Udaya Kiran** — Full-stack developer

- GitHub: [uday900](https://github.com/uday900)
- Upwork: [uday kiran's upwork profile](https://www.upwork.com/freelancers/~01d1fce6ef742449f6?mp_source=share)
- Personal website: [portfolio](https://udaykirandarla-portfolio.netlify.app/)
