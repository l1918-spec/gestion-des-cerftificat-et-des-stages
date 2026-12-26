insert into students (id, matricule, first_name, last_name, email, program, specialty, academic_year, registered_at, created_at, updated_at) values
    ('00000000-0000-0000-0000-000000000101', 'ESTIN-DEMO-001', 'Amine',   'Benali',   'etudiant.demo@estin.dz', 'Ingénieur', 'Cybersécurité',        '5', now(), now(), now()),
    ('00000000-0000-0000-0000-000000000102', 'ESTIN-DEMO-002', 'Sara',    'Meziane',  'sara.demo@estin.dz',     'Ingénieur', 'Intelligence artificielle', '5', null, now(), now()),
    ('00000000-0000-0000-0000-000000000103', 'ESTIN-DEMO-003', 'Yacine',  'Haddad',   'yacine.demo@estin.dz',   'Ingénieur', 'Cybersécurité',        '4', null, now(), now()),
    ('00000000-0000-0000-0000-000000000104', 'ESTIN-DEMO-004', 'Nour',    'Kaci',     'nour.demo@estin.dz',     'Ingénieur', 'Systèmes d''information', '4', null, now(), now()),
    ('00000000-0000-0000-0000-000000000105', 'ESTIN-DEMO-005', 'Imane',   'Bouzid',   'imane.demo@estin.dz',    'Ingénieur', 'Intelligence artificielle', '3', null, now(), now()),
    ('00000000-0000-0000-0000-000000000106', 'ESTIN-DEMO-006', 'Riad',    'Ait Ali',  'riad.demo@estin.dz',     'Ingénieur', 'Cybersécurité',        '3', null, now(), now());

insert into user_accounts (id, email, password_hash, role, status, student_id, failed_login_attempts, email_verified_at, created_at, updated_at) values
    ('00000000-0000-0000-0000-000000000201', 'etudiant.demo@estin.dz',     '$2b$10$OisKSkreqrQE0ZGOj1DD7eY72jYxNASlX/EwhTa8sO3I2c25XcAUC', 'STUDENT',     'ACTIVE', '00000000-0000-0000-0000-000000000101', 0, now(), now(), now()),
    ('00000000-0000-0000-0000-000000000202', 'examinateur.demo@estin.dz',  '$2b$10$OisKSkreqrQE0ZGOj1DD7eY72jYxNASlX/EwhTa8sO3I2c25XcAUC', 'REVIEWER',    'ACTIVE', null, 0, now(), now(), now()),
    ('00000000-0000-0000-0000-000000000203', 'admin.demo@estin.dz',        '$2b$10$OisKSkreqrQE0ZGOj1DD7eY72jYxNASlX/EwhTa8sO3I2c25XcAUC', 'ADMIN',       'ACTIVE', null, 0, now(), now(), now()),
    ('00000000-0000-0000-0000-000000000204', 'superadmin.demo@estin.dz',   '$2b$10$OisKSkreqrQE0ZGOj1DD7eY72jYxNASlX/EwhTa8sO3I2c25XcAUC', 'SUPER_ADMIN', 'ACTIVE', null, 0, now(), now(), now());
