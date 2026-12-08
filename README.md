# AskDocs: AI Support Assistant

An embeddable chat widget that answers a website visitor's questions **only from the company's own documents**, and shows where each answer came from.

A company uploads its PDFs or text files, pastes one line of HTML into its website, and visitors get instant, source-backed answers. When the documents don't contain the answer, the bot says so **without calling the LLM**, and the question is logged for the admin to review.

> **Status:** work in progress. The backend, chat widget, and demo page work end to end. The admin dashboard and the full test suite are being built. See [Roadmap](#roadmap).

## Demo

- Live demo: _add link_
- 60-second walkthrough video: _add link_
- Screenshots: _add visitor view with widget and admin dashboard_

## What it does

| Who | What they do |
|---|---|
| **Company admin** | Signs up, uploads documents, sets their website address, copies the embed snippet, reviews questions the bot couldn't answer |
| **Website visitor** | Opens the chat bubble on the company's site, asks questions, sees answers with sources. No account needed |

## How it works

```mermaid
flowchart LR
    V[Visitor on company site] -->|loads| W[widget.js]
    W -->|POST /api/v1/chat with X-Public-Key| API[Spring Boot API]
    A[Company admin] --> D[React dashboard]
    D -->|JWT| API
    API --> DB[(PostgreSQL + pgvector)]
    API --> O[OpenAI: embeddings + chat]
```

**Uploading a document**
1. The file is validated (real PDF or plain text, max 10 MB) and saved to disk under generated IDs.
2. A `documents` row is created with status `PROCESSING`, and the request returns immediately.
3. A background task reads the file page by page, splits it into overlapping chunks, embeds each chunk, and stores it in pgvector with `companyId`, `documentId`, `fileName`, and `page` metadata.
4. The status becomes `READY`, or `FAILED` with a readable error (for example, a scanned PDF with no text).

**Answering a question**
1. The widget sends the question with the company's public key. The backend checks the key and that the request comes from the company's allowed website.
2. It searches the vector store, **filtered by company**, for the most relevant chunks.
3. If no chunk passes the similarity threshold, it returns "not found", logs the question as unanswered, and stops. The chat model is never called.
4. Otherwise the chat model is instructed to answer only from those chunks. The answer is returned with its sources (file name and page).
5. Follow-up questions work within a session: the last few turns are used as context.

## Features

- Multi-tenant from day one: every query is scoped to the company
- Source citations on every answer
- "Not found" path that costs nothing and feeds an unanswered-questions list
- Session-based follow-up questions
- Embeddable widget in a Shadow DOM, so it can't clash with the host site's CSS
- Per-company allowed website (origin check and CORS)
- Asynchronous document ingestion with status tracking

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot, Spring Security (JWT), Spring Data JPA |
| AI | Spring AI, OpenAI small chat and embedding models |
| Database | PostgreSQL with pgvector, Flyway migrations |
| Admin dashboard | React, TypeScript, Vite, React Router, TanStack Query, Tailwind CSS |
| Widget | Plain JavaScript, Shadow DOM, no dependencies |
| Testing | JUnit, MockMvc, Testcontainers |
| Infrastructure | Docker, Docker Compose |

## Getting started

### Prerequisites

- Java 17 or newer
- Docker
- Node.js 20 or newer (for the dashboard)
- An OpenAI API key

### 1. Configure environment

```bash
cp .env.example .env
```

| Variable | Purpose | Default |
|---|---|---|
| `DB_NAME` | Database name | `askdocs` |
| `DB_USER` | Database user | `askdocs` |
| `DB_PASSWORD` | Database password | required |
| `OPENAI_API_KEY` | OpenAI key (environment only, never committed) | required |
| `JWT_SECRET` | Secret used to sign admin tokens | required |
| `ASKDOCS_PUBLIC_BASE_URL` | Address used in the embed snippet | `http://localhost:8080` |
| `ASKDOCS_STORAGE_PATH` | Where uploaded files are stored | `./storage` |

Spring does not read `.env` files by itself. Export these variables in your shell, or set them in your IDE run configuration.

### 2. Start the database

```bash
docker compose up -d
docker compose ps        # STATUS should say "healthy"
```

The database is available on host port `5433`. Flyway creates the schema on first start.

### 3. Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080`.

### Conversation APIs

Authenticated company admins can test the assistant with `POST /api/v1/chat/test-message` using the same `{ "question": "...", "sessionId": "..." }` body as the widget endpoint. These requests are stored with `is_test=true`, kept separate from visitor chat history, and omitted from dashboard metrics and conversation/unanswered lists. The embedded widget continues to use `POST /api/v1/chat/send-message`; its requests are stored as non-test and included in those views.

Admins can list visitor conversation summaries with `GET /api/v1/chat/conversation` and fetch a conversation's full message history with `GET /api/v1/chat/conversation/{sessionId}`. These endpoints use the company ID from the admin's JWT, so conversations belonging to other companies are not accessible.

### 4. Run the dashboard (in progress)

```bash
cd frontend/admin
npm install
npm run dev
```

### 5. Try the widget

1. Register a company and upload a PDF or text file. Wait for the status to become `READY`.
2. Set the company's allowed website address to `http://localhost:8080`.
3. Put the company's public key into `backend/src/main/resources/static/demo.html` (`data-key`).
4. Open `http://localhost:8080/demo.html` and ask a question.

## Embedding the widget

The dashboard shows each company its ready-to-paste snippet:

```html
<script src="https://YOUR-API-DOMAIN/widget.js" data-key="PUBLIC_KEY" async></script>
```

Paste it before `</body>` on any page. On WordPress use a header/footer scripts plugin, on Shopify edit `theme.liquid`, and on a React site add it to `index.html`.

## Security design

- **Company isolation:** every document, question log, session history, and vector search is filtered by company. This is covered by tests, not just convention.
- **The public key is not a secret.** It is visible in the page source. It can only ask questions, never read or change data. Protection comes from the per-company origin check, input limits, and rate limiting.
- **Origin check:** requests from a browser must come from the company's configured website. CORS headers are returned per company, not globally.
- **Passwords** are hashed with BCrypt. Admin routes use JWT, and the company ID always comes from the token, never from the request body.
- **Uploads:** file content is checked, not just the extension. Files are stored under generated IDs, so a client-supplied name can never control the path.
- **Prompt hardening:** documents and questions are treated as untrusted text, and the model is told to ignore instructions inside them.
- **The widget never uses `innerHTML` for answers**, so model output cannot inject markup into the host website.
- **Secrets** (OpenAI key, JWT secret, database password) are read from environment variables only.

## Testing

```bash
cd backend
mvn test        # Docker must be running
```

Tests run against a real PostgreSQL with pgvector (Testcontainers). OpenAI is replaced by a deterministic fake embedding model and a mocked chat model, so the suite is free, fast, and repeatable.

Main areas covered:

- One company can never retrieve another company's documents, chunks, or session history
- Unanswerable questions return "not found" and never call the chat model
- Origin and CORS rules: allowed origin, other sites, preflight requests, missing or unknown keys
- Registration, login, and token validation
- Upload validation and the ingestion lifecycle (`READY`, `FAILED`, delete removes chunks)

**Retrieval quality** is measured separately against real OpenAI embeddings, using a small set of questions with known answers. Run it on demand with `-Dlive=true`.

| Metric | Result |
|---|---|
| Answerable questions that found the correct source | _fill in_ |
| Unanswerable questions correctly rejected | _fill in_ |

## Known limitations

- One admin per company in v1; there are no team members or roles
- PDF and plain-text files only; scanned PDFs (no OCR) are marked `FAILED`
- Follow-up memory covers only the last few turns of a session and expires after a period of inactivity
- Uploaded files are stored on local disk
- English-language documents only in v1
- The origin check stops other websites, but not scripts that fake the header, which is why rate limiting matters

## Roadmap

- [x] Registration, login, JWT security
- [x] Document upload and background ingestion
- [x] Chat with sources, "not found" path, and session memory
- [x] Per-company origin check and CORS
- [x] Embeddable widget and demo page
- [ ] Admin dashboard (register, login, documents, account settings, unanswered questions)
- [ ] Admin endpoints for settings, embed snippet, and unanswered questions
- [ ] Rate limiting on the public chat endpoint
- [ ] Full automated test suite and retrieval-quality results
- [ ] Deployment, demo video

**Future improvements:** team members and invitations, regenerating the public key, object storage (S3) for files, cookie-based admin auth, OCR for scanned documents, streaming answers, usage analytics, billing.

## Project structure

```
askdocs-ai-support-assistant/
├── backend/            Spring Boot API (also serves widget.js and the demo page)
├── frontend/
│   └── admin/          React + TypeScript dashboard
├── docker-compose.yml  PostgreSQL with pgvector
├── .env.example
└── README.md
```

## Author

**Darla Udaya Kiran**: full-stack developer (Java, Spring Boot, React), Hyderabad, India.

- Upwork: _add profile link_
- GitHub: _add profile link_
