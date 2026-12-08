import React from 'react';
import { AlertCircle, CheckCircle2, AlertTriangle, X } from 'lucide-react';

export default function StatusBanner({ type = 'error', title, message, status, fieldErrors, onDismiss }) {
  if (!message) return null;

  const className =
    type === 'success'
      ? 'banner banner-success'
      : type === 'warning'
      ? 'banner banner-warning'
      : 'banner banner-error';

  const Icon =
    type === 'success' ? CheckCircle2 : type === 'warning' ? AlertTriangle : AlertCircle;

  const fieldEntries = fieldErrors ? Object.entries(fieldErrors) : [];

  return (
    <div className={className} role="alert">
      <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
        <Icon size={18} style={{ flexShrink: 0, marginTop: 2 }} />
        <div>
          <div style={{ fontWeight: 700 }}>
            {status ? `HTTP ${status} — ` : ''}
            {title || (type === 'success' ? 'Operation Successful' : 'Error')}
          </div>
          <div style={{ marginTop: 2 }}>{message}</div>
          {fieldEntries.length > 0 && (
            <ul style={{ margin: '6px 0 0', paddingLeft: 18 }}>
              {fieldEntries.map(([field, err]) => (
                <li key={field}>
                  <strong>{field}:</strong> {err}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          aria-label="Dismiss notification"
          style={{
            background: 'none',
            border: 'none',
            color: 'inherit',
            cursor: 'pointer',
            padding: 2,
          }}
        >
          <X size={16} />
        </button>
      )}
    </div>
  );
}
