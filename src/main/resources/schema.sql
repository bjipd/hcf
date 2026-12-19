
-- ==========================================
-- WEBHOOK EVENTS
-- ==========================================

CREATE TABLE IF NOT EXISTS webhook_events (
    id TEXT PRIMARY KEY NOT NULL,
    provider TEXT NOT NULL,
    event_id TEXT NOT NULL,
    event_type TEXT NOT NULL,
    payload BLOB NOT NULL,
    timestamp INTEGER NOT NULL,
    signature_verified INTEGER NOT NULL
        CHECK (signature_verified IN (0, 1)),
    status TEXT NOT NULL
        CHECK (status IN ('RECEIVED', 'PROCESSING', 'PROCESSED', 'FAILED')),
    received_at INTEGER NOT NULL,
    processed_at INTEGER,
    failure_reason TEXT,

    UNIQUE (provider, event_id)
);


-- ==========================================
-- OUTBOX EVENTS
-- ==========================================

CREATE TABLE IF NOT EXISTS outbox_events (
    id TEXT PRIMARY KEY NOT NULL,
    webhook_event_id TEXT NOT NULL,
    status TEXT NOT NULL
        CHECK (status IN ('PENDING', 'PUBLISHING', 'PUBLISHED', 'FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    published_at INTEGER,
    next_attempt_at INTEGER,
    lease_until INTEGER,
    last_error TEXT,

    FOREIGN KEY (webhook_event_id)
        REFERENCES webhook_events(id),

    UNIQUE (webhook_event_id)
);


-- ==========================================
-- USERS
-- ==========================================

CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY NOT NULL,
    username TEXT NOT NULL UNIQUE COLLATE NOCASE,
    email TEXT NOT NULL UNIQUE COLLATE NOCASE,
    password_hash TEXT NOT NULL,
    enabled INTEGER NOT NULL DEFAULT 1
        CHECK (enabled IN (0, 1)),
    created_at INTEGER NOT NULL
);


-- ==========================================
-- ROLES
-- ==========================================

CREATE TABLE IF NOT EXISTS roles (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE
);


-- ==========================================
-- USER ROLES
-- ==========================================

CREATE TABLE IF NOT EXISTS user_roles (
    user_id TEXT NOT NULL,
    role_id INTEGER NOT NULL,

    PRIMARY KEY (user_id, role_id),

    FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    FOREIGN KEY (role_id)
        REFERENCES roles(id)
        ON DELETE CASCADE
);


-- ==========================================
-- INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_user_roles_role_id
ON user_roles(role_id);


-- ==========================================
-- INITIAL ROLES
-- ==========================================

INSERT OR IGNORE INTO roles (name)
VALUES ('ROLE_ADMIN');

INSERT OR IGNORE INTO roles (name)
VALUES ('ROLE_USER');
