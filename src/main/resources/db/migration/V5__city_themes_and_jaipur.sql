-- V5: (1) each city gets a nickname and its own colour theme (page background + accent colour);
--     (2) add Jaipur, "The Pink City", with its areas and a landmark photo (Hawa Mahal).

-- 1. Nickname and theme --------------------------------------------------------
ALTER TABLE cities
  ADD COLUMN nickname          VARCHAR(60),
  ADD COLUMN theme_background  VARCHAR(7) CHECK (theme_background  ~ '^#[0-9a-fA-F]{6}$'),  -- page background
  ADD COLUMN theme_accent      VARCHAR(7) CHECK (theme_accent      ~ '^#[0-9a-fA-F]{6}$'),  -- buttons, highlights
  ADD COLUMN theme_accent_soft VARCHAR(7) CHECK (theme_accent_soft ~ '^#[0-9a-fA-F]{6}$'); -- badges, card tints

UPDATE cities SET nickname = 'The Garden City',
  theme_background = '#f3f8f1', theme_accent = '#2f7d4a', theme_accent_soft = '#dfeee2'
WHERE slug = 'bengaluru';

UPDATE cities SET nickname = 'The Capital City',
  theme_background = '#fbf5ef', theme_accent = '#a8432a', theme_accent_soft = '#f5e1d6'
WHERE slug = 'delhi';

-- 2. Jaipur ---------------------------------------------------------------------
INSERT INTO cities (name, state, slug, is_active, nickname,
                    theme_background, theme_accent, theme_accent_soft,
                    hero_image_url, hero_image_alt, hero_image_credit, hero_image_source)
VALUES ('Jaipur', 'Rajasthan', 'jaipur', true, 'The Pink City',
        '#fdf1f4', '#c2416b', '#fadbe5',
        'https://thumb.wikimedia.org/wikipedia/commons/thumb/4/41/East_facade_Hawa_Mahal_Jaipur_from_ground_level_%28July_2022%29_-_img_01.jpg/1920px-East_facade_Hawa_Mahal_Jaipur_from_ground_level_%28July_2022%29_-_img_01.jpg',
        'Hawa Mahal, the pink sandstone Palace of Winds in Jaipur',
        'Photo: Chainwit., CC BY-SA 4.0, via Wikimedia Commons',
        'https://commons.wikimedia.org/wiki/File:East_facade_Hawa_Mahal_Jaipur_from_ground_level_(July_2022)_-_img_01.jpg');

INSERT INTO areas (city_id, name, slug)
SELECT c.id, a.name, a.slug
FROM cities c
CROSS JOIN (VALUES
  ('Old City (Pink City)', 'old-city'),
  ('C-Scheme',             'c-scheme'),
  ('Malviya Nagar',        'malviya-nagar'),
  ('Vaishali Nagar',       'vaishali-nagar'),
  ('Raja Park',            'raja-park'),
  ('Mansarovar',           'mansarovar'),
  ('Jawahar Nagar',        'jawahar-nagar'),
  ('Amer',                 'amer')
) AS a(name, slug)
WHERE c.slug = 'jaipur';
