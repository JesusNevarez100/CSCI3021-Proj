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
1. 
