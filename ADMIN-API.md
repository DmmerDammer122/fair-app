# Admin API: keeping fair listings up to date

Every admin request needs the header `X-Admin-Key`.
- Local dev (`dev` profile): the key is `dev-admin-key`.
- Production: set the environment variable `ADMIN_API_KEY` to a long random secret. If it isn't set, the admin API is disabled (403).

Each call returns the fair's full details **as visitors will now see them**, including `status`, `phase` and the dates.

## How a fair's state is decided

| Layer | Values | Stored? |
|---|---|---|
| Manual `status` (you set it) | `PUBLISHED` (active), `POSTPONED`, `CANCELLED`, `CLOSED`, `DRAFT` (hidden) | Yes |
| Time-based `phase` (automatic) | `UPCOMING`, `HAPPENING_NOW`, `ENDED`, worked out from each date's start time + duration | No: computed on every request, so it never goes stale |

**Shown state:** `POSTPONED` / `CANCELLED` / `CLOSED` if set manually, otherwise the time-based phase.
Ended fairs drop off the listings automatically, but their pages still work and say "This fair has ended".

## Commands (Git Bash / Linux / macOS)

### See a fair's current state (includes drafts)
```bash
curl -s http://localhost:8080/api/admin/fairs/1002 -H "X-Admin-Key: dev-admin-key"
```

### Change status by fair id
```bash
# Postpone, with a note shown to visitors
curl -s -X PATCH http://localhost:8080/api/admin/fairs/1002/status \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"status":"POSTPONED","note":"Postponed due to heavy rain, new date soon"}'

# Cancel
curl -s -X PATCH http://localhost:8080/api/admin/fairs/1002/status \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"status":"CANCELLED","note":"Cancelled by the organiser"}'

# Close (e.g. stall bookings closed or ended early)
curl -s -X PATCH http://localhost:8080/api/admin/fairs/1002/status \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"status":"CLOSED","note":"All stalls booked"}'

# Back to active (note is cleared when omitted or blank)
curl -s -X PATCH http://localhost:8080/api/admin/fairs/1002/status \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"status":"PUBLISHED"}'

# Hide from the public
curl -s -X PATCH http://localhost:8080/api/admin/fairs/1002/status \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"status":"DRAFT"}'
```

### Change dates: start time + approximate duration
Replaces **all** dates of the fair. Times are local India time. `durationMinutes` must be 30–1440.
```bash
curl -s -X PUT http://localhost:8080/api/admin/fairs/1002/dates \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"dates":[
        {"eventDate":"2026-12-20","startTime":"16:00","durationMinutes":300},
        {"eventDate":"2026-12-21","startTime":"11:00","durationMinutes":480}
      ]}'
```
Typical "postponed, then rescheduled" flow: set new dates with the command above, then set the status back to `PUBLISHED`.

### Owner's note: a short message (max 30 words) from the organiser or a stall owner
Shown on the fair page as a quote, with who wrote it. Extra spaces and line breaks are tidied automatically.
```bash
# Set or replace the note
curl -s -X PUT http://localhost:8080/api/admin/fairs/1001/owner-note \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"note":"Bring your own cloth bags! Our vinyl corner has 2,000+ records this time.","author":"Ananya, organiser"}'

# A stall owner's note
curl -s -X PUT http://localhost:8080/api/admin/fairs/1011/owner-note \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"note":"Third generation Sanganeri block printers. Come watch us print live!","author":"Rangrez Prints, stall 7"}'

# Remove the note
curl -s -X DELETE http://localhost:8080/api/admin/fairs/1001/owner-note -H "X-Admin-Key: dev-admin-key"
```
Rules: `note` 1–30 words (and at most 250 characters), `author` required (at most 80 characters).
Over 30 words returns 400 with `"detail":"Note is 31 words; the limit is 30 words"`.

## Windows PowerShell
PowerShell's `curl` is a different command, so use `curl.exe` and escape quotes, or use `Invoke-RestMethod`:
```powershell
Invoke-RestMethod -Method Patch -Uri http://localhost:8080/api/admin/fairs/1002/status `
  -Headers @{ "X-Admin-Key" = "dev-admin-key" } -ContentType "application/json" `
  -Body '{"status":"POSTPONED","note":"Postponed due to rain"}'
```

## Responses
| Code | Meaning |
|---|---|
| 200 | Updated; body is the fair's details |
| 400 | Invalid input (unknown status, duration outside 30–1440, duplicate date + start time, note over 30 words, missing fields). The `detail` field says what was wrong |
| 401 | Missing or wrong `X-Admin-Key` |
| 403 | Admin API disabled (no `ADMIN_API_KEY` configured) |
| 404 | No fair with that id |

## Public read endpoints (no key)
| Endpoint | Returns |
|---|---|
| `GET /api/home?limit=6` | `happeningNow` and `upcoming` fairs across all cities |
| `GET /api/cities/{city}/fairs?category=&area=` | Live + upcoming fairs in a city, happening-now first |
| `GET /api/fairs/{id}` | Any non-draft fair, including ended / postponed / cancelled |
