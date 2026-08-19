ALTER TABLE users ADD COLUMN administrator_state VARCHAR(20);
UPDATE users
SET administrator_state = CASE WHEN active THEN 'ACTIVE' ELSE 'FORMER' END
WHERE role = 'ADMIN';
ALTER TABLE users ADD CONSTRAINT chk_users_administrator_state
  CHECK (
    (role = 'ADMIN' AND administrator_state IN ('PENDING','ACTIVE','FORMER'))
    OR (role <> 'ADMIN' AND administrator_state IS NULL)
  );

CREATE TABLE administrator_transfers (
  id BIGSERIAL PRIMARY KEY,
  previous_administrator_id BIGINT NOT NULL REFERENCES users(id),
  new_administrator_id BIGINT NOT NULL REFERENCES users(id),
  status VARCHAR(20) NOT NULL CHECK (status IN ('COMPLETED')),
  transferred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (previous_administrator_id <> new_administrator_id)
);

CREATE INDEX idx_administrator_transfers_transferred_at
  ON administrator_transfers (transferred_at DESC);
