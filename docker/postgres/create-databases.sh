#!/bin/sh
set -eu

# Each service gets its own database and its own login, and cannot open any other database.
# Postgres runs this only on an empty volume. After adding a service, run it again by hand:
#   docker compose exec postgres sh /docker-entrypoint-initdb.d/create-databases.sh
admin=${POSTGRES_USER:-postgres}

create_database() {
  name=$1
  password=$2
  exists=$(psql -tAc "SELECT 1 FROM pg_database WHERE datname = '$name'" --username "$admin")
  if [ "$exists" = 1 ]; then
    echo "$name is already there"
    return
  fi
  psql -v ON_ERROR_STOP=1 -v name="$name" -v password="$password" --username "$admin" <<'SQL'
CREATE ROLE :"name" LOGIN PASSWORD :'password';
CREATE DATABASE :"name" OWNER :"name";
REVOKE CONNECT ON DATABASE :"name" FROM PUBLIC;
SQL
}

create_database catalog "$CATALOG_DB_PASSWORD"
create_database inventory "$INVENTORY_DB_PASSWORD"
create_database orders "$ORDERS_DB_PASSWORD"
create_database payments "$PAYMENTS_DB_PASSWORD"
create_database notifications "$NOTIFICATIONS_DB_PASSWORD"
