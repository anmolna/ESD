-- ============================================================================
-- Academic ERP - Use Case 4.4: Employee Disburse Salary
-- File: alter_employee_salary.sql
-- Dialect: PostgreSQL
-- Purpose: Foreign keys, unique constraints, check constraints, and indexes (DDL Phase 2)
-- Run against `academic_erp_salary`:
--   psql -U postgres -d academic_erp_salary -f database/alter_employee_salary.sql
-- ============================================================================

-- Unique Constraints
ALTER TABLE departments
    ADD CONSTRAINT uq_departments_name UNIQUE (name);

ALTER TABLE employees
    ADD CONSTRAINT uq_employees_email UNIQUE (email);

-- Foreign Key Constraints
ALTER TABLE employees
    ADD CONSTRAINT fk_employees_department
        FOREIGN KEY (department)
        REFERENCES departments (department_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

ALTER TABLE employee_salary
    ADD CONSTRAINT fk_employee_salary_employee
        FOREIGN KEY (employee_id)
        REFERENCES employees (employee_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT;

-- Domain Integrity / Check Constraints
ALTER TABLE departments
    ADD CONSTRAINT chk_departments_capacity CHECK (capacity > 0);

ALTER TABLE employees
    ADD CONSTRAINT chk_employees_base_salary CHECK (base_salary > 0),
    ADD CONSTRAINT chk_employees_role CHECK (role IN ('ADMIN', 'USER'));

ALTER TABLE employee_salary
    ADD CONSTRAINT chk_employee_salary_amount CHECK (amount > 0);

-- Performance Indexes for HR & Salary Queries
CREATE INDEX idx_employees_department
    ON employees (department);

CREATE INDEX idx_employee_salary_emp_date
    ON employee_salary (employee_id, payment_date);
