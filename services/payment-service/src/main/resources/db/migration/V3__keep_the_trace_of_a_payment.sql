-- A job takes the payment later, sometimes hours later. With this, all its tries join the trace.
ALTER TABLE payment ADD COLUMN traceparent varchar(55);
