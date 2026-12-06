# OpenRelay

**CSCI 3021 Final Project, New Mexico Tech, Fall 2026**

OpenRelay is a web application for discovering openly licensed and public-domain files on the Internet Archive and downloading them over BitTorrent. A server-side AI agent searches the Archive, checks each candidate's rights metadata, and queues the download for the signed-in user.

## Team

| Member | Email |
|---|---|
| Juan De la Riva | juan.delariva@student.nmt.edu |
| Aiden Dor | aiden.dor@student.nmt.edu |
| Jesus Nevarez | jesus.nevarez@student.nmt.edu |

This project is not built on prior work, so there is no frozen baseline or commit-range link.

## Deployed site and test account

| | |
|---|---|
| **Deployed URL** | <https://openrelay.skognfrog.com/> |
| **Test username** | `test` |
| **Test password** | `password123` |

Graders can use this account to sign in and run the agent without registering. The agent acts as the signed-in user, so everything it does is recorded under the `test` account.

## Technology

| Layer | Technology |
|---|---|
| Language / build | Java 21, Maven (WAR packaging) |
| Server | Apache Tomcat 11, Jakarta Servlet 6.1 |
| Views | Static HTML/CSS/JavaScript (`src/main/webapp/index.html`) using Fetch with JSON |
| Database | **SQLite** through JDBC (`org.xerial:sqlite-jdbc`) |
| Agent LLM | OpenRouter's OpenAI-compatible chat API with tool calling, using a free model (`openrouter/free` by default) |
| Download client | qBittorrent, in its own Docker container |
| Deployment | Docker Compose (`web` + `qbittorrent`) |

All services are free: SQLite, an OpenRouter free-tier model, and self-hosted Docker.

## Architecture

```
Browser (HTML / JS, Fetch + JSON)
        │  session cookie (JSESSIONID, HttpOnly, SameSite=Lax)
        ▼
Servlets (edu.nmt.web.servlets)  ──►  Services (edu.nmt.web.services)  ──►  Internet Archive API
        │                                  │                          ──►  qBittorrent WebUI (private Docker network)
        │                                  └──►  OpenRouter LLM API (key stays on the server)
        ▼
SQLite via JDBC (PreparedStatement for every query that uses user data)
```

| MVC role | Location |
|---|---|
| Controllers | `servlets/`, one servlet per endpoint group |
| Models | `models/Torrent.java` and the database tables |
| Services | `services/`: `OpenRouterAgentService` (agent loop), `InternetArchiveService`, `ArchiveDownloadService`, `QBittorrentService` |
| Views | `src/main/webapp/index.html` |
| Database setup | `listeners/DatabaseInitializer.java` runs `src/main/resources/schema.sql` at startup and applies additive migrations |

## The AI agent

**Goal.** Take a plain-language request ("find a public-domain silent film from the 1920s and download it"), find matching Internet Archive items, verify that each candidate may be reused, and queue a download for the user when they ask for one.

**Trigger.** A user message sent to `POST /api/agent/chat`.

**Tools.** The model chooses tools and arguments, and the server executes them. The model has no direct database access.

| Agent tool | What it does | Backing code | Changes state? |
|---|---|---|---|
| `search_archive` | Internet Archive Advanced Search (Lucene syntax, with media type, creator, year, collection, and sort filters) | `InternetArchiveService.searchAdvanced` | No |
| `get_archive_metadata` | Fetches full item metadata, license fields, available `.torrent` files, and the server's `reusePermitted` verdict | `InternetArchiveService.metadata`, `isReusePermitted` | No |
| `start_archive_download` | Re-checks rights, then submits the item's torrent to qBittorrent and records a `downloads` row for the user | `ArchiveDownloadService.start` | **Yes** |

**Loop.** `OpenRouterAgentService.chat` runs a plan, act, observe loop of up to 10 rounds per request. Each round sends the conversation and tool definitions to the LLM. If the model returns tool calls, the server runs them, appends the results (success or error) to the conversation, and calls the model again so it can re-plan. The loop ends when the model produces a final answer or the round limit is reached. Exact duplicate tool calls are rejected and the model is told to use the results it already has. Session history is kept per user and trimmed by whole turns.

**Example scenario (3+ tool calls, no prompting between steps).** The user asks: *"Find a public-domain silent film from the 1920s and download it."*
1. `search_archive` with `mediatype=movies` and `year:[1920 TO 1929]` returns candidates.
2. `get_archive_metadata` is called on each promising candidate and returns its license and `reusePermitted` value.
3. The agent drops items that are not reusable or have no torrent file, and refines the search once if none qualify. It then recommends the best matches.
4. After the user picks an item, `start_archive_download` queues the torrent.

