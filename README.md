# FinanceVault

A personal vault and finance management system: an encrypted credential vault combined with
expense tracking, budgeting, and spending insights — with the security depth of a real
password manager (AES-256-GCM envelope encryption, TOTP 2FA, JWT + rotating refresh tokens,
account lockout, email-based password reset).

## Project structure

```
finance-vault-app/
├── backend/     Spring Boot 3.3 API (Java 21, PostgreSQL, Flyway)
└── frontend/    Angular 17 SPA
```

Each has its own README/config; this file covers the project as a whole.

## Features

**Auth & security**
- Register / login with JWT access tokens + rotating, revocable refresh tokens
- TOTP-based two-factor authentication (QR code setup, authenticator app codes)
- Account lockout after repeated failed logins
- Forgot / reset password via emailed one-time link (SMTP, falls back to console-logging the
  link in local dev if no SMTP is configured)
- Vault secrets (site credentials) encrypted at rest with AES-256-GCM; each user has a random
  per-user data key, wrapped by a server key derived via PBKDF2 — the same envelope-encryption
  pattern used by real KMS systems

**Vault**
- Store, search, edit, and delete site credentials (username/password/notes)
- Reveal-on-demand and copy-to-clipboard, nothing decrypted until you ask for it

**Finance**
- Transactions tagged by category, with search/filter
- Categories with monthly budgets, editable inline
- Dashboard: animated balance/spend/budget summary, spending-by-category breakdown,
  income-vs-expense trend chart, recent transactions

**UX**
- Global light/dark theme (persisted, respects system preference)
- Persistent header with navigation, avatar, and quick access to security settings
- Toast notifications, skeleton loading states, color-coded categories

## Tech stack

| Layer     | Stack |
|-----------|-------|
| Frontend  | Angular 17 (standalone components, signals), SCSS with CSS custom properties for theming |
| Backend   | Spring Boot 3.3, Java 21, Spring Security, Spring Data JPA, Flyway |
| Database  | PostgreSQL |
| Auth      | JWT (jjwt), BCrypt, TOTP (RFC 6238, hand-rolled — no external auth library) |
| Email     | Spring Mail (SMTP), console fallback in dev |

## Getting started

### Prerequisites
- Java 21+
- Node.js 20+
- PostgreSQL (local install or Docker)

### 1. Database
Create a role and database matching the backend's defaults (or override via env vars — see
`backend/src/main/resources/application.yml`):

```sql
CREATE ROLE finance_vault LOGIN PASSWORD 'finance_vault';
CREATE DATABASE finance_vault OWNER finance_vault;
```

Or use the provided `backend/docker-compose.yml` if you have Docker:

```bash
cd backend
docker compose up -d
```

### 2. Backend

```bash
cd backend
./mvnw spring-boot:run
```

Runs on `http://localhost:8081` by default. Key environment variables (all have local-dev
defaults, override for anything beyond local use):

| Variable | Purpose |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Database connection |
| `APP_JWT_SECRET` | Signs access tokens — must be overridden outside local dev |
| `APP_MASTER_PASSPHRASE`, `APP_KEK_SALT` | Derive the server key-encryption-key for the vault (PBKDF2) — override outside local dev |
| `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | SMTP for password-reset emails (optional; logs the reset link to console if unset) |
| `FRONTEND_URL` | Used to build the link in reset-password emails |
| `CORS_ALLOWED_ORIGINS` | Origins allowed to call the API |

### 3. Frontend

```bash
cd frontend
npm install
npm start
```

Runs on `http://localhost:4200`, proxying `/api` to the backend (see `proxy.conf.json`).

## Security notes

- Vault secrets never leave the database unencrypted, and the encryption key is derived
  server-side (PBKDF2) rather than from the user's password — so a password reset never risks
  locking you out of your own vault data.
- Refresh tokens are opaque, hashed before storage, and revoked on logout, password reset, or
  rotation — unlike the JWT access token, they can be invalidated before they expire.
- Forgot-password responses are identical whether or not the email is registered, so the
  endpoint can't be used to enumerate accounts.
