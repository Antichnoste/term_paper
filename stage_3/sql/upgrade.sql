\set ON_ERROR_STOP on
SELECT NOT EXISTS (
    SELECT FROM information_schema.columns
    WHERE table_schema = current_schema() AND table_name = 'pathologic_expedition' AND column_name = 'requester_id'
) AS upgrade_needed \gset
\if :upgrade_needed
BEGIN;
ALTER TABLE pathologic_app_user
    ADD COLUMN role_version int NOT NULL DEFAULT 0,
    DROP CONSTRAINT pathologic_app_user_role_check,
    ADD CHECK (role IN ('resident', 'coordinator', 'doctor', 'storekeeper', 'courier', 'admin'));
ALTER TABLE pathologic_expedition
    ADD COLUMN requester_id int REFERENCES pathologic_app_user,
    ALTER COLUMN coordinator_id DROP NOT NULL,
    ALTER COLUMN responsible_id DROP NOT NULL,
    DROP CONSTRAINT pathologic_expedition_status_check,
    ADD CHECK (status IN ('requested', 'rejected', 'planned', 'in_progress', 'completed', 'cancelled')),
    ADD CHECK (CASE status
        WHEN 'requested' THEN requester_id IS NOT NULL AND coordinator_id IS NULL AND responsible_id IS NULL
        WHEN 'rejected' THEN requester_id IS NOT NULL AND coordinator_id IS NOT NULL AND responsible_id IS NULL
        ELSE coordinator_id IS NOT NULL AND responsible_id IS NOT NULL
    END);
INSERT INTO pathologic_app_user (login, password_hash, name, role, district_id)
    VALUES ('admin', '$2y$12$14whcMQP31kBY3Ew1vJ4v.1UaRrRjZsPguVi6iWhNIBKzU0g1vGs.', 'Администратор', 'admin',
            (SELECT district_id FROM pathologic_district WHERE name = 'Кожевенный'));
COMMIT;
\endif

CREATE TABLE IF NOT EXISTS pathologic_remembered_login (
    token_hash bytea PRIMARY KEY,
    user_id int NOT NULL REFERENCES pathologic_app_user ON DELETE CASCADE,
    role_version int NOT NULL,
    expires_at timestamptz NOT NULL
);
