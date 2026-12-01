CREATE TABLE IF NOT EXISTS user_info (
  user_id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT NOT NULL UNIQUE,
  email TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  role TEXT NOT NULL DEFAULT 'user'
);
CREATE TABLE IF NOT EXISTS torrents (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL,
  description TEXT,
  category TEXT,
  file_size_bytes INTEGER CHECK (file_size_bytes IS NULL OR file_size_bytes >= 0),
  info_hash TEXT UNIQUE,
  magnet_uri TEXT,
  source_url TEXT,
  verification_status TEXT NOT NULL DEFAULT 'unverified' CHECK (verification_status IN ('unverified','verified','flagged')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  archive_identifier TEXT,
  license_url TEXT,
  qbt_hash TEXT
);
CREATE TABLE IF NOT EXISTS saved_torrents (
  saved_id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES user_info(user_id),
  torrent_id INTEGER NOT NULL REFERENCES torrents(id),
  saved_at TEXT DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id, torrent_id)
);
CREATE TABLE IF NOT EXISTS agent_log (
  log_id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL,
  tool_name TEXT NOT NULL,
  agent_input TEXT NOT NULL,
  agent_output TEXT NOT NULL,
  timestamp TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS downloads (
  download_id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL REFERENCES user_info(user_id),
  archive_identifier TEXT NOT NULL,
  torrent_id INTEGER REFERENCES torrents(id),
  qbt_hash TEXT,
  title TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'queued',
  save_path TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id, archive_identifier)
);
CREATE INDEX IF NOT EXISTS idx_downloads_user ON downloads(user_id, created_at DESC);
