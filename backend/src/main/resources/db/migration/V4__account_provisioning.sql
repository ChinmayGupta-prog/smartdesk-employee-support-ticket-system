CREATE SEQUENCE employee_id_sequence START WITH 1;

ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE users ADD COLUMN account_state VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE users ADD COLUMN activation_code_hash VARCHAR(64);
ALTER TABLE users ADD COLUMN activation_code_expires_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN activated_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN created_by BIGINT REFERENCES users(id);

UPDATE users SET account_state = CASE WHEN active THEN 'ACTIVE' ELSE 'DISABLED' END;
UPDATE users SET activated_at = created_at WHERE active = TRUE;
ALTER TABLE users ADD CONSTRAINT chk_users_account_state
  CHECK (account_state IN ('PENDING_ACTIVATION','ACTIVE','DISABLED'));
ALTER TABLE users ADD CONSTRAINT chk_users_pending_credentials
  CHECK (
    (account_state = 'PENDING_ACTIVATION' AND password_hash IS NULL
      AND activation_code_hash IS NOT NULL AND activation_code_expires_at IS NOT NULL)
    OR
    (account_state <> 'PENDING_ACTIVATION' AND password_hash IS NOT NULL)
  );

CREATE TABLE role_change_history (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id),
  old_role VARCHAR(30) NOT NULL,
  new_role VARCHAR(30) NOT NULL,
  changed_by BIGINT NOT NULL REFERENCES users(id),
  changed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
