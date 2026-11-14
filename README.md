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


### Table of Servlets, URL's, HTTP methods, and Agent Tools


### Project Contributions

#### Contributions: Juan De la Riva
At the time of the Project Milestone(11-13-26) I have implemented most of the Database related content involved in the project. This includes the database files(torrent.db), the tables that exist in the database, DatabaseConnection.java to connect to database, DatabaseConnectionTest.java to test the connection, and Torrent.java to represent torrent listing information. 

#### Contributions: Aiden Dor

#### Contributions: Jesus Nevarez

### AI Tools Disclosure

The use of ChatGPT was used for the purposes of debugging and code clarification. 
