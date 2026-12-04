ALTER TABLE customers ADD COLUMN phone VARCHAR(13) CHECK (phone ~ '^[0-9]{10,13}$');
