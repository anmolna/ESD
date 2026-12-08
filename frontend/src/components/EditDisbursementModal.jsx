import React, { useState } from 'react';
import { X } from 'lucide-react';

export default function EditDisbursementModal({ record, onClose, onSubmit, busy }) {
  const [amount, setAmount] = useState(String(record.amount ?? ''));
  const [paymentDate, setPaymentDate] = useState(record.paymentDate ?? '');
  const [description, setDescription] = useState(record.description ?? '');
  const [localError, setLocalError] = useState('');

  async function handleSubmit(e) {
    e.preventDefault();
    setLocalError('');
    const parsed = Number(amount);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setLocalError('Disbursement amount must be greater than 0.');
      return;
    }
    if (!paymentDate) {
      setLocalError('Payment date is required.');
      return;
    }
    if (description.trim().length < 3) {
      setLocalError('Description must be at least 3 characters.');
      return;
    }

    await onSubmit(record.id, {
      amount: parsed,
      paymentDate,
      description: description.trim(),
    });
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <div className="modal-header">
          <h2 className="modal-title">Edit Salary Record #{record.id} — {record.employeeName}</h2>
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

            <div className="field">
              <label className="field-label" htmlFor="rec-amount">
                Amount (INR)
              </label>
              <input
                id="rec-amount"
                className="input"
                type="number"
                step="0.01"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label className="field-label" htmlFor="rec-date">
                Payment Date
              </label>
              <input
                id="rec-date"
                className="input"
                type="date"
                value={paymentDate}
                onChange={(e) => setPaymentDate(e.target.value)}
                required
              />
            </div>

            <div className="field">
              <label className="field-label" htmlFor="rec-desc">
                Description
              </label>
              <input
                id="rec-desc"
                className="input"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
                maxLength={255}
              />
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={busy}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {busy ? 'Updating...' : 'Update Record'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
