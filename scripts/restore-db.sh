#!/usr/bin/env bash
# Restores a backup made by backup-db.sh (or the nightly GitHub job) into a database.
#
#   scripts/restore-db.sh <backup-file> "<target-database-url>"
#
# WARNING: replaces the app's tables in the target database with the backup's contents.
# It runs as one transaction: if anything fails, the target is left exactly as it was.
# For .dump.enc files you are asked for the backup passphrase (or set BACKUP_PASSPHRASE).
set -euo pipefail

FILE="${1:?Usage: scripts/restore-db.sh <backup-file> \"<target-database-url>\"}"
URL="${2:?Usage: scripts/restore-db.sh <backup-file> \"<target-database-url>\"}"
[ -f "$FILE" ] || { echo "No such file: $FILE" >&2; exit 1; }

# Show where we're restoring to, without the password.
TARGET=$(printf '%s' "$URL" | sed -E 's#^(postgres(ql)?://[^:/@]+)(:[^@]*)?@#\1@#')
echo "About to REPLACE all app tables in: $TARGET"
echo "with the contents of:              $FILE"
if [ "${RESTORE_CONFIRM:-}" != "restore" ]; then
  read -r -p "Type 'restore' to continue: " answer
  [ "$answer" = "restore" ] || { echo "Cancelled; nothing was changed."; exit 1; }
fi

PLAIN="$FILE"
if [[ "$FILE" == *.enc ]]; then
  if [ -z "${BACKUP_PASSPHRASE:-}" ]; then
    read -r -s -p "Backup passphrase: " BACKUP_PASSPHRASE; echo
    export BACKUP_PASSPHRASE
  fi
  PLAIN="$(mktemp)"
  trap 'rm -f "$PLAIN"' EXIT
  openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -pass env:BACKUP_PASSPHRASE -in "$FILE" -out "$PLAIN" \
    || { echo "Could not decrypt: wrong passphrase?" >&2; exit 1; }
fi

# Restores the app's tables only: the "public" schema itself is left in place (on Supabase it carries
# Supabase's own settings, so it must not be dropped and recreated).
# The backup is turned into SQL and run by psql in ONE transaction (all or nothing). Settings that only newer
# PostgreSQL versions understand (transaction_timeout, from version 17) are dropped, so restoring into
# PostgreSQL 15 or 16 works too.
docker run --rm -i -e PGURL="$URL" postgres:17 sh -c '
  set -e
  cat > /tmp/backup.dump
  pg_restore --list /tmp/backup.dump | grep -vE " SCHEMA - public | COMMENT - SCHEMA public " > /tmp/items
  pg_restore --use-list=/tmp/items --clean --if-exists --no-owner --no-privileges --file=/tmp/restore.sql /tmp/backup.dump
  grep -v "^SET transaction_timeout" /tmp/restore.sql > /tmp/restore-compatible.sql
  psql "$PGURL" --quiet --single-transaction --set=ON_ERROR_STOP=1 --file=/tmp/restore-compatible.sql > /dev/null' < "$PLAIN"
echo "Restore finished. Restart the backend so it reconnects cleanly."
