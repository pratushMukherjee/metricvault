-- Seed data: realistic sample transactions
-- These demonstrate various merchants, categories, and amounts.
-- Note: timestamps use CURRENT_TIMESTAMP so they fall within the 60-second sliding window on startup.

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (42.99, 'Stripe Press', 'Books', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (129.00, 'AWS', 'Cloud Infrastructure', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (9.99, 'Spotify', 'Entertainment', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (250.00, 'GitHub Enterprise', 'Developer Tools', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (15.50, 'Uber', 'Transportation', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (78.25, 'DigitalOcean', 'Cloud Infrastructure', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (34.99, 'JetBrains', 'Developer Tools', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO transactions (amount, merchant, category, timestamp, created_at)
VALUES (5.00, 'Medium', 'Media', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
