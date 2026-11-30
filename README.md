# Torrent Website with Agentic AI

A Java web application for searching, retrieving, and saving torrents with an AI-powered agentic system. Built for CSCI 3021.

## Team Members

- Juan De la Riva
- Aiden Dor
- Jesus Nevarez

## Deployed URL

http://localhost:8080/TorrentWebsite (local development)

## Test Account

- Username: testuser
- Password: testpass123

## Database and Tool

- **Database:** SQLite
- **Tool:** DB Browser for SQLite

## Setup and Run Instructions

### Prerequisites

- Java 21 or higher
- Maven 3.6 or higher

### Database Configuration

The project uses SQLite as its relational database. SQLite stores data in a local database file, so no database host, port, username, or password is required for the database itself.

- **Database system:** SQLite
- **Database name:** torrent.db
- **Database file location:** `database/torrent.db` within the project
- **JDBC driver:** Xerial SQLite JDBC (`org.xerial:sqlite-jdbc`)

### JDBC Connection Details

The database connection is established through `DatabaseConnection.java`, which is responsible for creating JDBC connections and enabling SQLite foreign-key enforcement.

### API Keys and External Services

#### LLM API Key (Google Gemini)

The project uses Google Gemini as the LLM provider for the agentic AI functionality.

**API key priority (highest to lowest):**
1. **Environment variable:** `GEMINI_API_KEY`
2. **Config file:** `config/api_config.json`

To configure:

1. Create a `config/api_config.json` file (see example below)
2. Or set the `GEMINI_API_KEY` environment variable

**Example config/api_config.json:**
```json
{
    "gemini_api_key": "YOUR_GEMINI_API_KEY_HERE",
    "api_base_url": "http://localhost:8080",
    "agent": {
        "max_steps": 10
    }
}
```

**Important:** Never commit API keys or passwords to the repository. The `.gitignore` file excludes:
- `*.key`, `*.api`, `api.key`
- `api_config.json`, `config/credentials.json`
- Build output (`target/`, `build/`)

### Running the Application

#### Option 1: Using Jetty Maven Plugin (Recommended for development)

```sh
mvn jetty:run
```

Then open <http://localhost:8080/TorrentWebsite> in a browser.

#### Option 2: Using Apache Tomcat

```sh
mvn clean package
cp target/TorrentWebsite.war /var/lib/tomcat/webapps/
sudo systemctl restart tomcat
```

### Agent Setup

To enable the agentic AI functionality:

1. Set your Gemini API key via environment variable or config file (see above)
2. The agent can be accessed at `/WEB-INF/views/agent.jsp`
3. Test with: "Find Ubuntu Linux torrents and save the top one"

## Project layout

- `src/main/java/edu/nmt/web/` - Main source code
- `src/main/webapp/` - Web resources and JSPs
- `database/` - SQLite database file
- `config/` - Configuration files (not in repository)

## Documentation
### Database Schema

The main database that contains all the tables used by the web program is `torrents.db`. In this database, it contains three tables: `users`, `torrents`, and `agent_log`. 

The `agent_log` table will record activity performed by the AI agent. It will store information such as the log ID, associated user ID, tool name, agent input, agent output, and timestamp. This information will help track the agent's actions and provide a record for debugging and monitoring its behavior.

The `users` table will store user account information, including a unique user ID, username, email address, hashed password, account creation date, and account status. Each user will be assigned a role that determines their permissions within the website.

The `torrents` table will store information about individual torrent listings. This includes the listing ID, title, description, category, file size, info hash, magnet URI, source URL, verification status, and creation date.


## Documentation
### Database
Database Choice: SQLite

Tool: DB Browser for SQLite

Schema: 

The main database that contains all the tables used by the web program is torrents.db. In this database, it contains three tables: users, torrents, and agent_log. 

The agent_log table will record activity performed by the AI agent. It will store information such as the log ID, associated user ID, tool name, agent input, agent output, and timestamp. This information will help track the agent's actions and provide a record for debugging and monitoring its behavior.

The users table will store user account information, including a unique user ID, username, email address, hashed password, account creation date, and account status. Each user will be assigned a role that determines their permissions within the website.

The torrents table will store information about individual torrent listings. This includes the listing ID, title, description, category, file size, info hash, magnet URI, source URL, verification status, and creation date.


### JDBC Connection Details
#### How to Run the Backend

