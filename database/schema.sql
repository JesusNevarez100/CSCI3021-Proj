CREATE TABLE IF NOT EXISTS torrents (
    id INTEGER PRIMARY KEY AUTOINCREMENT,

    title TEXT NOT NULL,
    description TEXT,
    category TEXT,

    file_size_bytes INTEGER,

    info_hash TEXT UNIQUE,
    magnet_uri TEXT,
    source_url TEXT,

    verification_status TEXT NOT NULL
        DEFAULT 'unverified',

    created_at TEXT NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CHECK (file_size_bytes IS NULL OR file_size_bytes >= 0),

    CHECK (
        verification_status IN (
            'unverified',
            'verified',
            'flagged'
        )
    )
);