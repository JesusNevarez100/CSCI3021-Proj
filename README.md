# Java Web Starter

A dependency-free Java 21 web application for CSCI 3021. It serves a browser page at `/` and a JSON API at `/api/hello`.

## Run it

From this folder:

```sh
./run.sh
```

Then open <http://localhost:8080> in a browser. Press `Ctrl+C` in the terminal to stop the server.

To use another port:

```sh
PORT=3000 ./run.sh
```

## Project layout

- `src/main/java/edu/nmt/web/Main.java` starts the web server and defines the routes.
- `src/main/resources/static/index.html` is the browser interface.
- `run.sh` compiles the Java source, copies the web resource, and starts the server.
- `build/` is generated when the project runs and is intentionally ignored by Git.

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

| Servlet | URL | HTTP Method | Agent Tool Implemented(planned) |
|---|---|---|---|
| `SearchTorrentServlet` | `/api/tools/torrents/search` | `GET` | Search for torrents using a search query |
| `GetTorrentServlet` | `/api/tools/torrents/{id}` | `GET` | Retrieve detailed information about a specific torrent |
| `SaveTorrentServlet` | `/api/tools/torrents/save` | `POST` | Save a torrent to the authenticated user's saved-torrent list |

### Project Contributions

#### Contributions: Juan De la Riva
At the time of the Project Milestone(11-13-26) I have implemented most of the Database related content involved in the project. This includes the database files(torrent.db), the tables that exist in the database, DatabaseConnection.java to connect to database, DatabaseConnectionTest.java to test the connection, and Torrent.java to represent torrent listing information. Additionally completed the minimum three Tool Endpoints in the form of GetTorrentServlet, SearchTorrentServlet, DatabaseConnection, and SaveTorrentServlet. 

#### Contributions: Aiden Dor

#### Contributions: Jesus Nevarez

### AI Tools Disclosure

The use of ChatGPT was used for the purposes of debugging and code clarification. 
