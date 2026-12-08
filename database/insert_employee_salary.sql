-- ============================================================================
-- Academic ERP - Use Case 4.4: Employee Disburse Salary
-- File: insert_employee_salary.sql
-- Dialect: PostgreSQL
-- Purpose: Initial seed data for Departments, Employees, and Salary Disbursements
-- Run against `academic_erp_salary`:
--   psql -U postgres -d academic_erp_salary -f database/insert_employee_salary.sql
-- ============================================================================

-- 1. Seed Departments
INSERT INTO departments (department_id, name, capacity) VALUES
    (1, 'Accounts', 15),
    (2, 'Computer Science', 40),
    (3, 'Human Resources', 12),
    (4, 'Admin', 20),
    (5, 'Outreach', 10);

-- 2. Seed Employees (Accounts department -> ADMIN role; other departments -> USER role)
-- Note: Replace accounts.admin@iiitb.ac.in and faculty.user@iiitb.ac.in (or configure APP_ADMIN_EMAIL / APP_USER_EMAIL)
--       with two separate Google accounts for live OAuth testing.
INSERT INTO employees (employee_id, first_name, last_name, email, title, photograph_path, department, base_salary, role) VALUES
    (1, 'Anmol', 'Nayyar', 'accounts.admin@iiitb.ac.in', 'Senior Accounts Officer', '/avatars/emp-1.svg', 1, 95000.00, 'ADMIN'),
    (2, 'Rohan', 'Verma', 'faculty.user@iiitb.ac.in', 'Associate Professor', '/avatars/emp-2.svg', 2, 135000.00, 'USER'),
    (3, 'Meera', 'Nair', 'meera.nair@iiitb.ac.in', 'Accounts Executive', '/avatars/emp-3.svg', 1, 72000.00, 'ADMIN'),
    (4, 'Vikram', 'Patel', 'vikram.patel@iiitb.ac.in', 'Assistant Professor', '/avatars/emp-4.svg', 2, 112000.00, 'USER'),
    (5, 'Kavita', 'Rao', 'kavita.rao@iiitb.ac.in', 'HR Manager', '/avatars/emp-5.svg', 3, 88000.00, 'USER'),
    (6, 'Arjun', 'Desai', 'arjun.desai@iiitb.ac.in', 'System Administrator', '/avatars/emp-6.svg', 4, 82000.00, 'USER'),
    (7, 'Priya', 'Menon', 'priya.menon@iiitb.ac.in', 'Placement Coordinator', '/avatars/emp-7.svg', 5, 76000.00, 'USER');

-- 3. Seed Historical Salary Disbursements (prior months so current month is ready for demo)
INSERT INTO employee_salary (id, employee_id, payment_date, amount, description) VALUES
    (1, 1, '2026-10-31', 95000.00, 'Monthly Salary - October 2026'),
    (2, 2, '2026-10-31', 135000.00, 'Monthly Salary - October 2026'),
    (3, 3, '2026-10-31', 72000.00, 'Monthly Salary - October 2026'),
    (4, 4, '2026-10-31', 112000.00, 'Monthly Salary - October 2026'),
    (5, 5, '2026-10-31', 88000.00, 'Monthly Salary - October 2026'),
    (6, 2, '2026-11-30', 135000.00, 'Monthly Salary - November 2026'),
    (7, 3, '2026-11-30', 72000.00, 'Monthly Salary - November 2026'),
    (8, 4, '2026-11-30', 112000.00, 'Monthly Salary - November 2026'),
    (9, 6, '2026-11-30', 82000.00, 'Monthly Salary - November 2026');

-- 4. Synchronize PostgreSQL identity sequences after explicit ID inserts
SELECT setval(pg_get_serial_sequence('departments', 'department_id'), COALESCE((SELECT MAX(department_id) FROM departments), 1), true);
SELECT setval(pg_get_serial_sequence('employees', 'employee_id'), COALESCE((SELECT MAX(employee_id) FROM employees), 1), true);
SELECT setval(pg_get_serial_sequence('employee_salary', 'id'), COALESCE((SELECT MAX(id) FROM employee_salary), 1), true);
