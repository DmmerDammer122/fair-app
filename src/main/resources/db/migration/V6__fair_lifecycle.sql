-- V6: fair lifecycle.
-- Two layers decide what visitors see:
--   1. MANUAL status (stored, set by an admin/organiser by fair id):
--        DRAFT (hidden) | PUBLISHED (active) | POSTPONED | CANCELLED | CLOSED
--      plus an optional note ("Postponed due to rain") and when it was last changed.
--   2. TIME-BASED phase (never stored, so it can never go stale), computed from each date's
--      start time + duration: UPCOMING | HAPPENING_NOW | ENDED.
-- Displayed state = manual status when POSTPONED/CANCELLED/CLOSED, otherwise the time-based phase.

-- 1. Manual status values, note and change time
ALTER TABLE fairs DROP CONSTRAINT fairs_status_check;
ALTER TABLE fairs ADD CONSTRAINT fairs_status_check
  CHECK (status IN ('DRAFT', 'PUBLISHED', 'POSTPONED', 'CANCELLED', 'CLOSED'));

ALTER TABLE fairs
  ADD COLUMN status_note       VARCHAR(200),
  ADD COLUMN status_updated_at TIMESTAMPTZ;

UPDATE fairs SET status_updated_at = created_at;
ALTER TABLE fairs ALTER COLUMN status_updated_at SET NOT NULL,
                  ALTER COLUMN status_updated_at SET DEFAULT now();

-- 2. Each date's end time, derived from start + duration, so "happening now" / "ended" are simple range checks
ALTER TABLE fair_dates
  ADD COLUMN ends_at TIMESTAMP GENERATED ALWAYS AS
             (event_date + start_time + duration_minutes * INTERVAL '1 minute') STORED;

CREATE INDEX idx_fair_dates_ends_at ON fair_dates (ends_at);
