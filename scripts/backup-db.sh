#!/usr/bin/env bash
# Backs up the app's tables (the "public" schema) to a file you can restore later with restore-db.sh.
#
#   scripts/backup-db.sh "<database-url>" [output-folder]
#
# <database-url> is a postgresql:// URL, e.g. Supabase's Session pooler URL with your password, or for the
# local Docker database:  postgresql://fairapp:fairapp_dev_password@host.docker.internal:5433/fairapp
# If BACKUP_PASSPHRASE is set, the file is encrypted (AES-256) and ends in .dump.enc.
# Needs only Docker (pg_dump runs inside the official postgres:17 image) and openssl for encryption.
set -euo pipefail

URL="${1:?Usage: scripts/backup-db.sh \"<database-url>\" [output-folder]}"
OUT="${2:-backups}"
mkdir -p "$OUT"
FILE="$OUT/fairapp-$(date +%Y-%m-%d_%H%M).dump"

# The URL is passed as an environment variable so the password never appears in the command line.
docker run --rm -e PGURL="$URL" postgres:17 \
  sh -c 'pg_dump "$PGURL" --format=custom --schema=public --no-owner --no-privileges' > "$FILE"

if [ -n "${BACKUP_PASSPHRASE:-}" ]; then
  openssl enc -aes-256-cbc -pbkdf2 -iter 200000 -salt -pass env:BACKUP_PASSPHRASE -in "$FILE" -out "$FILE.enc"
  rm "$FILE"
  FILE="$FILE.enc"
fi
echo "Backup written: $FILE ($(du -h "$FILE" | cut -f1))"
