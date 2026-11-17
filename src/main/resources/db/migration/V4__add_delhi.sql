-- V4: add Delhi as a second live city, with its areas and a landmark photo (India Gate).

INSERT INTO cities (name, state, slug, is_active,
                    hero_image_url, hero_image_alt, hero_image_credit, hero_image_source)
VALUES ('Delhi', 'Delhi', 'delhi', true,
        'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/3b/India_Gate_front.jpg/1920px-India_Gate_front.jpg',
        'India Gate, New Delhi',
        'Photo: AKS.9955, CC BY-SA 4.0, via Wikimedia Commons',
        'https://commons.wikimedia.org/wiki/File:India_Gate_front.jpg');

INSERT INTO areas (city_id, name, slug)
SELECT c.id, a.name, a.slug
FROM cities c
CROSS JOIN (VALUES
  ('Connaught Place', 'connaught-place'),
  ('Hauz Khas',       'hauz-khas'),
  ('Lajpat Nagar',    'lajpat-nagar'),
  ('Saket',           'saket'),
  ('Chandni Chowk',   'chandni-chowk'),
  ('Karol Bagh',      'karol-bagh'),
  ('Dwarka',          'dwarka'),
  ('Vasant Kunj',     'vasant-kunj')
) AS a(name, slug)
WHERE c.slug = 'delhi';
