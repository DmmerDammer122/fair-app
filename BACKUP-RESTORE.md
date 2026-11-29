# Backups and restore

Where the data lives:
1. **Live database:** PostgreSQL on Supabase. Restarts, crashes and redeploys of the backend never touch it.
2. **Nightly backups:** an encrypted copy of the app's tables, made by GitHub Actions at 2:00 am India time and kept for **90 days**.
3. **Your PC (optional):** download any backup and keep it, or make one yourself with `scripts/backup-db.sh`.

Backups are encrypted (AES-256) with **your** passphrase, so they're safe even though the repository is public.
**Without the passphrase a backup cannot be restored**, so keep it in your password manager.

## One-time setup of the nightly backup

In GitHub, open the `fair-app` repository: **Settings → Secrets and variables → Actions → New repository secret**, and add:

| Name | Value |
|---|---|
| `DATABASE_URL` | Supabase **Session pooler** URL **with your database password**:<br>`postgresql://postgres.<project-id>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require` |
| `BACKUP_PASSPHRASE` | A long random secret. Make one in Git Bash with `openssl rand -base64 32` and save it in your password manager |

If the password has special characters like `@ : / ? #`, they must be written URL-encoded in `DATABASE_URL` (`@` → `%40`, `#` → `%23`).

Then check it works: **Actions → Nightly database backup → Run workflow**. After a minute the run turns green and has a `db-backup-…` file under **Artifacts**.

GitHub emails you if a nightly run fails. GitHub also pauses scheduled jobs in a repository with no commits for 60 days; it emails before that, and one click on **Enable workflow** turns it back on.

## Restore

You need Docker running and Git Bash. Restoring **replaces the app's tables** in the target database with the backup.
It is all or nothing: if anything goes wrong, the target stays exactly as it was. You're shown the target and asked to type `restore` first.

1. **Download the backup:** Actions → Nightly database backup → pick the run (date) → Artifacts → `db-backup-…`. Unzip it to get `fairapp-YYYY-MM-DD_HHMM.dump.enc`.
2. **Run the restore** from the `fair-app` folder, choosing where to restore to:

**Into your PC's Docker database** (safe for looking at old data; replaces your local data):
```bash
scripts/restore-db.sh ~/Downloads/fairapp-2026-12-01_0200.dump.enc "postgresql://fairapp:fairapp_dev_password@host.docker.internal:5433/fairapp"
```

**Back into the live Supabase database** (after a mistake or data loss):
```bash
scripts/restore-db.sh ~/Downloads/fairapp-2026-12-01_0200.dump.enc "postgresql://postgres.<project-id>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require"
```
Then restart the backend (Render: **Manual Deploy → Restart service**).

**Into a brand-new database** (e.g. a new Supabase project or another host): create the empty database, restore into it the same way, then point the backend's `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` at it.

Every changed or deleted record is restored to how it was at backup time; anything added after the backup is not in it.

## Manual backup at any time
```bash
export BACKUP_PASSPHRASE="your passphrase"
scripts/backup-db.sh "<database-url>"
```
Writes an encrypted file to `backups/` (ignored by Git, so it is never committed). Without `BACKUP_PASSPHRASE` the file is not encrypted: keep such files private.

## What a backup contains
All app tables (cities, areas, categories, organisers, venues, fairs, dates, stalls, contacts, images) and the Flyway migration history, so a restored database works with the backend straight away. Supabase's own internal schemas are not included and not touched.
