-- V7: a short personal message (max 30 words) from the fair's organiser or a stall owner,
-- shown on the fair page, e.g. "Bring your own bags, and try the filter coffee at stall 12!"

ALTER TABLE fairs
  ADD COLUMN owner_note            VARCHAR(250),
  ADD COLUMN owner_note_author     VARCHAR(80),   -- e.g. 'Ananya, organiser' or 'Spice Corner stall'
  ADD COLUMN owner_note_updated_at TIMESTAMPTZ;

-- Backstop for the 30-word limit (the API checks it first and returns a friendly error).
ALTER TABLE fairs ADD CONSTRAINT chk_owner_note_max_30_words CHECK (
  owner_note IS NULL
  OR (length(trim(owner_note)) > 0
      AND array_length(regexp_split_to_array(trim(owner_note), '\s+'), 1) <= 30)
);

-- A note must say who wrote it.
ALTER TABLE fairs ADD CONSTRAINT chk_owner_note_has_author CHECK (
  owner_note IS NULL OR (owner_note_author IS NOT NULL AND length(trim(owner_note_author)) > 0)
);
