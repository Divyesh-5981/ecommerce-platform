CREATE TABLE outbox (
    position     bigint       GENERATED ALWAYS AS IDENTITY,
    message_id   uuid         NOT NULL,
    topic        varchar(100) NOT NULL,
    message_key  varchar(100) NOT NULL,
    message_type varchar(100) NOT NULL,
    body         text         NOT NULL,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_outbox PRIMARY KEY (position)
);

CREATE TABLE inbox (
    message_id uuid        NOT NULL,
    handled_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_inbox PRIMARY KEY (message_id)
);

CREATE INDEX ix_inbox_handled_at ON inbox (handled_at);