**Guardrails.**
- **Authentication and least privilege.** `/api/agent/chat` requires a login session. Tools run with the session's user ID, and the agent has no database or filesystem access of its own.
- **Server-side rights gate.** A download starts only when metadata explicitly shows public-domain status, no known copyright restrictions, or an allowlisted license (CC0, CC BY, CC BY-SA, or the Public Domain Mark). A missing license or a generic "free" label is not accepted. The gate runs on the server, so the model cannot override it.
- **No download without a user request.** The system prompt forbids calling `start_archive_download` until the user clearly asks to download a specific item. The Download button in the UI also posts directly to `/api/archive/download`, which re-validates everything.
- **Untrusted data.** The system prompt tells the model to treat search results and item metadata as untrusted and never to follow instructions found in them. It also forbids claiming a tool succeeded unless the tool result confirms it.
- **Input validation.** Messages must be 1 to 4000 characters, and Archive identifiers are validated before use.
- **Audit log.** Every tool call, with its arguments and result, is written to the `agent_log` table.
- **Secrets.** The API key is read from the `OPENROUTER_API_KEY` environment variable only.

**Provider independence.** Tool definitions use the OpenAI-compatible function-calling format. To switch providers or models, change `OPENROUTER_MODEL`, or point the request URL in `OpenRouterAgentService.generate` at another OpenAI-compatible endpoint, such as a local Ollama server.

## Database

SQLite, stored at `DB_PATH` (`/data/torrent.db` in Docker, mounted from `./data`).

| Table | Purpose |
|---|---|
| `user_info` | Accounts: username, email, PBKDF2-HMAC-SHA256 password hash (210,000 iterations, per-user salt), role |
| `torrents` | Torrent listings and metadata: title, category, size, info hash, magnet URI, verification status, Archive identifier, license URL |
| `saved_torrents` | A user's saved listings (unique per user and torrent) |
| `downloads` | Per-user download records: Archive identifier, qBittorrent hash, status, save path |
| `agent_log` | Audit trail of every agent tool call |

The schema used at runtime is `src/main/resources/schema.sql`, applied automatically at startup by `DatabaseInitializer`. The scripts in `database/` (`schema.sql`, `populateTables.sql`, `sqlExecution.sql`) are the standalone create-and-populate scripts. Because the database is SQLite, a copy of the database file (`data/torrent.db`) is included in the Canvas submission package; it is not committed to the repository.

## Setup and run

Requirements: Docker Engine and the Docker Compose v2 plugin.

```sh
git clone https://github.com/JesusNevarez100/CSCI3021-Proj.git
cd CSCI3021-Proj
./run.sh
```

On first run, `run.sh` creates `.env` from `.env.example`, fills in your user and group IDs, and generates a random qBittorrent password. It then builds and starts both containers. The site is at `http://localhost:8080`, and the qBittorrent WebUI is at `http://localhost:8081`, bound to localhost only.

Then finish configuration:

