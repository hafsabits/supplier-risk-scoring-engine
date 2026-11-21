-- The watchlist is "our suppliers": the vendors we want to score.
-- Spring Boot runs this file on startup. IF NOT EXISTS makes it safe to run every time.
CREATE TABLE IF NOT EXISTS watchlist (
    recipient_uei VARCHAR(12) PRIMARY KEY,
    vendor_name   TEXT,
    added_at      TIMESTAMP NOT NULL DEFAULT now()
);
-- true for FFRDC / M&O operators: one customer by design, so concentration isn't a risk
ALTER TABLE watchlist ADD COLUMN IF NOT EXISTS dedicated_operator BOOLEAN NOT NULL DEFAULT false;