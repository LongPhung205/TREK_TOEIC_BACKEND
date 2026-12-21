-- New refresh tokens use userId as Subject and JTI-based Redis keys.
-- Revoke every session that existed before this format change while retaining history.
UPDATE account_session
SET is_revoked = TRUE
WHERE is_revoked = FALSE;
