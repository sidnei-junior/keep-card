#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
mkdir -p backups

file="backups/keepcard-$(date -u +%Y%m%dT%H%M%SZ).sql.gz"
docker compose exec -T postgres pg_dump --username keepcard --clean --if-exists keepcard | gzip > "$file.tmp"
mv "$file.tmp" "$file"

find backups -name 'keepcard-*.sql.gz' -mtime +"${BACKUP_RETENTION_DAYS:-14}" -delete
