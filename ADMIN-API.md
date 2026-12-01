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

### Create a new fair
Everything in one request. If any part is invalid, **nothing** is saved and `detail` says what to fix.
Put the JSON in a file (easier to edit) and send it:
```bash
curl -s -X POST http://localhost:8080/api/admin/fairs \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  --data @new-fair.json
```
`new-fair.json`, an exact-venue fair:
```json
{
  "city": "bengaluru",
  "area": "koramangala",
  "category": "art-design",
  "title": "Koramangala Makers Weekend",
  "description": "Local illustrators, potters and print makers.",
  "locationType": "EXACT_VENUE",
  "venue": {
    "name": "Courtyard Koramangala",
    "addressLine": "80 Feet Road, 4th Block",
    "landmark": "Opposite the park",
    "pincode": "560034",
    "latitude": 12.934500,
    "longitude": 77.626600,
    "googleMapsUrl": "https://maps.app.goo.gl/..."
  },
  "entryFeePaise": 0,
  "organizer": { "name": "Ananya Rao", "orgName": "Makers Collective", "email": "ananya@example.com",
                 "phone": "98450 12345", "instagram": "@makerscollective" },
  "dates": [ { "eventDate": "2026-12-12", "startTime": "11:00", "durationMinutes": 420 },
             { "eventDate": "2026-12-13", "startTime": "11:00", "durationMinutes": 420 } ],
  "contacts": [ { "name": "Ananya", "phone": "98450 12345" },
                { "name": "Ravi", "role": "SETUP_COORDINATOR", "phone": "97400 11111", "whatsapp": false } ],
  "stalls": [ { "name": "Standard", "size": "6x6 ft", "pricePaise": 120000, "totalStalls": 25,
                "stallsAvailable": 25, "includes": "1 table, 2 chairs" } ],
  "images": [ { "type": "COVER", "url": "https://example.com/cover.jpg" } ],
  "ownerNote": { "note": "First makers weekend of the season, come say hi!", "author": "Ananya, organiser" }
}
```
Returns **201** with the fair's details; the new id is in `"id"` (and the `Location` header). The page is then at `/fairs/<id>`.

**An area-only fair:** set `"locationType": "AREA_ONLY"` and leave out `venue`. Visitors see only the area and call the organiser for the exact place.

| Field | Required | Notes |
|---|---|---|
| `city`, `area`, `category` | yes | Slugs, see the lists below. The area must be in that city |
| `title` | yes | Up to 200 characters |
| `description` | no | Up to 2000 characters |
| `locationType` | yes | `EXACT_VENUE` (needs `venue`) or `AREA_ONLY` (no `venue`) |
| `venue.latitude` / `longitude` | for exact venue | In Google Maps, right-click the spot and click the numbers to copy them |
| `entryFeePaise` | no | Default 0 (free). ₹50 = `5000` |
| `status` | no | Default `PUBLISHED` (visible straight away). Use `DRAFT` to prepare it hidden |
| `organizer` | yes | `name` and `phone` required. Same `email` as an existing organiser reuses that organiser |
| `dates` | yes | 1–31 dates, local India time, `durationMinutes` 30–1440 |
| `contacts` | yes | 1–5. `role` defaults to `ORGANIZER`, `whatsapp` to `true`. The first is primary unless one has `"primary": true` |
| `stalls` | no | Up to 10 kinds. Prices in paise (₹1,200 = `120000`). `stallsAvailable` ≤ `totalStalls` |
| `images` | no | Up to 12 `https://` links; types `COVER` (max 1, shown on the card), `GALLERY`, `VENUE` |
| `ownerNote` | no | Max 30 words, with `author` |

**Phone numbers** can be written as `98450 12345`, `+91 98450 12345` or `098450-12345`; they are stored as `+919845012345`.

**Categories:** `flea-market`, `food-festival`, `handicraft`, `farmers-market`, `festive-mela`, `thrift`, `night-market`, `plant-market`, `art-design`, `book-fair`, `kids-family`, `wellness`

**Areas:**
- `bengaluru`: `indiranagar`, `koramangala`, `jayanagar`, `hsr-layout`, `whitefield`, `jp-nagar`, `malleshwaram`, `hebbal`
- `delhi`: `connaught-place`, `hauz-khas`, `lajpat-nagar`, `saket`, `chandni-chowk`, `karol-bagh`, `dwarka`, `vasant-kunj`
- `jaipur`: `old-city`, `c-scheme`, `malviya-nagar`, `vaishali-nagar`, `raja-park`, `mansarovar`, `jawahar-nagar`, `amer`

(Also available from `GET /api/fair-categories` and `GET /api/cities/{city}/areas`.)

**On the live site:** replace `http://localhost:8080` with your Render address, and `dev-admin-key` with your real `ADMIN_API_KEY`.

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

### Kind of place and indoor / outdoor
Shown as tags on fair cards and the fair page; visitors can filter the city page by Indoor / Outdoor.
Safe for `AREA_ONLY` fairs too: it reveals no address.
```bash
# Set both (either can be left out or null to clear it)
curl -s -X PUT http://localhost:8080/api/admin/fairs/1001/place \
  -H "Content-Type: application/json" -H "X-Admin-Key: dev-admin-key" \
  -d '{"venueType":"MALL","setting":"INDOOR"}'
```
`venueType`: `MALL`, `TECH_PARK`, `APARTMENT`, `BANQUET_HALL`, `OPEN_GROUND`, `COMMUNITY_HALL`, `HOTEL`,
`EXHIBITION_CENTRE`, `PARK`, `SCHOOL_COLLEGE`, `OTHER`.
`setting`: `INDOOR`, `OUTDOOR` or `BOTH` (a `BOTH` fair shows up under both filters).
Both can also be given when creating a fair (`"venueType"` and `"setting"` in the POST body).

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
| 201 | Fair created; body is its details |
| 400 | Invalid input (missing or invalid fields, unknown city/area/category, invalid phone, duration outside 30–1440, duplicate date + start time, note over 30 words). The `detail` field says what was wrong, listing every invalid field |
| 401 | Missing or wrong `X-Admin-Key` |
| 403 | Admin API disabled (no `ADMIN_API_KEY` configured) |
| 404 | No fair with that id |

## Public read endpoints (no key)
| Endpoint | Returns |
|---|---|
| `GET /api/home?limit=6` | `happeningNow` and `upcoming` fairs across all cities |
| `GET /api/cities/{city}/fairs?category=&area=` | Live + upcoming fairs in a city, happening-now first |
| `GET /api/fairs/{id}` | Any non-draft fair, including ended / postponed / cancelled |