The backend is developed using Java 21, Maven, Apache Tomcat 11, and SQLite. The application is packaged as a WAR file using Maven and deployed to an Apache Tomcat server.

#### Database and JDBC Configuration

The project uses SQLite as its relational database. Unlike a traditional database server, SQLite stores its data in a local database file, so no database host, port, username, or password is required.

- Database system: SQLite
- Database name: torrent.db
- Database file location: database/torrent.db within the project (the application currently uses an absolute filesystem path configured in DatabaseConnection.java).
- JDBC driver: Xerial SQLite JDBC (org.xerial:sqlite-jdbc)
- JDBC URL: jdbc:sqlite:/absolute/path/to/torrent.db

Database password: Not applicable. SQLite does not require a database password in the current configuration.

The database connection is established through the DatabaseConnection.java class, which is responsible for creating JDBC connections and enabling SQLite foreign-key enforcement.

#### Backend Deployment

The project uses Maven to build the application into a WAR file. The resulting TorrentWebsite.war file is deployed to the Apache Tomcat webapps directory. Tomcat hosts the application and handles incoming servlet requests.

#### API Keys and External Services

The project will use Google Gemini as the intended LLM provider for the agentic AI functionality. The API integration and configuration must be documented separately once implemented.

LLM provider: Google Gemini (planned).

API key location: To be specified once implemented. 

### Table of Servlets, URL's, HTTP methods, and Agent Tools

| Servlet | URL | HTTP Method | Agent Tool Implemented |
|---|---|---|---|
| `SearchTorrentServlet` | `/api/tools/torrents/search` | `GET` | Search for torrents using a search query |
| `GetTorrentServlet` | `/api/tools/torrents/{id}` | `GET` | Retrieve detailed information about a specific torrent |
| `SaveTorrentServlet` | `/api/tools/torrents/save` | `POST` | Save a torrent to the authenticated user's saved-torrent list |
| `AgenticAiController` | `/api/agent/execute` | `POST` | Execute agentic AI plan-act-observe loop |
| `CheckTorrentSafetyServlet` | `/api/tools/safety/check` | `POST` | Check if torrent is safe using LLM analysis |

### Servlet Details

#### AgenticAiController (`/api/agent/execute`)
- **HTTP Method:** POST
- **Agent Tool:** Full plan-act-observe loop with tool execution
- **Description:** Accepts a user request and executes the agentic AI workflow, calling the three tool endpoints (search, get, save) as needed

#### CheckTorrentSafetyServlet (`/api/tools/safety/check`)
- **HTTP Method:** POST
- **Agent Tool:** Safety analysis using LLM
- **Description:** Analyzes torrent information to determine if it's safe for users

### Project Contributions

#### Contributions: Juan De la Riva
At the time of the Project Milestone (11-13-26) I have implemented most of the Database related content involved in the project. This includes the database files (torrent.db), the tables that exist in the database, DatabaseConnection.java to connect to database, DatabaseConnectionTest.java to test the connection, and Torrent.java to represent torrent listing information. Additionally completed the minimum three Tool Endpoints in the form of GetTorrentServlet, SearchTorrentServlet, DatabaseConnection, and SaveTorrentServlet.

**Current Contributions:** Updated README with project documentation and deliverable tracking.

#### Contributions: Aiden Dor
**Current Contributions:** Implemented ConfigLoader utility class for API key and base URL configuration management. Integrated ConfigLoader into AgenticAiService and GeminiClient classes.

#### Contributions: Jesus Nevarez
**Current Contributions:** Implemented AgenticAiService with plan-act-observe loop, CheckTorrentSafetyServlet for LLM-based safety analysis, and updated the project to use Jetty Maven Plugin for development server.

### Commit Range (Prior Work)

Prior work from the frozen baseline to the final tag can be viewed at: 
[View Commit History](https://github.com/JesusNevarez100/CSCI3021-Proj/commits/main)

## GitHub Deliverables

This repository contains the final implementation for CSCI 3021.

### Tagging
The final commit is tagged as `final`. To checkout the final version:
```sh
git fetch --tags
git checkout final
```

### Collaborators
All team members are listed as collaborators:
- JesusNevarez100 (Jesus Nevarez)
- [Add Aiden Dor's GitHub handle]
- [Add Juan De la Riva's GitHub handle]

Instructor added as collaborator for grading purposes.

### AI Tools Disclosure

The use of ChatGPT was used for the purposes of debugging and code clarification. 
