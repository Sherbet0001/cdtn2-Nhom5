-- Load only into the fresh, isolated cdtn2_migration_test schema before migration.
INSERT INTO tbl_categories (id, name) VALUES (801, 'Synthetic category');
INSERT INTO tbl_locations (id, city, district) VALUES (801, 'Synthetic city', 'Synthetic district');
INSERT INTO tbl_users (id, email, password_hash, role) VALUES
    (801, 'owner@audit.invalid', 'synthetic-no-login', 'EMPLOYER'),
    (802, 'first@audit.invalid', 'synthetic-no-login', 'STUDENT'),
    (803, 'second@audit.invalid', 'synthetic-no-login', 'STUDENT'),
    (804, 'admin@audit.invalid', 'synthetic-no-login', 'ADMIN');
INSERT INTO tbl_profiles (user_id, full_name, cv_content) VALUES
    (802, 'Synthetic first', 'Synthetic CV'),
    (803, 'Synthetic second', 'Synthetic CV');
INSERT INTO tbl_jobs
    (id, employer_id, category_id, location_id, title, description, salary_min, salary_max, work_schedule, start_date, end_date, slots, status)
VALUES
    (801, 801, 801, 801, 'Open job', 'Synthetic description', 30000, 40000, 'Audit', '2026-12-01', '2026-12-31', 1, 'OPEN'),
    (802, 801, 801, 801, 'Filled job', 'Synthetic description', 30000, 40000, 'Audit', '2026-12-01', '2026-12-31', 1, 'FILLED'),
    (803, 801, 801, 801, 'Hidden job', 'Synthetic description', 30000, 40000, 'Audit', '2026-12-01', '2026-12-31', 1, 'HIDDEN');
INSERT INTO tbl_applications (id, job_id, student_id, cover_letter, status) VALUES
    (801, 801, 802, 'Synthetic first', 'ACCEPTED'),
    (802, 802, 802, 'Synthetic second', 'ACCEPTED'),
    (803, 803, 802, 'Synthetic third', 'ACCEPTED');
INSERT INTO tbl_notifications (id, user_id, application_id, type, message) VALUES
    (801, 802, 801, 'APPLICATION_ACCEPTED', 'Synthetic notification'),
    (802, 802, 802, 'APPLICATION_ACCEPTED', 'Synthetic notification'),
    (803, 802, 803, 'APPLICATION_ACCEPTED', 'Synthetic notification');
