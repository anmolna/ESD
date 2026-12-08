# Academic ERP — Use Case 4.4: Employee Disburse Salary

**Roll Number:** `MT2026008`  
**Module:** Human Resources — Use Case `4.4: Employee Disburse Salary`  
**Stack:** Java 17 · Spring Boot 3.3.5 · Spring Data JPA / Hibernate · Spring Security + Google OAuth 2.0 · PostgreSQL · React 18 (Vite)

---

## Use Case & Deliverable Overview

> **Use Case 4.4:** *Allow an employee of accounts department to login and modify salary details, also allow them to disburse the salary of a single employee or a selection of employees except the logged in employee.*

- **Deliverable #1 (Software):**
  - [backend/](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/backend): Layered Spring Boot REST API (`controller` → `service` → `repository` → `entity`, plus `dto`, `mapper`, `exception`, `security`, `config`).
  - [frontend/](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/frontend): React + Vite web portal with role-aware navigation, Accounts Admin payroll dashboard, single & batch disbursement workflows, salary detail & ledger modification, Normal User read-only salary portal, and live exception testing controls.
  - **Google OAuth 2.0 + RBAC:** Separate Google email accounts map to `ADMIN` (Accounts department) and `USER` (non-Accounts departments). Unregistered Google emails receive `403 Forbidden`; missing/invalid tokens receive `401 Unauthorized`; Normal Users hitting Admin endpoints receive `403 Forbidden`.
- **Deliverable #2 (Database Design — Single PDF):**
  - [MT2026008_Database_Design_4_4.pdf](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/docs/MT2026008_Database_Design_4_4.pdf) containing the UML Class Diagram, OR Mapping specification, and SQL scripts.
  - Runnable SQL scripts in [database/](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/database):
    - [create_employee_salary.sql](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/database/create_employee_salary.sql)
    - [alter_employee_salary.sql](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/database/alter_employee_salary.sql)
    - [insert_employee_salary.sql](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/database/insert_employee_salary.sql)
- **Deliverable #3 (Individual Demo & Viva Guide):**
  - [VIVA_AND_DEMO_GUIDE.md](file:///Users/Dell/Documents/AnmolNayyar_ESD_Project/docs/VIVA_AND_DEMO_GUIDE.md) covering normal flows, exception flows, OAuth setup, and the complete change-impact map.

---

## Quick Start

### 1. Initialize PostgreSQL Database
Create the `academic_erp_salary` database and run the three SQL scripts in order (or create the empty database and let Spring Boot JPA + `DataInitializer` create and seed the schema automatically):

```bash
psql -U postgres -c "CREATE DATABASE academic_erp_salary;"
psql -U postgres -d academic_erp_salary -f database/create_employee_salary.sql
psql -U postgres -d academic_erp_salary -f database/alter_employee_salary.sql
psql -U postgres -d academic_erp_salary -f database/insert_employee_salary.sql
```

### 2. Configure Google OAuth 2.0 & Separate Role Emails
1. Create an **OAuth 2.0 Client ID (Web application)** in Google Cloud Console:
   - **Authorized JavaScript origins:** `http://localhost:5173`
   - **Authorized redirect URIs:** `http://localhost:5173/auth/callback`
2. Copy `.env.example` to `.env` and fill in:
   - `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`
   - `APP_ADMIN_EMAIL` (Google account #1 — assigned to **Accounts** department, `ADMIN` role)
   - `APP_USER_EMAIL` (Google account #2 — assigned to **Computer Science** department, `USER` role)

### 3. Run the Spring Boot Backend (Port 8080)
```bash
set -a; source .env; set +a
cd backend
mvn spring-boot:run
```

Run automated integration tests (runs against H2 PostgreSQL-mode with stubbed Google token verification):
```bash
cd backend
mvn test
```

### 4. Run the React Frontend (Port 5173)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.
"# ESD" 
