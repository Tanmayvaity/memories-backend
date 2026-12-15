CREATE TABLE memories (
    id                   uuid             PRIMARY KEY,
    user_id              uuid             NOT NULL,
    title                varchar(200)     NOT NULL,
    content              text             NOT NULL,
    hidden               boolean          NOT NULL,
    favourite            boolean          NOT NULL,
    memory_for_timestamp date             NOT NULL,
    latitude             double precision,
    longitude            double precision,
    local_created_at     timestamptz(6)   NOT NULL,
    local_updated_at     timestamptz(6)   NOT NULL,
    server_created_at    timestamptz(6)   NOT NULL,
    server_updated_at    timestamptz(6)   NOT NULL,
    version              bigint           NOT NULL,
    CONSTRAINT fk_memories_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_memories_user_date ON memories (user_id, memory_for_timestamp);

CREATE TABLE memory_tags (
    memory_id uuid NOT NULL,
    tag_id    uuid NOT NULL,
    PRIMARY KEY (memory_id, tag_id),
    CONSTRAINT fk_memory_tags_memory FOREIGN KEY (memory_id) REFERENCES memories (id) ON DELETE CASCADE,
    CONSTRAINT fk_memory_tags_tag    FOREIGN KEY (tag_id)    REFERENCES tags (id)     ON DELETE CASCADE
);

CREATE INDEX idx_memory_tags_tag ON memory_tags (tag_id);
