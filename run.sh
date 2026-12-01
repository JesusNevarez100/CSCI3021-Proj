#!/usr/bin/env sh
set -eu

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$PROJECT_DIR"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required. Install Docker Engine and the Docker Compose plugin first." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose v2 is required (docker compose)." >&2
  exit 1
fi

if [ ! -f .env ]; then
  cp .env.example .env
  HOST_UID=$(id -u)
  HOST_GID=$(id -g)
  sed -i "s/^PUID=.*/PUID=$HOST_UID/; s/^PGID=.*/PGID=$HOST_GID/" .env
fi
if grep -q '^QBITTORRENT_PASSWORD=replace-with-a-long-random-password$' .env; then
  if command -v openssl >/dev/null 2>&1; then
    GENERATED_PASSWORD=$(openssl rand -hex 24)
  else
    GENERATED_PASSWORD=$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')
  fi
  sed "s/^QBITTORRENT_PASSWORD=.*/QBITTORRENT_PASSWORD=$GENERATED_PASSWORD/" .env > .env.tmp
  mv .env.tmp .env
  echo "Generated a qBittorrent password and saved it in .env. Keep that file private."
fi

mkdir -p data
# Preserve the starter project's included database on first launch.
if [ ! -f data/torrent.db ] && [ -f database/torrent.db ]; then
  cp database/torrent.db data/torrent.db
  echo "Copied the existing SQLite database into ./data/torrent.db"
fi

printf '\nBuilding and starting OpenRelay services...\n'
docker compose up --build -d

printf '\nService status:\n'
docker compose ps
WEB_PORT_VALUE=$(sed -n 's/^WEB_PORT=//p' .env | tail -n 1)
QBT_PORT_VALUE=$(sed -n 's/^QBITTORRENT_WEB_PORT=//p' .env | tail -n 1)
WEB_PORT_VALUE=${WEB_PORT_VALUE:-8080}
QBT_PORT_VALUE=${QBT_PORT_VALUE:-8081}
printf '\nWebsite:       http://localhost:%s\n' "$WEB_PORT_VALUE"
printf 'qBittorrent:  http://localhost:%s (bound to localhost only)\n' "$QBT_PORT_VALUE"
printf '\nLogs: docker compose logs -f web qbittorrent\nStop: docker compose down (persistent data is retained)\n'
