DO $$
BEGIN
    IF EXISTS (
        SELECT lower(email)
        FROM account
        GROUP BY lower(email)
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate account emails ignoring case must be resolved before applying V45';
    END IF;
END $$;

CREATE UNIQUE INDEX uk_account_email_lower
    ON account (lower(email));
