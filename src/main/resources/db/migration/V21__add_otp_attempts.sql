-- Counts wrong guesses against a one-time code, so it can be revoked after a few
-- failures instead of being open to brute force for its whole lifetime.
ALTER TABLE activation_tokens ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE password_reset_tokens ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;
