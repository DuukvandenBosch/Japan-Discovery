-- The full Wanderlist domain: places, bucket list, collections, trips, visits,
-- reviews, photos and suggestions.

-- ---------------------------------------------------------------------------
-- Profiles
-- ---------------------------------------------------------------------------
ALTER TABLE app_user
    ADD COLUMN bio            varchar(300) NOT NULL DEFAULT '',
    ADD COLUMN profile_public boolean      NOT NULL DEFAULT true;

-- ---------------------------------------------------------------------------
-- Categories: a small fixed taxonomy (not content). Provider place types map onto it.
-- ---------------------------------------------------------------------------
CREATE TABLE category (
    id         smallint    PRIMARY KEY,
    slug       varchar(40) NOT NULL UNIQUE,
    name       varchar(60) NOT NULL,
    sort_order smallint    NOT NULL
);

INSERT INTO category (id, slug, name, sort_order) VALUES
    (1, 'attractions', 'Attractions & landmarks',  1),
    (2, 'activities',  'Activities & experiences', 2),
    (3, 'food',        'Food & restaurants',       3),
    (4, 'shopping',    'Shopping & entertainment', 4),
    (5, 'nature',      'Nature & destinations',    5),
    (6, 'events',      'Events & temporary',       6);

-- ---------------------------------------------------------------------------
-- Places: one row per real-world place, shared by everyone who saves it.
-- Details are a cache of the provider's data and are refreshed periodically.
-- ---------------------------------------------------------------------------
CREATE TABLE place (
    id           uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    provider     varchar(16)   NOT NULL CHECK (provider IN ('GOOGLE', 'OSM')),
    external_id  varchar(300)  NOT NULL,
    name         varchar(300)  NOT NULL,
    address      varchar(500),
    lat          double precision NOT NULL CHECK (lat BETWEEN -90 AND 90),
    lng          double precision NOT NULL CHECK (lng BETWEEN -180 AND 180),
    location     geography(Point, 4326)
                 GENERATED ALWAYS AS (ST_SetSRID(ST_MakePoint(lng, lat), 4326)::geography) STORED,
    category_id  smallint      REFERENCES category (id),
    primary_type varchar(100),
    rating       numeric(2, 1),
    rating_count integer,
    price_level  smallint      CHECK (price_level BETWEEN 0 AND 4),
    website      varchar(1000),
    maps_url     varchar(1000),
    summary      text,
    photo_ref    varchar(1000),
    fetched_at   timestamptz   NOT NULL DEFAULT now(),
    created_at   timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT place_provider_external_uq UNIQUE (provider, external_id)
);

CREATE INDEX place_location_gix ON place USING gist (location);

