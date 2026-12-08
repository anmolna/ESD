# Viva & Demo Preparation Guide — Use Case 4.4 (MT2026008)

This guide covers all four parts of **Deliverable #3 (Individual Demo & Viva Voce)**.

---

## 1. Google OAuth Setup with Separate Admin & Normal User Emails (3c)

1. In `.env`, configure two **distinct** Google email accounts:
   - `APP_ADMIN_EMAIL=<email-1>` → mapped in `employees` to `Accounts` department (`role = ADMIN`).
   - `APP_USER_EMAIL=<email-2>` → mapped in `employees` to `Computer Science` department (`role = USER`).
2. `LoginPage` initiates Google OAuth 2.0 with `prompt=select_account`, so Google always allows switching between the two accounts during the demo.
3. Backend (`GoogleTokenVerifierServiceImpl`) exchanges the authorization `code` with Google's token endpoint (`https://oauth2.googleapis.com/token`), validates the `id_token` signature & claims (`iss`, `aud`, `email_verified`) against Google's JWK Set (`https://www.googleapis.com/oauth2/v3/certs`), matches the email against `employees`, and issues a signed application JWT carrying `employeeId`, `role`, and `department`.

---

## 2. Normal Flow Demo Script (3a)

1. **Admin Login:** Click **Continue with Google OAuth 2.0** and sign in with `APP_ADMIN_EMAIL` (`Accounts` department, `ADMIN`). App lands on `/admin`.
2. **Self-Exclusion Check:** Observe that the logged-in employee row is highlighted (`You (Excluded)`) with its checkbox, **Edit Salary**, and **Disburse** buttons disabled.
3. **Modify Salary Details:**
   - Click **Edit Salary** on another employee (e.g., `Vikram Patel` or `Rohan Verma`), update `Base Salary` and/or `Title`, and click **Save Salary Details** (`PUT /api/admin/employees/{id}/salary`).
4. **Single Employee Disbursement:**
   - Click **Disburse** on a single employee row, adjust date/description (or override amount), and submit (`POST /api/admin/salaries/disburse`).
5. **Batch Selection Disbursement:**
   - Check multiple non-self employees (or click **Select All Eligible**), click **Disburse Selected (N)**, review the recipient list and batch total, and confirm.
6. **Modify Existing Disbursement Record:**
   - Switch to **Disbursement History Ledger**, click **Edit Record** on any non-self record, update amount/description, and save (`PUT /api/admin/salaries/{salaryId}`).
7. **Normal User Login & Personal View:**
   - Click **Sign Out**, sign in with the **second** Google account (`APP_USER_EMAIL`).
   - App lands on `/portal` (`USER` role), showing only that user's own profile and newly disbursed salary record(s).

---

## 3. Exception Flow Demo Script (3b)

All expected errors return structured `ApiErrorResponse` JSON (`timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`) and **never** `500 Internal Server Error`:

| Scenario | How to Trigger in Demo | Expected HTTP Status & Behavior |
|---|---|---|
| **Normal User hitting Admin Route** | While logged in as `USER`, click **Test Admin Route RBAC** on `/portal` or navigate to `/admin`, then click **Verify Backend 403 Response** | `403 Forbidden` via `CustomAccessDeniedHandler` / `@PreAuthorize("hasRole('ADMIN')")` |
| **Unregistered Google Account** | Sign in via Google with a 3rd Gmail not present in `employees` | `403 Forbidden` (`UnregisteredUserException`) cleanly rendered on `/auth/callback` |
| **Self-Disbursement Attempt** | On `/admin`, click **Test Self-Disbursement (400)** (or POST `/api/admin/salaries/disburse` including logged-in `employeeId`) | `400 Bad Request` (`SelfDisbursementException`); `@Transactional` rolls back entire batch |
| **Self-Salary Modification Attempt** | Click **Test Self-Salary Edit (403)** on `/admin` | `403 Forbidden` (`SelfSalaryModificationException`) |
| **Negative / Invalid Amount** | Enter `-500` in Edit Salary modal or click **Test Negative Amount Validation (400)** | `400 Bad Request` (`MethodArgumentNotValidException` with `fieldErrors.baseSalary`) |
| **Duplicate Monthly Disbursement** | Disburse regular salary twice for the same employee in the same month without checking *Allow additional / bonus payment* | `409 Conflict` (`DuplicateDisbursementException`) |
| **Non-existent Employee ID** | Click **Test Unknown Employee ID (404)** | `404 Not Found` (`ResourceNotFoundException`) |
| **Unauthenticated API Call** | `curl http://localhost:8080/api/admin/employees` (no Bearer token) | `401 Unauthorized` via `CustomAuthenticationEntryPoint` |

---

## 4. Knowledge of All Places to Change When Introducing / Modifying a Feature (3d)

If the viva examiner asks *"Suppose we want to add a new field like `tax_deducted` / `bonus` or a new feature like Salary Slip PDF export or Department-level approval — where all in the codebase must changes be made?"*:

| Layer | Files to Modify / Add | Purpose |
|---|---|---|
| **1. Database SQL Scripts** | `database/create_employee_salary.sql`, `database/alter_employee_salary.sql`, `database/insert_employee_salary.sql` | Add new column(s), constraints (`CHECK`, `FK`), indexes, and seed values |
| **2. JPA Entity** | `backend/.../entity/EmployeeSalary.java` or `Employee.java` | Add matching JPA field (`@Column`, `@ManyToOne`, validation/helpers) |
| **3. DTOs (Request/Response)** | `backend/.../dto/DisburseSalaryRequest.java`, `SalaryRecordResponse.java`, etc. | Expose/accept new fields with Jakarta Bean Validation (`@NotNull`, `@DecimalMin`, `@Size`) |
| **4. Mapper** | `backend/.../mapper/SalaryMapper.java` | Map new entity attributes into response DTOs |
| **5. Repository** | `backend/.../repository/EmployeeSalaryRepository.java` / `EmployeeRepository.java` | Add/update JPQL queries (`JOIN FETCH`, filters, duplicate checks) |
| **6. Service & Business Rules** | `backend/.../service/SalaryService.java` | Enforce business invariants, transactional boundaries (`@Transactional`), calculations |
| **7. Exceptions & Error Handler** | `backend/.../exception/*` & `GlobalExceptionHandler.java` | Add custom exception & `@ExceptionHandler` mapping to proper `4xx` status |
| **8. Controller & RBAC Security** | `backend/.../controller/AdminSalaryController.java`, `EmployeeSelfController.java`, `SecurityConfig.java` | Expose endpoint, attach `@PreAuthorize` & URL matcher rules |
| **9. Automated Tests** | `backend/src/test/.../EmployeeSalaryIntegrationTest.java` | Add MockMvc tests for both happy path and exception flows |
| **10. Frontend API & UI** | `frontend/src/api/client.js`, `components/*Modal.jsx`, `pages/AdminDashboardPage.jsx`, `pages/UserPortalPage.jsx` | Add API helper, form inputs/validation, table columns, and RBAC route guards (`App.jsx`, `ProtectedRoute.jsx`) |
