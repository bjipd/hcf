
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
