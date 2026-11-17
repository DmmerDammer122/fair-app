-- V3: (1) a hero image of a famous landmark for each city, with the credit its licence requires;
--     (2) guarantee that a fair's area belongs to the fair's city.

-- 1. City hero image ----------------------------------------------------------
ALTER TABLE cities
  ADD COLUMN hero_image_url    TEXT,
  ADD COLUMN hero_image_alt    VARCHAR(200),   -- what the photo shows (accessibility)
  ADD COLUMN hero_image_credit VARCHAR(300),   -- e.g. 'Photo: Author, CC BY-SA 4.0'
  ADD COLUMN hero_image_source TEXT;           -- link to the original / licence page

UPDATE cities SET
  hero_image_url    = 'https://thumb.wikimedia.org/wikipedia/commons/thumb/c/ce/Lighting_of_Vidhana_Soudha.jpg/1920px-Lighting_of_Vidhana_Soudha.jpg',
  hero_image_alt    = 'Vidhana Soudha, Bengaluru, lit up at night',
  hero_image_credit = 'Photo: Yashaswi.jayakumar, CC BY-SA 4.0, via Wikimedia Commons',
  hero_image_source = 'https://commons.wikimedia.org/wiki/File:Lighting_of_Vidhana_Soudha.jpg'
WHERE slug = 'bengaluru';

-- 2. A fair's area must be in the fair's city ---------------------------------
-- (id, city_id) is unique because id alone is; the extra constraint lets fairs reference the pair.
ALTER TABLE areas ADD CONSTRAINT uq_areas_id_city UNIQUE (id, city_id);

ALTER TABLE fairs
  ADD CONSTRAINT fk_fairs_area_in_city
  FOREIGN KEY (area_id, city_id) REFERENCES areas (id, city_id);
