-- Spring Modulith's event publication registry: every application event handed to a
-- transactional listener is stored in the publishing transaction and marked complete
-- once the listener has returned, so an event lost by a crash stays visible.
CREATE TABLE event_publication (
    id               UUID NOT NULL PRIMARY KEY,
    listener_id      TEXT NOT NULL,
    event_type       TEXT NOT NULL,
    serialized_event TEXT NOT NULL,
    publication_date TIMESTAMP WITH TIME ZONE NOT NULL,
    completion_date  TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_event_publication_completion_date ON event_publication (completion_date);
