INSERT INTO role (name)
VALUES
    ('ADMIN'),
    ('DOCTOR'),
    ('NURSE'),
    ('RECEPTIONIST'),
    ('PATIENT'),
    ('PHARMACIST')
    ON CONFLICT (name) DO NOTHING;