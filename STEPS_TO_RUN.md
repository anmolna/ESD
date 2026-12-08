# Steps to Run — Academic ERP (Use Case 4.4: Employee Disburse Salary)

**Student / Roll No:** `MT2026008`  
**Module:** Human Resources — Use Case `4.4: Employee Disburse Salary`

---

## 1. Prerequisites on Your Laptop

Ensure the following are installed and available in your terminal:
- **Java 17** (`java -version`)
- **Apache Maven** (`mvn -version`)
- **Node.js 18+ & npm** (`node -v` and `npm -v`)
- **PostgreSQL** running locally (e.g., PostgreSQL 15–18)

Unzip the project folder first if you received it as a `.zip` file:
```bash
unzip MT2026008_ESD_Project_4_4.zip
cd MT2026008_ESD_Project_4_4
```

---

## 2. Verify Your Google Cloud OAuth Setup

In **Google Cloud Console → APIs & Services → Credentials → your OAuth 2.0 Client ID**:

1. **Authorized JavaScript origins:** add
   ```text
   http://localhost:5173
   ```
2. **Authorized redirect URIs:** add
   ```text
   http://localhost:5173/auth/callback
   ```
3. **OAuth consent screen → Test users:**
   - If your app's publishing status is **Testing**, add **both** Google email accounts you will use in the demo:
     1. Your **Admin** Gmail (Accounts department)
     2. A **second, separate** Gmail for **Normal User** login
   - Without adding the second Gmail to **Test users**, Google will reject login for the second account.

---

## 3. Set Up the PostgreSQL Database

Start your local PostgreSQL server (e.g., PostgreSQL Windows service, or `brew services start postgresql` on Mac), create the database, and run the three SQL scripts in order:

```bash
psql -U postgres -c "CREATE DATABASE academic_erp_salary;"
psql -U postgres -d academic_erp_salary -f database/create_employee_salary.sql
psql -U postgres -d academic_erp_salary -f database/alter_employee_salary.sql
psql -U postgres -d academic_erp_salary -f database/insert_employee_salary.sql
```

*(Alternatively, simply run `CREATE DATABASE academic_erp_salary;` in PostgreSQL — Spring Boot will auto-create the tables and seed the sample rows on startup.)*

---

## 4. Configure `.env` with Your OAuth Keys & Role Emails

Copy `.env.example` to `.env` in the project root (`MT2026008_ESD_Project_4_4/.env`):

```bash
cp .env.example .env
```

Edit `.env` with your actual values:

```env
DB_URL=jdbc:postgresql://localhost:5432/academic_erp_salary
DB_USERNAME=postgres
DB_PASSWORD=YOUR_POSTGRES_PASSWORD

SERVER_PORT=8080
FRONTEND_URL=http://localhost:5173

GOOGLE_CLIENT_ID=YOUR_GOOGLE_CLIENT_ID.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=YOUR_GOOGLE_CLIENT_SECRET
GOOGLE_REDIRECT_URI=http://localhost:5173/auth/callback

APP_JWT_SECRET=AcademicErpUseCase44SuperSecretSigningKeyChangeInProduction2026!!
APP_JWT_EXPIRATION_MS=3600000

APP_SEED_ENABLED=true
APP_ADMIN_EMAIL=your.accounts.admin@gmail.com
APP_USER_EMAIL=your.second.normal.user@gmail.com
```

**Important Notes:**
- `APP_ADMIN_EMAIL` and `APP_USER_EMAIL` **must be two different Google emails**.
- On startup, `DataInitializer` automatically maps `APP_ADMIN_EMAIL` to employee ID `1` (`Accounts` department → `ADMIN` role) and `APP_USER_EMAIL` to employee ID `2` (`Computer Science` department → `USER` role), even if you already ran `insert_employee_salary.sql`.
- **You do NOT need any `.env` inside `frontend/`** when running locally: Vite automatically proxies `/api/*` to `http://localhost:8080`, and the frontend reads `GOOGLE_CLIENT_ID` from `/api/auth/config`.

---

## 5. Run the Spring Boot Backend (Terminal 1)

### Option A — macOS / Linux (zsh / bash)
```bash
cd MT2026008_ESD_Project_4_4
set -a; source .env; set +a
cd backend
mvn spring-boot:run
```

### Option B — Windows (PowerShell)
```powershell
cd MT2026008_ESD_Project_4_4
Get-Content .env | ForEach-Object {
  if ($_ -match '^([^#=]+)=(.*)$') {
    [System.Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
  }
}
cd backend
mvn spring-boot:run
```

*(Tip: If using IntelliJ IDEA on any OS, you can also put these environment variables directly in the Run Configuration for `EmployeeSalaryApplication`.)*

Verify backend is running by opening:
- `http://localhost:8080/api/health` → should return `"status": "UP"`
- `http://localhost:8080/api/auth/config` → should show `"configured": true` and your `googleClientId`

---

## 6. Run the React Frontend (Terminal 2)

Open a **second terminal**:
```bash
cd MT2026008_ESD_Project_4_4/frontend
npm install
npm run dev
```

Open **`http://localhost:5173`** in your browser.

---

## 7. Run Automated Tests (Optional Verification)

To run the Spring Boot JUnit integration test suite (uses in-memory H2 database in PostgreSQL mode):
```bash
cd MT2026008_ESD_Project_4_4/backend
mvn test
```

---

## 8. Demo & Submission Files Included

- **Database Design Single PDF (Deliverable #2):** `docs/MT2026008_Database_Design_4_4.pdf`
- **SQL Scripts:** `database/create_employee_salary.sql`, `database/alter_employee_salary.sql`, `database/insert_employee_salary.sql`
- **Viva & Demo Script (Deliverable #3):** `docs/VIVA_AND_DEMO_GUIDE.md`

### Quick Demo Flow
1. **Admin Login:** Click **Continue with Google OAuth 2.0** and pick `APP_ADMIN_EMAIL` → lands on `/admin` (`ADMIN`).
2. **Self-Exclusion:** Confirm your own row shows **You (Excluded)** with checkbox, **Edit Salary**, and **Disburse** disabled.
3. **Normal Flow:** Edit another employee's salary, disburse to a single employee, disburse to multiple selected employees, and edit a record in **Disbursement History Ledger**.
4. **Exception Flow:** Use the **Exception Flow Verification Panel** at the bottom of `/admin` (`400` self-disbursement, `403` self-edit, `400` negative salary, `404` unknown employee) or try paying the same employee twice in the same month (`409 Conflict`).
5. **Normal User & RBAC:** Click **Sign Out**, sign in with `APP_USER_EMAIL` → lands on `/portal` (`USER`, read-only personal salary history). Click **Test Admin Route RBAC** to verify `/admin` returns **403 Access Denied**.