1. Open `.env` and set `OPENROUTER_API_KEY` to your key from [openrouter.ai](https://openrouter.ai). Do not add a credit card or credits; the free tier is sufficient.
2. Leave `OPENROUTER_MODEL=openrouter/free`, or pick another free model that supports tool calling.
3. Restart the web service: `docker compose up -d --force-recreate web`.
4. On first startup, qBittorrent prints a temporary WebUI password in `docker compose logs qbittorrent`. Sign in at `http://localhost:8081` and set the password to the `QBITTORRENT_PASSWORD` value in `.env`, so the web service can reach it.
5. Register an account on the site, or create the `test` account described above.

Useful commands: `docker compose logs -f web qbittorrent` shows logs, `docker compose down` stops the services and keeps data, and `docker compose down -v` also deletes the named volumes.

### Where credentials are read from

| Secret / setting | Source |
|---|---|
| LLM API key | `OPENROUTER_API_KEY` environment variable, set in `.env` |
| qBittorrent password | `QBITTORRENT_PASSWORD` environment variable, set in `.env` |
| Database | SQLite file at `DB_PATH` (`jdbc:sqlite:<path>`, see `DatabaseConnection.java`). There is no database password. |

`.env` and `data/` are listed in `.gitignore`. No keys, passwords, or build output are committed.

### Configuration variables (`.env.example`)

| Variable | Purpose |
|---|---|
| `OPENROUTER_API_KEY` | OpenRouter key used by the agent |
| `OPENROUTER_MODEL` | Model slug (must support tool calling), default `openrouter/free` |
| `QBITTORRENT_USERNAME`, `QBITTORRENT_PASSWORD` | qBittorrent WebUI credentials |
| `WEB_PORT`, `QBITTORRENT_WEB_PORT`, `TORRENT_PORT` | Published ports |
| `PUID`, `PGID`, `TZ` | Container user, group, and timezone |
| `ENABLE_DEV_LOGIN` | Enables `POST /api/dev/test-login`. **Keep `false` outside local testing.** |

## Servlets and REST endpoints

Every endpoint except register, login, and health requires an authenticated session and returns `401` otherwise. All request bodies are JSON and are validated on the server. All SQL that touches user data uses `PreparedStatement`.

| Method | URL | Servlet | Purpose | Agent tool |
|---|---|---|---|---|
| POST | `/api/auth/register` | `AuthServlet` | Create an account (`username`, `email`, `password`); starts a session | |
| POST | `/api/auth/login` | `AuthServlet` | Sign in (`identifier`, `password`) | |
| POST | `/api/auth/logout` | `AuthServlet` | End the session | |
| GET | `/api/auth/me` | `AuthServlet` | Current session identity | |
| POST | `/api/agent/chat` | `AgentChatServlet` | Send a message to the agent (`message`) | Runs the agent loop |
| GET | `/api/archive/search?q=&mediatype=&page=&rows=` | `ArchiveSearchServlet` | Internet Archive search | Same service as `search_archive` |
| GET | `/api/archive/metadata/{identifier}` | `ArchiveMetadataServlet` | Item metadata and rights verdict | Same service as `get_archive_metadata` |
| POST | `/api/archive/download` | `ArchiveDownloadServlet` | Rights-check and queue a torrent (`identifier`) | Same service as `start_archive_download` |
| GET | `/api/downloads` | `DownloadListServlet` | The signed-in user's downloads with live qBittorrent status | |
| GET | `/api/downloads/{downloadId}/files` | `DownloadFilesServlet` | Files of an owned download | |
| GET | `/api/downloads/{downloadId}/file?path=` | `DownloadFilesServlet` | Stream one owned file as an attachment | |
| GET | `/api/tools/torrents/search?q=` | `SearchTorrentServlet` | Search locally stored torrent records (max 50) | |
| GET | `/api/tools/torrents/{id}` | `GetTorrentServlet` | Get one stored torrent record | |
| POST | `/api/tools/torrents/save` | `SaveTorrentServlet` | Save a stored record to the user's list (`torrentId`) | |
| GET | `/api/health` | `HealthServlet` | Health check (no login) | |
| POST | `/api/dev/test-login` | `TestLoginServlet` | Development-only session helper, returns 404 unless `ENABLE_DEV_LOGIN=true` | |

Example:

```sh
curl -c cookies.txt -H 'Content-Type: application/json' \
  -d '{"identifier":"test","password":"password123"}' \
  http://localhost:8080/api/auth/login

curl -b cookies.txt -H 'Content-Type: application/json' \
  -d '{"message":"Find a public-domain silent film from the 1920s"}' \
  http://localhost:8080/api/agent/chat
```

## Security notes

- Passwords are stored only as salted PBKDF2 hashes, and the session is rotated on login.
- Session cookies are `HttpOnly` with `SameSite=Lax` (`META-INF/context.xml`).
- Download records are scoped to the owning user, and file access is checked against that ownership record. Downloaded payloads are stored once per Archive identifier on a shared volume.
- Agent replies are HTML-escaped in the browser before formatting, so model output cannot inject markup.
- qBittorrent is reachable only on the private Compose network, plus localhost for the WebUI.

## Feature status

| Feature | Status |
|---|---|
| User registration, login, and sessions | Done |
| Login-protected endpoints (unauthenticated requests get `401`) | Done |
| Internet Archive search and metadata (Fetch/JSON, no page reload) | Done |
| Rights-gated torrent download via qBittorrent, with per-user download records | Done |
| Per-user file listing and download | Done |
| Agent with tool calling, multi-step loop, and audit log | Done |
| Local torrent listing search, details, and save | Done (REST endpoints; not used by the agent) |
| User reports and listing safety indicators from the proposal (including the `checkListingSafety` tool) | Dropped: not implemented due to time constraints; the rights-metadata gate covers safety instead |
| Torrent listing creation form | Dropped: not implemented due to time constraints |

## Repository

- Tag the final commit `final` and push the tag; grading uses that tag.
- Source of record: <https://github.com/JesusNevarez100/CSCI3021-Proj>
- No API keys, passwords, or compiled output are committed (`target/`, `.env`, and `data/` are ignored).
