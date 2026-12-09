#!/bin/sh
# Crée une base et un utilisateur par service (isolation des données entre microservices).
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<SQL
CREATE USER orders WITH PASSWORD '${ORDER_DB_PASSWORD}';
CREATE DATABASE orders OWNER orders;
CREATE USER billing WITH PASSWORD '${BILLING_DB_PASSWORD}';
CREATE DATABASE billing OWNER billing;
SQL
