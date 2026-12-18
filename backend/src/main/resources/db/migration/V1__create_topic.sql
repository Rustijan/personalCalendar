-- News topics a user can choose as interests (spec, section 9.2).
-- The code is used by the program; the name is shown in the interface.
CREATE TABLE topic (
    code     VARCHAR(32)  PRIMARY KEY,
    name     VARCHAR(64)  NOT NULL UNIQUE,
    position SMALLINT     NOT NULL UNIQUE
);

INSERT INTO topic (code, name, position) VALUES
    ('TECH',      'Технологии и медиа', 1),
    ('SCIENCE',   'Наука',              2),
    ('BUSINESS',  'Экономика и бизнес', 3),
    ('SPORT',     'Спорт',              4),
    ('CULTURE',   'Культура',           5),
    ('TRAVEL',    'Путешествия',        6),
    ('WORLD',     'В мире',             7),
    ('SOCIETY',   'Общество',           8),
    ('LIFESTYLE', 'Стиль жизни',        9),
    ('AUTO',      'Авто',               10);
