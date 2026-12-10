-- Cinema contract fields (openingHours, mapUrl). Nullable so existing inserts keep working.
-- is_seed marks cinema and genre seed rows; V1 has the flag on rooms, movies and snacks only.
-- sort_order keeps each movie's genre list in seed order.

ALTER TABLE cinemas
    ADD COLUMN opening_hours text,
    ADD COLUMN map_url text,
    ADD COLUMN is_seed boolean NOT NULL DEFAULT false;

ALTER TABLE genres
    ADD COLUMN is_seed boolean NOT NULL DEFAULT false;

ALTER TABLE movie_genres
    ADD COLUMN sort_order integer NOT NULL DEFAULT 0;
