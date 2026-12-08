import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Banknote,
  CheckSquare,
  Edit3,
  Search,
  ShieldAlert,
  Square,
  AlertTriangle,
} from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import StatusBanner from '../components/StatusBanner';
import EditSalaryModal from '../components/EditSalaryModal';
import DisburseModal from '../components/DisburseModal';
import EditDisbursementModal from '../components/EditDisbursementModal';
import { formatCurrency, formatDate, resolveAvatarSrc, todayIsoDate } from '../utils/format';

export default function AdminDashboardPage() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('employees');
  const [departments, setDepartments] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [disbursements, setDisbursements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  const [departmentFilter, setDepartmentFilter] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedIds, setSelectedIds] = useState([]);

  const [banner, setBanner] = useState(null);
  const [editingEmployee, setEditingEmployee] = useState(null);
  const [disburseTargets, setDisburseTargets] = useState(null);
  const [editingRecord, setEditingRecord] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const [deptRes, empRes, salRes] = await Promise.all([
        api.getDepartments(),
        api.getEmployees({
          departmentId: departmentFilter || undefined,
          search: searchQuery || undefined,
        }),
        api.getDisbursements({
          departmentId: departmentFilter || undefined,
        }),
      ]);
      setDepartments(deptRes);
      setEmployees(empRes);
      setDisbursements(salRes);
    } catch (err) {
      setBanner({
        type: 'error',
        status: err.status,
        title: 'Failed to Load Payroll Data',
        message: err.message,
        fieldErrors: err.fieldErrors,
      });
    } finally {
      setLoading(false);
    }
  }, [departmentFilter, searchQuery]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const eligibleEmployees = useMemo(
    () => employees.filter((emp) => !emp.self),
    [employees]
  );

  const selectedEmployees = useMemo(
    () => eligibleEmployees.filter((emp) => selectedIds.includes(emp.employeeId)),
    [eligibleEmployees, selectedIds]
  );

  const totalBasePayroll = useMemo(
    () => employees.reduce((sum, emp) => sum + Number(emp.baseSalary || 0), 0),
    [employees]
  );

  const totalDisbursedLedger = useMemo(
    () => disbursements.reduce((sum, rec) => sum + Number(rec.amount || 0), 0),
    [disbursements]
  );

  function toggleSelect(employeeId) {
    setSelectedIds((prev) =>
      prev.includes(employeeId) ? prev.filter((id) => id !== employeeId) : [...prev, employeeId]
    );
  }

  function handleSelectAllEligible() {
    if (selectedEmployees.length === eligibleEmployees.length && eligibleEmployees.length > 0) {
      setSelectedIds([]);
    } else {
      setSelectedIds(eligibleEmployees.map((emp) => emp.employeeId));
    }
  }

  async function handleSaveSalaryDetails(employeeId, payload) {
    setBusy(true);
    try {
      const updated = await api.updateEmployeeSalary(employeeId, payload);
      setEditingEmployee(null);
      setBanner({
        type: 'success',
        title: 'Salary Details Updated',
        message: `Updated ${updated.fullName}'s designation to "${updated.title}" and monthly salary to ${formatCurrency(updated.baseSalary)}.`,
      });
      await loadData();
    } catch (err) {
      setBanner({
        type: 'error',
        status: err.status,
        title: 'Salary Update Rejected',
        message: err.message,
        fieldErrors: err.fieldErrors,
      });
    } finally {
      setBusy(false);
    }
  }

  async function handleDisburseSubmit(payload) {
    setBusy(true);
    try {
      const res = await api.disburseSalaries(payload);
      setDisburseTargets(null);
      setSelectedIds([]);
      setBanner({
        type: 'success',
        title: 'Salary Disbursed',
        message: `Successfully disbursed ${formatCurrency(res.totalAmountDisbursed)} across ${res.disbursedCount} employee(s) for "${res.description}".`,
      });
      await loadData();
    } catch (err) {
      setBanner({
        type: 'error',
        status: err.status,
        title: 'Disbursement Rejected',
        message: err.message,
        fieldErrors: err.fieldErrors,
      });
    } finally {
      setBusy(false);
    }
  }

  async function handleUpdateRecord(salaryId, payload) {
    setBusy(true);
    try {
      const updated = await api.updateDisbursementRecord(salaryId, payload);
      setEditingRecord(null);
      setBanner({
        type: 'success',
        title: 'Disbursement Record Updated',
        message: `Updated salary record #${updated.id} for ${updated.employeeName} to ${formatCurrency(updated.amount)}.`,
      });
      await loadData();
    } catch (err) {
      setBanner({
        type: 'error',
        status: err.status,
        title: 'Record Update Rejected',
        message: err.message,
        fieldErrors: err.fieldErrors,
      });
    } finally {
      setBusy(false);
    }
  }

  // Real API exception triggers for Deliverable #3b (Exception Flow Demo)
  async function triggerExceptionDemo(kind) {
    if (!user) return;
    setBusy(true);
    try {
      if (kind === 'self-disburse') {
        await api.disburseSalaries({
          employeeIds: [user.employeeId],
          paymentDate: todayIsoDate(),
          description: 'Self Disbursement Exception Test',
        });
      } else if (kind === 'self-modify') {
        await api.updateEmployeeSalary(user.employeeId, {
          baseSalary: 999999,
          title: user.title,
        });
      } else if (kind === 'invalid-amount') {
        const target = eligibleEmployees[0]?.employeeId ?? 2;
        await api.updateEmployeeSalary(target, {
          baseSalary: -500,
          title: 'Invalid Salary Test',
        });
      } else if (kind === 'not-found') {
        await api.updateEmployeeSalary(99999, {
          baseSalary: 50000,
          title: 'Missing Employee',
        });
      }
    } catch (err) {
      setBanner({
        type: 'error',
        status: err.status,
        title: `Handled Exception (${err.error || 'Error'})`,
        message: err.message,
        fieldErrors: err.fieldErrors,
      });
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page-shell">
      <Navbar />

      <main className="container">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'flex-end',
            flexWrap: 'wrap',
            gap: 12,
            marginBottom: 20,
          }}
        >
          <div>
            <h1 style={{ margin: '0 0 4px', fontSize: 24 }}>
              Accounts Payroll & Salary Disbursement
            </h1>
            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted)' }}>
              Modify employee salary details and disburse single or batch salaries (logged-in employee{' '}
              <strong>{user?.fullName}</strong> is automatically excluded).
            </p>
          </div>
          <button
            type="button"
            className="btn btn-primary"
            disabled={selectedEmployees.length === 0 || busy}
            onClick={() => setDisburseTargets(selectedEmployees)}
          >
            <Banknote size={16} />
            Disburse Selected ({selectedEmployees.length})
          </button>
        </div>

        <StatusBanner
          type={banner?.type}
          status={banner?.status}
          title={banner?.title}
          message={banner?.message}
          fieldErrors={banner?.fieldErrors}
          onDismiss={() => setBanner(null)}
        />

        <section className="kpi-grid">
          <div className="kpi-card">
            <div className="kpi-label">Employees Shown</div>
            <div className="kpi-value">{employees.length}</div>
            <div className="kpi-hint">{eligibleEmployees.length} eligible for disbursement</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Configured Monthly Base</div>
            <div className="kpi-value">{formatCurrency(totalBasePayroll)}</div>
            <div className="kpi-hint">Sum of active employee base salaries</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Ledger Total Disbursed</div>
            <div className="kpi-value">{formatCurrency(totalDisbursedLedger)}</div>
            <div className="kpi-hint">{disbursements.length} recorded disbursement(s)</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-label">Active Officer (Excluded)</div>
            <div className="kpi-value" style={{ fontSize: 17, marginTop: 10 }}>
              {user?.fullName}
            </div>
            <div className="kpi-hint">Accounts Department • Self-payment blocked</div>
          </div>
        </section>

        <div className="tabs">
          <button
            type="button"
            className={`tab-btn ${activeTab === 'employees' ? 'active' : ''}`}
            onClick={() => setActiveTab('employees')}
          >
            Employees & Salary Disbursement
          </button>
          <button
            type="button"
            className={`tab-btn ${activeTab === 'ledger' ? 'active' : ''}`}
            onClick={() => setActiveTab('ledger')}
          >
            Disbursement History Ledger ({disbursements.length})
          </button>
        </div>

        <div className="card">
          <div className="card-body">
            <div className="toolbar">
              <div className="toolbar-group">
                {activeTab === 'employees' && (
                  <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                    <Search
                      size={15}
                      style={{ position: 'absolute', left: 10, color: 'var(--text-muted)' }}
                    />
                    <input
                      className="input"
                      style={{ paddingLeft: 32, minWidth: 230 }}
                      placeholder="Search name, email, or title..."
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                    />
                  </div>
                )}

                <select
                  className="select"
                  aria-label="Filter by department"
                  value={departmentFilter}
                  onChange={(e) => {
                    setDepartmentFilter(e.target.value);
                    setSelectedIds([]);
                  }}
                >
                  <option value="">All Departments</option>
                  {departments.map((dept) => (
                    <option key={dept.departmentId} value={dept.departmentId}>
                      {dept.name} ({dept.employeeCount})
                    </option>
                  ))}
                </select>
              </div>

              {activeTab === 'employees' && (
                <div className="toolbar-group">
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={handleSelectAllEligible}
                    disabled={eligibleEmployees.length === 0}
                  >
                    {selectedEmployees.length === eligibleEmployees.length &&
                    eligibleEmployees.length > 0 ? (
                      <>
                        <CheckSquare size={15} /> Clear Selection
                      </>
                    ) : (
                      <>
                        <Square size={15} /> Select All Eligible ({eligibleEmployees.length})
                      </>
                    )}
                  </button>
                </div>
              )}
            </div>

            {loading ? (
              <p style={{ color: 'var(--text-muted)', padding: '20px 0' }}>Loading records...</p>
            ) : activeTab === 'employees' ? (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th style={{ width: 42 }}>Select</th>
                      <th>Employee</th>
                      <th>Department</th>
                      <th>Title</th>
                      <th>Base Salary</th>
                      <th>Total Disbursed</th>
                      <th>Last Paid</th>
                      <th style={{ textAlign: 'right' }}>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {employees.length === 0 ? (
                      <tr>
                        <td colSpan={8} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>
                          No employees match the current filter.
                        </td>
                      </tr>
                    ) : (
                      employees.map((emp) => {
                        const checked = selectedIds.includes(emp.employeeId);
                        return (
                          <tr
                            key={emp.employeeId}
                            className={
                              emp.self ? 'row-self' : checked ? 'row-selected' : undefined
                            }
                          >
                            <td>
                              <input
                                type="checkbox"
                                checked={checked}
                                disabled={emp.self}
                                title={
                                  emp.self
                                    ? 'Logged-in employee cannot be selected for salary disbursement'
                                    : `Select ${emp.fullName}`
                                }
                                onChange={() => toggleSelect(emp.employeeId)}
                              />
                            </td>
                            <td>
                              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                                <img
                                  src={resolveAvatarSrc(emp.photographPath)}
                                  alt={emp.fullName}
                                  className="avatar-md"
                                />
                                <div>
                                  <div style={{ fontWeight: 600 }}>
                                    {emp.fullName}{' '}
                                    {emp.self && (
                                      <span className="badge badge-self" style={{ marginLeft: 4 }}>
                                        You (Excluded)
                                      </span>
                                    )}
                                  </div>
                                  <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                                    {emp.email}
                                  </div>
                                </div>
                              </div>
                            </td>
                            <td>
                              <span className="badge badge-dept">{emp.departmentName}</span>
                            </td>
                            <td>{emp.title}</td>
                            <td style={{ fontWeight: 700 }}>{formatCurrency(emp.baseSalary)}</td>
                            <td>
                              {formatCurrency(emp.totalDisbursed)}
                              <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>
                                {emp.disbursementCount} payout(s)
                              </div>
                            </td>
                            <td>{formatDate(emp.lastPaymentDate)}</td>
                            <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                              <div style={{ display: 'inline-flex', gap: 6 }}>
                                <button
                                  type="button"
                                  className="btn btn-secondary btn-sm"
                                  disabled={emp.self || busy}
                                  title={
                                    emp.self
                                      ? 'Self salary modification is prohibited'
                                      : 'Modify salary details'
                                  }
                                  onClick={() => setEditingEmployee(emp)}
                                >
                                  <Edit3 size={13} /> Edit Salary
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-primary btn-sm"
                                  disabled={emp.self || busy}
                                  title={
                                    emp.self
                                      ? 'Self salary disbursement is prohibited'
                                      : 'Disburse salary for this employee'
                                  }
                                  onClick={() => setDisburseTargets([emp])}
                                >
                                  <Banknote size={13} /> Disburse
                                </button>
                              </div>
                            </td>
                          </tr>
                        );
                      })
                    )}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Employee</th>
                      <th>Department</th>
                      <th>Payment Date</th>
                      <th>Amount</th>
                      <th>Description</th>
                      <th style={{ textAlign: 'right' }}>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {disbursements.length === 0 ? (
                      <tr>
                        <td colSpan={7} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>
                          No disbursement records found.
                        </td>
                      </tr>
                    ) : (
                      disbursements.map((rec) => {
                        const isSelfRecord = rec.employeeId === user?.employeeId;
                        return (
                          <tr key={rec.id} className={isSelfRecord ? 'row-self' : undefined}>
                            <td>#{rec.id}</td>
                            <td>
                              <div style={{ fontWeight: 600 }}>
                                {rec.employeeName}{' '}
                                {isSelfRecord && (
                                  <span className="badge badge-self" style={{ marginLeft: 4 }}>
                                    You
                                  </span>
                                )}
                              </div>
                              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                                {rec.employeeEmail}
                              </div>
                            </td>
                            <td>
                              <span className="badge badge-dept">{rec.departmentName}</span>
                            </td>
                            <td>{formatDate(rec.paymentDate)}</td>
                            <td style={{ fontWeight: 700 }}>{formatCurrency(rec.amount)}</td>
                            <td>{rec.description}</td>
                            <td style={{ textAlign: 'right' }}>
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                disabled={isSelfRecord || busy}
                                title={
                                  isSelfRecord
                                    ? 'Cannot alter own disbursement record'
                                    : 'Modify disbursement record'
                                }
                                onClick={() => setEditingRecord(rec)}
                              >
                                <Edit3 size={13} /> Edit Record
                              </button>
                            </td>
                          </tr>
                        );
                      })
                    )}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>

        {/* Viva Demo Exception-Flow Panel */}
        <section className="card" style={{ marginTop: 20 }}>
          <div className="card-body">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
              <ShieldAlert size={18} color="#d97706" />
              <strong style={{ fontSize: 14 }}>
                Exception Flow Verification Panel (Deliverable #1f & #3b)
              </strong>
            </div>
            <p style={{ margin: '0 0 12px', fontSize: 12, color: 'var(--text-muted)' }}>
              Trigger real backend error responses directly to verify that validation, RBAC, and
              self-disbursement guards return structured HTTP 400 / 403 / 404 responses (never 500):
            </p>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              <button
                type="button"
                className="btn btn-danger-outline btn-sm"
                disabled={busy}
                onClick={() => triggerExceptionDemo('self-disburse')}
              >
                <AlertTriangle size={13} /> Test Self-Disbursement (400)
              </button>
              <button
                type="button"
                className="btn btn-danger-outline btn-sm"
                disabled={busy}
                onClick={() => triggerExceptionDemo('self-modify')}
              >
                <AlertTriangle size={13} /> Test Self-Salary Edit (403)
              </button>
              <button
                type="button"
                className="btn btn-danger-outline btn-sm"
                disabled={busy}
                onClick={() => triggerExceptionDemo('invalid-amount')}
              >
                <AlertTriangle size={13} /> Test Negative Amount Validation (400)
              </button>
              <button
                type="button"
                className="btn btn-danger-outline btn-sm"
                disabled={busy}
                onClick={() => triggerExceptionDemo('not-found')}
              >
                <AlertTriangle size={13} /> Test Unknown Employee ID (404)
              </button>
            </div>
          </div>
        </section>
      </main>

      {editingEmployee && (
        <EditSalaryModal
          employee={editingEmployee}
          busy={busy}
          onClose={() => setEditingEmployee(null)}
          onSubmit={handleSaveSalaryDetails}
        />
      )}

      {disburseTargets && (
        <DisburseModal
          selectedEmployees={disburseTargets}
          busy={busy}
          onClose={() => setDisburseTargets(null)}
          onSubmit={handleDisburseSubmit}
        />
      )}

      {editingRecord && (
        <EditDisbursementModal
          record={editingRecord}
          busy={busy}
          onClose={() => setEditingRecord(null)}
          onSubmit={handleUpdateRecord}
        />
      )}
    </div>
  );
}
