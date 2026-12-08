-- Keep the database status constraint aligned with ClassStatus.REGISTRATION_CLOSED.
ALTER TABLE course_class
    DROP CONSTRAINT IF EXISTS chk_class_status;

ALTER TABLE course_class
    ADD CONSTRAINT chk_class_status
        CHECK (status IN ('OPEN', 'FULL', 'REGISTRATION_CLOSED', 'IN_PROGRESS', 'CLOSED'));
