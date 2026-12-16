-- The request is over when the message is sent. Empty if the message did not come from a request.
ALTER TABLE outbox ADD COLUMN traceparent varchar(55);
