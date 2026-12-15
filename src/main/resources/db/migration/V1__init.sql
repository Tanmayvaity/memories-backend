CREATE TABLE users (
    id                uuid           PRIMARY KEY,
    email             varchar(254)   NOT NULL,
    username          varchar(50),
    display_name      varchar(100)   NOT NULL,
    password_hash     varchar(60)    NOT NULL,
    role              varchar(20)    NOT NULL,
    enabled           boolean        NOT NULL,
    server_created_at timestamptz(6) NOT NULL,
    server_updated_at timestamptz(6) NOT NULL,
    CONSTRAINT uk_users_email    UNIQUE (email),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT users_role_check  CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE tags (
    id                uuid           PRIMARY KEY,
    user_id           uuid           NOT NULL,
    name              varchar(50)    NOT NULL,
    name_key          varchar(50)    NOT NULL,
    color             varchar(7),
    local_created_at  timestamptz(6) NOT NULL,
    local_updated_at  timestamptz(6) NOT NULL,
    server_created_at timestamptz(6) NOT NULL,
    server_updated_at timestamptz(6) NOT NULL,
    version           bigint         NOT NULL,
    CONSTRAINT uk_tags_user_name_key UNIQUE (user_id, name_key),
    CONSTRAINT fk_tags_user          FOREIGN KEY (user_id) REFERENCES users (id)
);
