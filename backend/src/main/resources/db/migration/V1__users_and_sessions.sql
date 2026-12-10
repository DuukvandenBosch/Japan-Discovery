-- PostGIS is enabled up front: places (Phase 2) store coordinates as geography
-- so "nearby" and map-bounds queries can use spatial indexes.
CREATE EXTENSION IF NOT EXISTS postgis;

-- ---------------------------------------------------------------------------
-- Users
-- ---------------------------------------------------------------------------
CREATE TABLE app_user (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    email         varchar(254) NOT NULL,
    -- Public, URL-safe handle used for profile links (/u/{handle}).
    handle        varchar(30)  NOT NULL,
    display_name  varchar(80)  NOT NULL,
    password_hash varchar(255) NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT app_user_handle_format CHECK (handle ~ '^[a-z0-9_]{3,30}$')
);

-- Emails and handles are unique regardless of letter case.
CREATE UNIQUE INDEX app_user_email_uq  ON app_user (lower(email));
CREATE UNIQUE INDEX app_user_handle_uq ON app_user (lower(handle));

-- ---------------------------------------------------------------------------
-- Spring Session JDBC (standard PostgreSQL schema)
-- ---------------------------------------------------------------------------
CREATE TABLE spring_session (
    primary_id            char(36)     NOT NULL,
    session_id            char(36)     NOT NULL,
    creation_time         bigint       NOT NULL,
    last_access_time      bigint       NOT NULL,
    max_inactive_interval int          NOT NULL,
    expiry_time           bigint       NOT NULL,
    principal_name        varchar(100),
    CONSTRAINT spring_session_pk PRIMARY KEY (primary_id)
);

CREATE UNIQUE INDEX spring_session_ix1 ON spring_session (session_id);
CREATE INDEX spring_session_ix2 ON spring_session (expiry_time);
CREATE INDEX spring_session_ix3 ON spring_session (principal_name);

CREATE TABLE spring_session_attributes (
    session_primary_id char(36)     NOT NULL,
    attribute_name     varchar(200) NOT NULL,
    attribute_bytes    bytea        NOT NULL,
    CONSTRAINT spring_session_attributes_pk PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT spring_session_attributes_fk FOREIGN KEY (session_primary_id)
        REFERENCES spring_session (primary_id) ON DELETE CASCADE
);
