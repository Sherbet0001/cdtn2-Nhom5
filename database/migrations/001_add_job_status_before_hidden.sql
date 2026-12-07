-- Apply once to an existing MySQL schema before deploying the updated backend.
-- Existing HIDDEN jobs retain NULL until their previous status is verified.
ALTER TABLE tbl_jobs
    ADD COLUMN status_before_hidden ENUM('OPEN', 'FILLED', 'COMPLETED', 'CLOSED', 'HIDDEN') NULL DEFAULT NULL
    AFTER status;
