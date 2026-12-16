#!/usr/bin/env bash
set -euo pipefail

BACKUP_DIR="${BACKUP_DIR:-./backups}"
STORAGE_ROOT="${STORAGE_ROOT:-./storage}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-estin_master}"
DB_USERNAME="${DB_USERNAME:-estin}"

stamp="$(date +%Y%m%d-%H%M%S)"
mkdir -p "$BACKUP_DIR"

PGPASSWORD="${DB_PASSWORD:-}" pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -Fc "$DB_NAME" \
    > "$BACKUP_DIR/db-$stamp.dump"

if [ -d "$STORAGE_ROOT" ]; then
    tar -czf "$BACKUP_DIR/documents-$stamp.tar.gz" -C "$STORAGE_ROOT" .
fi

find "$BACKUP_DIR" -type f \( -name 'db-*.dump' -o -name 'documents-*.tar.gz' \) -mtime +"$RETENTION_DAYS" -delete

echo "Backup completed: $BACKUP_DIR (db-$stamp.dump, documents-$stamp.tar.gz)"
