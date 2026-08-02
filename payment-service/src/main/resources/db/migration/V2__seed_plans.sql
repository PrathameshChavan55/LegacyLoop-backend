INSERT INTO plans (code, name, description, price, currency, duration_days, active, features, created_at)
VALUES
    ('PREMIUM_MONTHLY', 'Premium Monthly',
     'AI resume builder and tailored resume variants, billed monthly.',
     199.00, 'INR', 30, TRUE,
     'AI Auto-Resume Builder|Unlimited ATS analyses|Role-targeted resume variants|Priority mock interviews',
     NOW()),
    ('PREMIUM_QUARTERLY', 'Premium Quarterly',
     'Three months of premium at a reduced rate.',
     499.00, 'INR', 90, TRUE,
     'Everything in Monthly|Save 16%|Resume version history',
     NOW()),
    ('PREMIUM_ANNUAL', 'Premium Annual',
     'A full year of premium career tooling.',
     1499.00, 'INR', 365, TRUE,
     'Everything in Quarterly|Save 37%|Placement-season priority support',
     NOW());
