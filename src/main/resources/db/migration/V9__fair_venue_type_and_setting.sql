-- What kind of place a fair is held at, and whether it is indoors or outdoors.
-- Stored on the fair (not the venue) so area-only fairs can show it too without revealing the exact spot.
-- Both optional: existing fairs simply show no tag until they are set.
ALTER TABLE fairs
  ADD COLUMN venue_type VARCHAR(20)
      CHECK (venue_type IN ('MALL','TECH_PARK','APARTMENT','BANQUET_HALL','OPEN_GROUND','COMMUNITY_HALL',
                            'HOTEL','EXHIBITION_CENTRE','PARK','SCHOOL_COLLEGE','OTHER')),
  ADD COLUMN setting VARCHAR(10)
      CHECK (setting IN ('INDOOR','OUTDOOR','BOTH'));
