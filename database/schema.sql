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

CREATE TABLE IF NOT EXISTS agent_log (
	log_id INTEGER PRIMARY KEY AUTOINCREMENT, 
	user_id INTEGER NOT NULL, 
	
	tool_name TEXT NOT NULL, 
	
	agent_input TEXT NOT NULL, 
	agent_output TEXT NOT NULL, 
	
	timestamp TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
); 

CREATE TABLE IF NOT EXISTS user_info ( 
	user_id INTEGER PRIMARY KEY AUTOINCREMENT, 
	
	username TEXT NOT NULL UNIQUE, 
	email TEXT NOT NULL UNIQUE, 
	password_hash TEXT NOT NULL, 
	
	created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, 
	
	role TEXT NOT NULL DEFAULT 'user'
);

CREATE TABLE IF NOT EXISTS saved_torrents (
    saved_id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    torrent_id INTEGER NOT NULL,
    saved_at TEXT DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id) REFERENCES users(user_id),
    FOREIGN KEY (torrent_id) REFERENCES torrents(torrent_id),

    UNIQUE (user_id, torrent_id)
);