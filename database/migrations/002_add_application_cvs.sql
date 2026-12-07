-- Apply before deploying the backend that supports CV attachments.
CREATE TABLE IF NOT EXISTS tbl_application_cvs (
    application_id BIGINT PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    pdf_data MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_application_cvs_application FOREIGN KEY (application_id)
        REFERENCES tbl_applications (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
