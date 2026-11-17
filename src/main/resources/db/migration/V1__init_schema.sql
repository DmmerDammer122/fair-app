-- V1: initial schema for the fair listing app (v1 scope: listings, stalls, contacts, images).
-- Flyway runs this once, automatically, when the Spring Boot app starts.

-- ===== Reference data =====
CREATE TABLE cities (
  id        SERIAL PRIMARY KEY,
  name      VARCHAR(80)  NOT NULL,
  state     VARCHAR(60)  NOT NULL,
  slug      VARCHAR(80)  UNIQUE NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE areas (
  id      SERIAL PRIMARY KEY,
  city_id INT NOT NULL REFERENCES cities(id),
  name    VARCHAR(100) NOT NULL,
  slug    VARCHAR(100) NOT NULL,
  UNIQUE (city_id, slug)
);

CREATE TABLE fair_categories (
  id         SMALLSERIAL PRIMARY KEY,
  name       VARCHAR(60) UNIQUE NOT NULL,
  slug       VARCHAR(60) UNIQUE NOT NULL,
  sort_order SMALLINT NOT NULL DEFAULT 0
);

-- ===== Organisers (the only users who log in) =====
CREATE TABLE organizers (
  id            BIGSERIAL PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  org_name      VARCHAR(150),
  email         VARCHAR(255) UNIQUE NOT NULL,
  phone         VARCHAR(13)  NOT NULL CHECK (phone ~ '^\+91[6-9][0-9]{9}$'),
  password_hash VARCHAR(255) NOT NULL,
  instagram     VARCHAR(100),
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ===== Venues (used by EXACT_VENUE fairs) =====
CREATE TABLE venues (
  id              BIGSERIAL PRIMARY KEY,
  area_id         INT NOT NULL REFERENCES areas(id),
  name            VARCHAR(150) NOT NULL,
  address_line    VARCHAR(250) NOT NULL,
  landmark        VARCHAR(150),
  pincode         CHAR(6) NOT NULL CHECK (pincode ~ '^[1-9][0-9]{5}$'),
  latitude        NUMERIC(9,6) NOT NULL CHECK (latitude  BETWEEN -90  AND 90),
  longitude       NUMERIC(9,6) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
  google_maps_url TEXT
);

-- ===== Fairs =====
CREATE TABLE fairs (
  id               BIGSERIAL PRIMARY KEY,
  organizer_id     BIGINT   NOT NULL REFERENCES organizers(id),
  city_id          INT      NOT NULL REFERENCES cities(id),
  area_id          INT      NOT NULL REFERENCES areas(id),
  fair_category_id SMALLINT NOT NULL REFERENCES fair_categories(id),
  title            VARCHAR(200) NOT NULL,
  description      TEXT,
  location_type    VARCHAR(12) NOT NULL
                   CHECK (location_type IN ('EXACT_VENUE','AREA_ONLY')),
  venue_id         BIGINT REFERENCES venues(id),
  entry_fee_paise  INT NOT NULL DEFAULT 0 CHECK (entry_fee_paise >= 0),
  status           VARCHAR(12) NOT NULL DEFAULT 'DRAFT'
                   CHECK (status IN ('DRAFT','PUBLISHED','CANCELLED')),
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT chk_fair_location CHECK (
       (location_type = 'EXACT_VENUE' AND venue_id IS NOT NULL)
    OR (location_type = 'AREA_ONLY'   AND venue_id IS NULL))
);
CREATE INDEX idx_fairs_city_status ON fairs (city_id, status);
CREATE INDEX idx_fairs_organizer   ON fairs (organizer_id);

CREATE TABLE fair_dates (
  id               BIGSERIAL PRIMARY KEY,
  fair_id          BIGINT NOT NULL REFERENCES fairs(id) ON DELETE CASCADE,
  event_date       DATE     NOT NULL,
  start_time       TIME     NOT NULL,
  duration_minutes SMALLINT NOT NULL CHECK (duration_minutes BETWEEN 30 AND 1440),
  starts_at        TIMESTAMP GENERATED ALWAYS AS (event_date + start_time) STORED,
  UNIQUE (fair_id, event_date, start_time)
);
CREATE INDEX idx_fair_dates_date ON fair_dates (event_date);

-- ===== Stall details (information only in v1) =====
CREATE TABLE stall_types (
  id               BIGSERIAL PRIMARY KEY,
  fair_id          BIGINT NOT NULL REFERENCES fairs(id) ON DELETE CASCADE,
  name             VARCHAR(100) NOT NULL,
  size             VARCHAR(30),
  price_paise      INT NOT NULL CHECK (price_paise >= 0),
  total_stalls     INT NOT NULL CHECK (total_stalls > 0),
  stalls_available INT NOT NULL,
  includes         VARCHAR(250),
  CHECK (stalls_available BETWEEN 0 AND total_stalls)
);
CREATE INDEX idx_stall_types_fair ON stall_types (fair_id);

-- ===== Contacts (public in v1) =====
CREATE TABLE fair_contacts (
  id           BIGSERIAL PRIMARY KEY,
  fair_id      BIGINT NOT NULL REFERENCES fairs(id) ON DELETE CASCADE,
  contact_name VARCHAR(100) NOT NULL,
  role         VARCHAR(30)  NOT NULL DEFAULT 'ORGANIZER'
               CHECK (role IN ('ORGANIZER','SETUP_COORDINATOR','ON_SITE_MANAGER')),
  phone        VARCHAR(13)  NOT NULL CHECK (phone ~ '^\+91[6-9][0-9]{9}$'),
  is_whatsapp  BOOLEAN NOT NULL DEFAULT true,
  is_primary   BOOLEAN NOT NULL DEFAULT false
);
CREATE INDEX idx_fair_contacts_fair ON fair_contacts (fair_id);
CREATE UNIQUE INDEX uq_fair_primary_contact ON fair_contacts (fair_id) WHERE is_primary;

-- ===== Images =====
CREATE TABLE fair_images (
  id            BIGSERIAL PRIMARY KEY,
  fair_id       BIGINT NOT NULL REFERENCES fairs(id) ON DELETE CASCADE,
  image_type    VARCHAR(12) NOT NULL CHECK (image_type IN ('COVER','GALLERY','VENUE')),
  url           TEXT NOT NULL,
  thumbnail_url TEXT,
  sort_order    SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_fair_images_fair ON fair_images (fair_id);
CREATE UNIQUE INDEX uq_fair_cover ON fair_images (fair_id) WHERE image_type = 'COVER';
