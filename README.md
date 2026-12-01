# OpenRelay — CSCI 3021 project

OpenRelay is a Java 21 servlet application packaged as a Maven WAR and deployed to Tomcat 11. Docker Compose runs the web application and qBittorrent. SQLite and torrent downloads are persisted in mounted Docker storage.

## Run everything

1. Install Docker Engine and the Docker Compose v2 plugin.
2. Run `./run.sh`. On first startup it creates `.env`, generates a strong qBittorrent password, and starts the stack.
3. Add your OpenRouter key as `OPENROUTER_API_KEY=...` in `.env`. Set `OPENROUTER_MODEL` to a model that supports tool calling (see [OpenRouter's tool-capable models](https://openrouter.ai/models?supported_parameters=tools)), then restart the web service (`docker compose up -d --force-recreate web`).

   ```sh
   ./run.sh
   ```

The website is at `http://localhost:8080`. The qBittorrent WebUI is bound to localhost at `http://localhost:8081` by default. The generated qBittorrent password is stored in `.env`; keep that file private. `docker compose down` stops the services without deleting persistent data; `docker compose down -v` deletes the named Docker volumes and should be used cautiously.

The first startup copies the starter database from `database/torrent.db` to `data/torrent.db` if no persistent database exists. The application applies additive schema migrations on startup. The database is stored at `./data/torrent.db`; qBittorrent configuration and downloaded data use Docker named volumes. Torrent payloads are deduplicated by Internet Archive identifier in the shared download volume; each account has its own database ownership record and file access is checked against that record.

## Current API

Archive, agent, torrent, and download endpoints require an authenticated servlet session. The application now provides account registration and login. The optional development helper can be enabled by setting `ENABLE_DEV_LOGIN=true` in `.env`, restarting, and calling `POST /api/dev/test-login`; it creates a session for seeded user ID 1 and should remain disabled outside development.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create a user account (`username`, `email`, `password`) |
| POST | `/api/auth/login` | Sign in (`identifier`, `password`) |
| POST | `/api/auth/logout` | Sign out |
| GET | `/api/auth/me` | Current session identity |
| POST | `/api/agent/chat` | OpenRouter agent chat (`message`) |
| GET | `/api/archive/search?q=chaplin&mediatype=movies&page=1&rows=10` | Internet Archive Advanced Search |
| GET | `/api/archive/metadata/{identifier}` | Full Internet Archive item metadata and rights-policy result |
| POST | `/api/archive/download` | Validate rights metadata and submit the item's archive torrent to qBittorrent |
| GET | `/api/downloads` | List only the signed-in user's download records and live qBittorrent statuses |
| GET | `/api/downloads/{downloadId}/files` | List completed/partial files for an owned download |
| GET | `/api/downloads/{downloadId}/file?path=...` | Stream one owned file to the browser as an attachment |
| GET | `/api/tools/torrents/search?q=...` | Search locally stored torrent records |
| GET | `/api/tools/torrents/{id}` | Retrieve a locally stored torrent record |
| POST | `/api/tools/torrents/save` | Save a local torrent record to the current user's list |

Example sign-in and download request:

```sh
curl -c cookies.txt -H 'Content-Type: application/json' \
  -d '{"identifier":"your-username","password":"your-password"}' \
  http://localhost:8080/api/auth/login

curl -b cookies.txt -H 'Content-Type: application/json' \
  -d '{"identifier":"an-internet-archive-identifier"}' \
  http://localhost:8080/api/archive/download
```

When the agent's response includes a labeled `Identifier: ...` field, the page also displays a **Download** button for that item. Selecting it calls the same authenticated `/api/archive/download` endpoint directly; the server re-fetches metadata and enforces the rights policy before submitting the torrent to qBittorrent. You can also explicitly tell the agent to download a selected identifier, which invokes its `start_archive_download` tool. The direct endpoint is provided for testing and integration.

The rights gate currently allows Internet Archive metadata that explicitly identifies public-domain status / no-known-copyright-restrictions or an allowlisted Creative Commons Public Domain Mark, CC0, CC BY, or CC BY-SA license. It deliberately does not treat a missing license or a generic "free" label as permission. This is a conservative initial policy and should be reviewed against the project's exact reuse requirements.

## Configuration

See `.env.example`. Important variables:

- `QBITTORRENT_PASSWORD`: generated WebUI password; keep `.env` out of version control.
- `PUID` / `PGID`: host user/group IDs used by Tomcat and qBittorrent for mounted-volume permissions. `run.sh` fills these from the current user on first startup.
- `DB_PATH`: set inside the web container to `/data/torrent.db`.
- `OPENROUTER_API_KEY`: OpenRouter API key used by the agent.
- `OPENROUTER_MODEL`: OpenRouter model slug; choose a model with `tools` support. Default: `openrouter/free`.
- `ENABLE_DEV_LOGIN`: development-only session helper; leave false outside local testing.

## Architecture notes

- `src/main/webapp/index.html` is the WAR's homepage.
- `src/main/java/edu/nmt/web/servlets/` contains HTTP endpoints.
- `InternetArchiveService` implements Advanced Search and metadata lookups. `OpenRouterAgentService` runs the OpenRouter tool-calling loop.
- `QBittorrentService` talks to qBittorrent over its private Compose network; its WebUI port is not exposed beyond localhost.
- `DatabaseInitializer` creates tables and applies additive migrations at Tomcat startup.
- `data/` contains the persistent SQLite database and is excluded from the Docker build context.

## Important implementation status

This implementation establishes the Docker/Tomcat/SQLite runtime, account registration and login, OpenRouter tool calling, live Internet Archive search and metadata APIs, rights-gated qBittorrent submission, per-user download records, qBittorrent status synchronization, and authenticated file listing/download endpoints. The test-login endpoint remains available only when explicitly enabled with `ENABLE_DEV_LOGIN=true`.
