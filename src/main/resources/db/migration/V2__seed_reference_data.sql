-- V2: reference data. Edit the city and areas to match your launch city before first run.

INSERT INTO fair_categories (name, slug, sort_order) VALUES
  ('Flea Market',          'flea-market',     1),
  ('Food Festival',        'food-festival',   2),
  ('Handicraft & Artisan', 'handicraft',      3),
  ('Farmers & Organic',    'farmers-market',  4),
  ('Festive Mela',         'festive-mela',    5),
  ('Thrift & Vintage',     'thrift',          6),
  ('Night Market',         'night-market',    7),
  ('Plant & Garden',       'plant-market',    8),
  ('Art & Design',         'art-design',      9),
  ('Book Fair',            'book-fair',      10),
  ('Kids & Family',        'kids-family',    11),
  ('Wellness & Lifestyle', 'wellness',       12);

-- Launch city (example: replace with yours)
INSERT INTO cities (name, state, slug) VALUES ('Bengaluru', 'Karnataka', 'bengaluru');

INSERT INTO areas (city_id, name, slug)
SELECT c.id, a.name, a.slug
FROM cities c
CROSS JOIN (VALUES
  ('Indiranagar',     'indiranagar'),
  ('Koramangala',     'koramangala'),
  ('HSR Layout',      'hsr-layout'),
  ('Jayanagar',       'jayanagar'),
  ('Whitefield',      'whitefield'),
  ('Malleshwaram',    'malleshwaram'),
  ('JP Nagar',        'jp-nagar'),
  ('Hebbal',          'hebbal')
) AS a(name, slug)
WHERE c.slug = 'bengaluru';
