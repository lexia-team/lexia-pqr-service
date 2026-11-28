-- V2: official response to the citizen when a PQR is resolved
ALTER TABLE pqrs
    ADD COLUMN response TEXT NULL,
    ADD COLUMN responded_at DATETIME(6) NULL;
