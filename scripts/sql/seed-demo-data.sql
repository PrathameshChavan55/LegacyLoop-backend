-- Neutral demo data. No real institution, no real company.
--
-- Run AFTER the services have started once, so Flyway has created every table.
--   docker exec -i ll-mysql mysql -ulegacyloop -p legacyloop_core < scripts/sql/seed-demo-data.sql
--
-- Users are NOT seeded here: they live in legacyloop_auth and their passwords must be BCrypt
-- hashed by the application. Register them through the API first, then check the ids the
-- registrations produced and adjust below if they differ from this assumed order:
--   1 = platform admin (bootstrapped)   2,3,4 = students   5,6 = alumni   7 = institution staff

USE legacyloop_core;

INSERT INTO companies (name, industry, website, description, location, verified, created_at)
VALUES
    ('TechNova',       'Technology',  'https://technova.example',      'Cloud platform and developer tooling.',     'Bengaluru', TRUE, NOW()),
    ('FutureSoft',     'IT Services', 'https://futuresoft.example',    'Enterprise software consulting.',           'Pune',      TRUE, NOW()),
    ('CloudSphere',    'Technology',  'https://cloudsphere.example',   'Managed cloud infrastructure.',             'Hyderabad', TRUE, NOW()),
    ('NextGen Systems','Product',     'https://nextgensystems.example','Data platforms for regulated industries.',  'Chennai',   TRUE, NOW()),
    ('Meridian Labs',  'R&D',         'https://meridianlabs.example',  'Applied machine learning research.',        'Remote',    TRUE, NOW());

INSERT INTO jobs (title, company_id, posted_by_user_id, description, required_skills, location,
                  employment_type, salary_min, salary_max, experience_years, referral_slots,
                  referral_slots_used, status, application_deadline, application_count, created_at)
VALUES
    ('Software Engineer', 1, 5,
     'Build and operate backend services. You will own REST APIs end to end, write tests and take part in on-call rotation.',
     'Java,Spring Boot,REST,SQL,Docker', 'Bengaluru', 'FULL_TIME', 1200000, 1800000, 0, 5, 0, 'OPEN',
     DATE_ADD(CURDATE(), INTERVAL 30 DAY), 0, NOW()),

    ('Backend Developer', 2, 5,
     'Work on a microservices migration for a financial services client. Spring Cloud, Kafka and Kubernetes.',
     'Java,Spring Boot,Microservices,Kafka,Kubernetes', 'Pune', 'FULL_TIME', 800000, 1200000, 1, 3, 0, 'OPEN',
     DATE_ADD(CURDATE(), INTERVAL 20 DAY), 0, NOW()),

    ('Frontend Developer', 3, 6,
     'Own the customer-facing console. React and TypeScript, with real design partnership.',
     'React,TypeScript,CSS,Testing', 'Hyderabad', 'FULL_TIME', 700000, 1100000, 0, 4, 0, 'OPEN',
     DATE_ADD(CURDATE(), INTERVAL 25 DAY), 0, NOW()),

    ('Cloud Engineer', 4, 6,
     'CI/CD pipelines, Kubernetes clusters and observability for a product engineering team.',
     'Docker,Kubernetes,AWS,Terraform,Linux', 'Chennai', 'FULL_TIME', 900000, 1500000, 2, 2, 0, 'OPEN',
     DATE_ADD(CURDATE(), INTERVAL 40 DAY), 0, NOW()),

    ('Data Engineer', 5, 5,
     'Build ingestion and transformation pipelines. Python, SQL and a modern warehouse.',
     'Python,SQL,ETL,Airflow,Data Modelling', 'Remote', 'FULL_TIME', 1000000, 1600000, 1, 3, 0, 'OPEN',
     DATE_ADD(CURDATE(), INTERVAL 35 DAY), 0, NOW());

-- Student profiles. Identifiers use the permissive default format; change them to match
-- whatever your institution configured.
INSERT INTO students (user_id, full_name, prn, batch_id, skills, github_url, education, profile_complete, created_at)
VALUES
    (2, 'Asha Menon',   'STU-100241', '2026-A',  'Java,Spring Boot,MySQL,React,Git',
     'https://github.com/example-one',   'Computer Science, 2026', FALSE, NOW()),
    (3, 'Rohan Iyer',   'STU-100242', '2026-A',  'Java,Spring Boot,Docker,Kubernetes,AWS',
     'https://github.com/example-two',   'Computer Science, 2026', FALSE, NOW()),
    (4, 'Neha Bansal',  'STU-100243', '2026-B',  'Python,SQL,Pandas,Machine Learning',
     'https://github.com/example-three', 'Data Science, 2026',     FALSE, NOW());

INSERT INTO alumni (user_id, full_name, graduation_year, company_name, designation, expertise,
                    mentorship_available, created_at)
VALUES
    (5, 'Vikram Rao',  2022, 'TechNova',   'Senior Engineer',
     'Java,Spring Boot,System Design,Interview Preparation', TRUE, NOW()),
    (6, 'Priya Nathan', 2023, 'CloudSphere', 'Platform Engineer',
     'React,TypeScript,Frontend Architecture', TRUE, NOW());
