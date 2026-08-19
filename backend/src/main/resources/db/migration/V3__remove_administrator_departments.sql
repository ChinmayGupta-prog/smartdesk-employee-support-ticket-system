ALTER TABLE users ALTER COLUMN department DROP NOT NULL;
UPDATE users SET department = NULL WHERE role = 'ADMIN';
ALTER TABLE users ADD CONSTRAINT chk_users_department_by_role
  CHECK (
    (role = 'ADMIN' AND department IS NULL)
    OR (role <> 'ADMIN' AND department IS NOT NULL AND length(trim(department)) > 0)
  );
