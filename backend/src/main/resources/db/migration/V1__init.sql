CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE companies (
    company_id UUID PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255),
    public_key VARCHAR(64) NOT NULL UNIQUE,
    allowed_origin VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE documents (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies (company_id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL DEFAULT 'PROCESSING',
    error_message VARCHAR(255),
    chunk_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ
);

CREATE TABLE question_logs (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies (company_id) ON DELETE CASCADE,
    session_id UUID NOT NULL,
    question VARCHAR(1000) NOT NULL,
    answer TEXT,
    answered BOOLEAN NOT NULL,
    is_test BOOLEAN NOT NULL DEFAULT FALSE,
    sources JSONB NOT NULL DEFAULT '[]'::JSONB,
    top_score DOUBLE PRECISION,
    response_ms INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_documents_company_created_at
    ON documents (company_id, created_at DESC);

CREATE INDEX idx_documents_company_status
    ON documents (company_id, status);

CREATE INDEX idx_question_logs_company_session_created_at
    ON question_logs (company_id, session_id, created_at);

CREATE INDEX idx_question_logs_company_test_created_at
    ON question_logs (company_id, is_test, created_at);
