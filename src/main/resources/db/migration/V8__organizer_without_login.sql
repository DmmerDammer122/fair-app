-- V8: organisers can be added by an admin before they ever log in.
-- Email is optional (many organisers are found via Instagram or WhatsApp; unique still applies when given),
-- and there is no password until a sign-in method exists (Google sign-in is planned instead of passwords).
ALTER TABLE organizers ALTER COLUMN email DROP NOT NULL;
ALTER TABLE organizers ALTER COLUMN password_hash DROP NOT NULL;
