import React, { useState } from 'react';
import { X } from 'lucide-react';
import { formatCurrency } from '../utils/format';

export default function EditSalaryModal({ employee, onClose, onSubmit, busy }) {
  const [baseSalary, setBaseSalary] = useState(String(employee.baseSalary ?? ''));
  const [title, setTitle] = useState(employee.title ?? '');
  const [localError, setLocalError] = useState('');

  async function handleSubmit(e) {
    e.preventDefault();
    setLocalError('');

    const parsed = Number(baseSalary);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setLocalError('Base salary must be a positive number greater than 0.');
      return;
    }
    if (title.trim().length < 2) {
      setLocalError('Job title must be at least 2 characters.');
      return;
    }

    await onSubmit(employee.employeeId, {
      baseSalary: parsed,
      title: title.trim(),
    });
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="modal-header">
          <h2 className="modal-title">Modify Salary Details — {employee.fullName}</h2>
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
            <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              <strong>Department:</strong> {employee.departmentName} •{' '}
              <strong>Current Salary:</strong> {formatCurrency(employee.baseSalary)}
            </div>

            {localError && (
              <div className="banner banner-error" style={{ marginBottom: 0 }}>
                {localError}
              </div>
            )}

            <div className="field">
              <label className="field-label" htmlFor="edit-title">
                Designation / Title
              </label>
              <input
                id="edit-title"
                className="input"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
                maxLength={100}
              />
            </div>

            <div className="field">
              <label className="field-label" htmlFor="edit-base-salary">
                Monthly Base Salary (INR)
              </label>
              <input
                id="edit-base-salary"
                className="input"
                type="number"
                step="0.01"
                value={baseSalary}
                onChange={(e) => setBaseSalary(e.target.value)}
                required
              />
              <span style={{ fontSize: 11, color: 'var(--text-muted)' }}>
                Must be between ₹1.00 and ₹1,00,00,000.00 (negative/zero values are rejected with HTTP 400).
              </span>
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={busy}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {busy ? 'Saving...' : 'Save Salary Details'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
