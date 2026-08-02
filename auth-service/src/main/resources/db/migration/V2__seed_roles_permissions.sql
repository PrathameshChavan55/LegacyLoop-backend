-- The four roles. Faculty is NOT a role - it is an entity in core-service.
INSERT INTO roles (name, description) VALUES
    ('ROLE_STUDENT',        'Enrolled student: applies to jobs, uses AI career tools'),
    ('ROLE_ALUMNI',         'Graduate: posts jobs, gives referrals, mentors students'),
    ('ROLE_PLACEMENT_HEAD', 'Institution staff: approves users, runs drives, sees analytics'),
    ('ROLE_ADMIN',          'Platform administrator: full control');

INSERT INTO permissions (name, description) VALUES
    ('FEED_READ',        'Read the activity feed'),
    ('FEED_WRITE',       'Create posts and comments'),
    ('FEED_PIN',         'Pin drive announcements to the top of the feed'),
    ('JOB_READ',         'Browse job listings'),
    ('JOB_CREATE',       'Create job listings'),
    ('JOB_MANAGE',       'Edit or close any job listing'),
    ('APPLICATION_APPLY','Apply to a job'),
    ('APPLICATION_MANAGE','Change application status'),
    ('REFERRAL_GRANT',   'Grant a referral to a candidate'),
    ('RESUME_UPLOAD',    'Upload a resume'),
    ('AI_ANALYSE',       'Run the ATS resume analyser'),
    ('AI_BUILD',         'Use the premium AI resume builder'),
    ('MENTORSHIP_OFFER', 'Offer mentorship and mock interviews'),
    ('USER_APPROVE',     'Approve or suspend accounts'),
    ('DRIVE_MANAGE',     'Create and run placement drives'),
    ('REPORT_EXPORT',    'Export reports as CSV or Excel'),
    ('ANALYTICS_VIEW',   'View aggregate placement analytics'),
    ('SYSTEM_CONFIG',    'Change system configuration');

-- ---- student ----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_STUDENT'
  AND p.name IN ('FEED_READ','FEED_WRITE','JOB_READ','APPLICATION_APPLY',
                 'RESUME_UPLOAD','AI_ANALYSE','AI_BUILD');

-- ---- alumni ----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_ALUMNI'
  AND p.name IN ('FEED_READ','FEED_WRITE','JOB_READ','JOB_CREATE','JOB_MANAGE',
                 'APPLICATION_MANAGE','REFERRAL_GRANT','MENTORSHIP_OFFER');

-- ---- placement head ----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'ROLE_PLACEMENT_HEAD'
  AND p.name IN ('FEED_READ','FEED_WRITE','FEED_PIN','JOB_READ','JOB_CREATE','JOB_MANAGE',
                 'APPLICATION_MANAGE','USER_APPROVE','DRIVE_MANAGE','REPORT_EXPORT','ANALYTICS_VIEW');

-- ---- admin: everything ----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ROLE_ADMIN';

-- The seed administrator is NOT inserted here.
--
-- A BCrypt hash pasted into a migration is a hardcoded credential in source control, and
-- it also cannot be verified at review time. Instead AdminBootstrapRunner creates the admin
-- on first startup using ADMIN_EMAIL / ADMIN_PASSWORD from the environment, encoding the
-- password with the same PasswordEncoder bean the login path uses.
