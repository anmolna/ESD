import React, { useMemo, useState } from 'react';
import { X } from 'lucide-react';
import { formatCurrency, todayIsoDate } from '../utils/format';

export default function DisburseModal({ selectedEmployees, onClose, onSubmit, busy }) {
  const isSingle = selectedEmployees.length === 1;
  const [paymentDate, setPaymentDate] = useState(todayIsoDate());
  const [description, setDescription] = useState(() => {
    const now = new Date();
    const label = now.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
    return `Monthly Salary - ${label}`;
  });
  const [overrideAmount, setOverrideAmount] = useState(
    isSingle ? String(selectedEmployees[0].baseSalary ?? '') : ''
  );
  const [allowAdditionalInSameMonth, setAllowAdditionalInSameMonth] = useState(false);
  const [localError, setLocalError] = useState('');

  const batchTotal = useMemo(() => {
    if (isSingle && overrideAmount !== '') {
      const parsed = Number(overrideAmount);
      return Number.isFinite(parsed) ? parsed : 0;
    }
    return selectedEmployees.reduce((sum, emp) => sum + Number(emp.baseSalary || 0), 0);
  }, [selectedEmployees, isSingle, overrideAmount]);

  async function handleSubmit(e) {
    e.preventDefault();
    setLocalError('');

    if (!paymentDate) {
      setLocalError('Payment date is required.');
      return;
    }
    if (description.trim().length < 3) {
      setLocalError('Description must be at least 3 characters.');
      return;
    }

    const payload = {
      employeeIds: selectedEmployees.map((emp) => emp.employeeId),
      paymentDate,
      description: description.trim(),
      allowAdditionalInSameMonth,
    };

    if (isSingle && overrideAmount.trim() !== '') {
      const parsed = Number(overrideAmount);
      if (!Number.isFinite(parsed) || parsed <= 0) {
        setLocalError('Disbursement amount must be greater than 0.');
        return;
      }
      payload.overrideAmount = parsed;
    }

    await onSubmit(payload);
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="modal-header">
          <h2 className="modal-title">
            {isSingle
              ? `Disburse Salary — ${selectedEmployees[0].fullName}`
              : `Batch Disburse Salary (${selectedEmployees.length} Employees)`}
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="btn btn-secondary btn-sm"
            aria-label="Close modal"
          >
            <X size={15} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            {localError && (
              <div className="banner banner-error" style={{ marginBottom: 0 }}>
                {localError}
              </div>
            )}

            <div
              style={{
                background: 'var(--surface-muted)',
                border: '1px solid var(--border)',
                borderRadius: 10,
                padding: 12,
                maxHeight: 150,
                overflowY: 'auto',
              }}
            >
              <div style={{ fontSize: 12, fontWeight: 700, marginBottom: 6, color: 'var(--text-muted)' }}>
                SELECTED RECIPIENTS (LOGGED-IN USER EXCLUDED)
              </div>
              {selectedEmployees.map((emp) => (
                <div
                  key={emp.employeeId}
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: 13,
                    padding: '3px 0',
                  }}
                >
                  <span>
                    {emp.fullName} <span style={{ color: 'var(--text-muted)' }}>({emp.departmentName})</span>
                  </span>
                  <strong>{formatCurrency(emp.baseSalary)}</strong>
                </div>
              ))}
            </div>

            <div className="field">
              <label className="field-label" htmlFor="disburse-date">
                Payment Date
              </label>
              <input
                id="disburse-date"
                className="input"
                type="date"
                value={paymentDate}
                onChange={(e) => setPaymentDate(e.target.value)}
                required
              />
            </div>

            {isSingle && (
              <div className="field">
                <label className="field-label" htmlFor="disburse-amount">
                  Disbursement Amount (INR) — defaults to Base Salary
                </label>
                <input
                  id="disburse-amount"
                  className="input"
                  type="number"
                  step="0.01"
                  value={overrideAmount}
                  onChange={(e) => setOverrideAmount(e.target.value)}
                />
              </div>
            )}

            <div className="field">
              <label className="field-label" htmlFor="disburse-desc">
                Description
              </label>
              <input
                id="disburse-desc"
                className="input"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
                maxLength={255}
              />
            </div>

            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13, cursor: 'pointer' }}>
              <input
                type="checkbox"
                checked={allowAdditionalInSameMonth}
                onChange={(e) => setAllowAdditionalInSameMonth(e.target.checked)}
              />
              <span>
                Allow additional / bonus payment in same month (uncheck to enforce duplicate monthly guard)
              </span>
            </label>

            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                paddingTop: 6,
                borderTop: '1px solid var(--border)',
              }}
            >
              <span style={{ fontSize: 13, color: 'var(--text-muted)' }}>Total Batch Payout</span>
              <strong style={{ fontSize: 18, color: 'var(--primary)' }}>
                {formatCurrency(batchTotal)}
              </strong>
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={busy}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {busy ? 'Disbursing...' : `Confirm Disburse (${selectedEmployees.length})`}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
