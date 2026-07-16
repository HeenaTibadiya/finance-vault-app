CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE users (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email            VARCHAR(255) NOT NULL UNIQUE,
    password_hash    VARCHAR(255) NOT NULL,
    display_name     VARCHAR(255) NOT NULL,
    dek_encrypted    TEXT NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name             VARCHAR(100) NOT NULL,
    type             VARCHAR(20) NOT NULL,
    icon             VARCHAR(50) NOT NULL DEFAULT 'ti-tag',
    monthly_budget   NUMERIC(12, 2),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, name)
);

CREATE TABLE transactions (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id      UUID NOT NULL REFERENCES categories(id),
    type             VARCHAR(20) NOT NULL,
    amount           NUMERIC(12, 2) NOT NULL,
    description      VARCHAR(255) NOT NULL,
    occurred_at      DATE NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_transactions_user_occurred ON transactions (user_id, occurred_at DESC);
CREATE INDEX idx_categories_user ON categories (user_id);

CREATE TABLE vault_entries (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id              UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    site_name            VARCHAR(255) NOT NULL,
    site_url             VARCHAR(500),
    username_encrypted   TEXT NOT NULL,
    password_encrypted   TEXT NOT NULL,
    notes_encrypted      TEXT,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_vault_entries_user ON vault_entries (user_id);
