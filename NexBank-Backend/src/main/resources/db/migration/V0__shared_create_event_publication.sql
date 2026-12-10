-- Registro di pubblicazione degli eventi di Spring Modulith (spring-modulith-starter-jpa).
-- Entità: DefaultJpaEventPublication -> event_publication,
--         ArchivedJpaEventPublication -> event_publication_archive.

CREATE TABLE event_publication (
    id                     UUID                     PRIMARY KEY,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    listener_id            VARCHAR(512)             NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    event_type             VARCHAR(512)             NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    completion_attempts    INTEGER                  NOT NULL DEFAULT 0,
    status                 VARCHAR(20)
);

CREATE INDEX event_publication_serialized_event_hash_idx
    ON event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx
    ON event_publication (completion_date);

CREATE TABLE event_publication_archive (
    id                     UUID                     PRIMARY KEY,
    publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
    listener_id            VARCHAR(512)             NOT NULL,
    serialized_event       TEXT                     NOT NULL,
    event_type             VARCHAR(512)             NOT NULL,
    completion_date        TIMESTAMP WITH TIME ZONE,
    last_resubmission_date TIMESTAMP WITH TIME ZONE,
    completion_attempts    INTEGER                  NOT NULL DEFAULT 0,
    status                 VARCHAR(20)
);

CREATE INDEX event_publication_archive_serialized_event_hash_idx
    ON event_publication_archive USING hash (serialized_event);
CREATE INDEX event_publication_archive_by_completion_date_idx
    ON event_publication_archive (completion_date);
