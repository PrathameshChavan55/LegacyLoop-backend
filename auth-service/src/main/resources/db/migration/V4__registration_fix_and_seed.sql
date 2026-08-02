-- Completes the migration V3 started and unblocks student registration.
--
-- V3 added `student_identifier VARCHAR(64)` and said `prn` would be dropped "in a later
-- migration". That migration is this one. Until now the entity still mapped `prn`, so the
-- application was writing to a VARCHAR(12) column while validating against a rule that
-- allows 32 characters -- every identifier longer than 12 failed at insert.
--
-- Also seeds a minimal academic structure. A fresh deployment had zero batches, and the
-- registration form cannot submit without one, so nobody could register at all.

-- ---------------- 1. identifier column ----------------

-- V3 already backfilled student_identifier from prn, but re-run it defensively: a row
-- inserted between V3 and V4 will have prn set and student_identifier null.
UPDATE users
   SET student_identifier = prn
 WHERE student_identifier IS NULL
   AND prn IS NOT NULL;

DROP INDEX idx_users_prn ON users;
ALTER TABLE users DROP COLUMN prn;

-- Case-insensitive uniqueness: 21CS001 and 21cs001 are the same student.
-- Enforced in the service rather than as a DB constraint because MySQL collation makes a
-- unique index here case-insensitive on some deployments and not others, and a silent
-- difference between environments is worse than an explicit check.
CREATE INDEX idx_users_student_identifier_ci ON users (student_identifier);

-- ---------------- 2. institution + batch back-references ----------------

-- Every existing user belongs to the one active institution.
UPDATE users u
  JOIN institutions i ON i.active = TRUE
   SET u.institution_id = i.id
 WHERE u.institution_id IS NULL;

-- ---------------- 3. starter academic structure ----------------
--
-- Neutral names on purpose. An institution renames them from the Master data screen;
-- what matters is that the registration dropdown is never empty on a fresh install.

INSERT INTO departments (institution_id, code, name, description, display_order, active, created_at)
SELECT i.id, 'GEN', 'General', 'Default department created at install. Rename or replace it.', 0, TRUE, NOW()
  FROM institutions i
 WHERE i.active = TRUE
   AND NOT EXISTS (SELECT 1 FROM departments d WHERE d.institution_id = i.id);

INSERT INTO programs (institution_id, department_id, code, name, level, duration_months,
                      total_semesters, display_order, active, created_at)
SELECT d.institution_id, d.id, 'PG-DIP', 'Post Graduate Diploma', 'PG', 6, 2, 0, TRUE, NOW()
  FROM departments d
  JOIN institutions i ON i.id = d.institution_id AND i.active = TRUE
 WHERE d.code = 'GEN'
   AND NOT EXISTS (SELECT 1 FROM programs p WHERE p.institution_id = d.institution_id);

-- Two open batches so the dropdown has a real choice on first run.
INSERT INTO batches (institution_id, program_id, code, label, start_year, end_year, active, created_at)
SELECT p.institution_id, p.id, 'B-2026-AUG', 'August 2026', 2026, 2026, TRUE, NOW()
  FROM programs p
  JOIN institutions i ON i.id = p.institution_id AND i.active = TRUE
 WHERE p.code = 'PG-DIP'
   AND NOT EXISTS (SELECT 1 FROM batches b WHERE b.institution_id = p.institution_id);

INSERT INTO batches (institution_id, program_id, code, label, start_year, end_year, active, created_at)
SELECT p.institution_id, p.id, 'B-2026-FEB', 'February 2026', 2026, 2026, TRUE, NOW()
  FROM programs p
  JOIN institutions i ON i.id = p.institution_id AND i.active = TRUE
 WHERE p.code = 'PG-DIP'
   AND NOT EXISTS (SELECT 1 FROM batches b WHERE b.institution_id = p.institution_id
                                             AND b.code = 'B-2026-FEB');

-- Link students who registered before batches were queryable.
UPDATE users u
  JOIN batches b ON b.code = u.batch_id AND b.institution_id = u.institution_id
   SET u.batch_ref_id = b.id
 WHERE u.batch_ref_id IS NULL
   AND u.batch_id IS NOT NULL;