-- ---------------------------------------------------------------------------
-- Bucket list: a user's own relationship with a place (or a place-less idea).
-- ---------------------------------------------------------------------------
CREATE TABLE bucket_list_item (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    place_id    uuid         REFERENCES place (id),
    title       varchar(200) NOT NULL,
    notes       text         NOT NULL DEFAULT '',
    category_id smallint     REFERENCES category (id),
    priority    smallint     NOT NULL DEFAULT 2 CHECK (priority BETWEEN 1 AND 3),
    status      varchar(10)  NOT NULL DEFAULT 'WANT' CHECK (status IN ('WANT', 'PLANNED', 'VISITED')),
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX bucket_list_item_user_place_uq ON bucket_list_item (user_id, place_id) WHERE place_id IS NOT NULL;
CREATE INDEX bucket_list_item_user_idx ON bucket_list_item (user_id, created_at DESC);
CREATE INDEX bucket_list_item_place_idx ON bucket_list_item (place_id);

CREATE TABLE tag (
    id      uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name    varchar(40) NOT NULL
);

CREATE UNIQUE INDEX tag_user_name_uq ON tag (user_id, lower(name));

CREATE TABLE bucket_list_item_tag (
    item_id uuid NOT NULL REFERENCES bucket_list_item (id) ON DELETE CASCADE,
    tag_id  uuid NOT NULL REFERENCES tag (id) ON DELETE CASCADE,
    PRIMARY KEY (item_id, tag_id)
);

-- ---------------------------------------------------------------------------
-- Collections: ordered groups of bucket-list items, private by default.
-- LINK = anyone with the link can view; PUBLIC = also listed in Community.
-- ---------------------------------------------------------------------------
CREATE TABLE collection (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id    uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name        varchar(120) NOT NULL,
    description text         NOT NULL DEFAULT '',
    cover_url   varchar(1000),
    visibility  varchar(10)  NOT NULL DEFAULT 'PRIVATE' CHECK (visibility IN ('PRIVATE', 'LINK', 'PUBLIC')),
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX collection_owner_idx ON collection (owner_id);
CREATE INDEX collection_public_idx ON collection (updated_at DESC) WHERE visibility = 'PUBLIC';

CREATE TABLE collection_item (
    collection_id uuid        NOT NULL REFERENCES collection (id) ON DELETE CASCADE,
    item_id       uuid        NOT NULL REFERENCES bucket_list_item (id) ON DELETE CASCADE,
    position      integer     NOT NULL,
    added_at      timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (collection_id, item_id)
);

-- ---------------------------------------------------------------------------
-- Trips: shared by their members. Itinerary items without a day are unscheduled.
-- ---------------------------------------------------------------------------
CREATE TABLE trip (
    id          uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id    uuid          NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name        varchar(120)  NOT NULL,
    destination varchar(200)  NOT NULL DEFAULT '',
    start_date  date          NOT NULL,
    end_date    date          NOT NULL,
    budget      numeric(12, 2) CHECK (budget >= 0),
    currency    char(3)       NOT NULL DEFAULT 'EUR',
    notes       text          NOT NULL DEFAULT '',
    created_at  timestamptz   NOT NULL DEFAULT now(),
    updated_at  timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT trip_dates_ck CHECK (end_date >= start_date AND end_date - start_date < 366)
);

CREATE TABLE trip_member (
    trip_id  uuid        NOT NULL REFERENCES trip (id) ON DELETE CASCADE,
    user_id  uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    role     varchar(10) NOT NULL CHECK (role IN ('OWNER', 'EDITOR')),
    added_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (trip_id, user_id)
);

CREATE INDEX trip_member_user_idx ON trip_member (user_id);

CREATE TABLE itinerary_item (
    id                  uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id             uuid         NOT NULL REFERENCES trip (id) ON DELETE CASCADE,
    place_id            uuid         REFERENCES place (id),
    bucket_list_item_id uuid         REFERENCES bucket_list_item (id) ON DELETE SET NULL,
    title               varchar(200) NOT NULL,
    notes               text         NOT NULL DEFAULT '',
    day_number          integer      CHECK (day_number >= 1),
    position            integer      NOT NULL DEFAULT 0,
    start_time          time,
    created_by          uuid         REFERENCES app_user (id) ON DELETE SET NULL,
    created_at          timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX itinerary_item_trip_idx ON itinerary_item (trip_id, day_number, position);

CREATE TABLE expense (
    id               uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    trip_id          uuid          NOT NULL REFERENCES trip (id) ON DELETE CASCADE,
    description      varchar(200)  NOT NULL,
    category         varchar(20)   NOT NULL CHECK (category IN
                         ('ACCOMMODATION', 'TRANSPORT', 'FOOD', 'ACTIVITIES', 'SHOPPING', 'OTHER')),
    estimated_amount numeric(12, 2) CHECK (estimated_amount >= 0),
    actual_amount    numeric(12, 2) CHECK (actual_amount >= 0),
    spent_on         date,
    created_by       uuid          REFERENCES app_user (id) ON DELETE SET NULL,
    created_at       timestamptz   NOT NULL DEFAULT now()
);

CREATE INDEX expense_trip_idx ON expense (trip_id);

-- ---------------------------------------------------------------------------
-- Visits (private journal), reviews (public) and photos.
-- ---------------------------------------------------------------------------
CREATE TABLE visit (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id    uuid        NOT NULL REFERENCES bucket_list_item (id) ON DELETE CASCADE,
    user_id    uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    visited_on date        NOT NULL,
    rating     smallint    CHECK (rating BETWEEN 1 AND 5),
    notes      text        NOT NULL DEFAULT '',
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX visit_user_idx ON visit (user_id, visited_on DESC);
CREATE INDEX visit_item_idx ON visit (item_id);

CREATE TABLE review (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    place_id   uuid        NOT NULL REFERENCES place (id) ON DELETE CASCADE,
    user_id    uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    visit_id   uuid        REFERENCES visit (id) ON DELETE SET NULL,
    rating     smallint    NOT NULL CHECK (rating BETWEEN 1 AND 5),
    body       text        NOT NULL,
    visited_on date,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT review_place_user_uq UNIQUE (place_id, user_id)
);

CREATE INDEX review_recent_idx ON review (created_at DESC);

-- A photo is private (journal) unless it is attached to a review.
CREATE TABLE photo (
    id           uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id     uuid        NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    visit_id     uuid        REFERENCES visit (id) ON DELETE CASCADE,
    review_id    uuid        REFERENCES review (id) ON DELETE SET NULL,
    storage_key  varchar(200) NOT NULL UNIQUE,
    content_type varchar(40) NOT NULL,
    size_bytes   integer     NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX photo_visit_idx ON photo (visit_id);
CREATE INDEX photo_review_idx ON photo (review_id);

-- ---------------------------------------------------------------------------
-- Suggestions: user-proposed places, kept apart from provider-backed places.
-- ---------------------------------------------------------------------------
CREATE TABLE suggestion (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid         NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name        varchar(200) NOT NULL,
    description text         NOT NULL DEFAULT '',
    category_id smallint     REFERENCES category (id),
    address     varchar(500) NOT NULL DEFAULT '',
    lat         double precision CHECK (lat BETWEEN -90 AND 90),
    lng         double precision CHECK (lng BETWEEN -180 AND 180),
    status      varchar(10)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACCEPTED', 'REJECTED')),
    created_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX suggestion_recent_idx ON suggestion (created_at DESC);
