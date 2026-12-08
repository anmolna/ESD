import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldOff } from 'lucide-react';
import { api } from '../api/client';
import Navbar from '../components/Navbar';
import StatusBanner from '../components/StatusBanner';

export default function UnauthorizedPage() {
  const navigate = useNavigate();
  const [apiError, setApiError] = useState(null);

  async function verifyBackendRbac() {
    try {
      await api.getEmployees();
    } catch (err) {
      setApiError({
        status: err.status,
        message: err.message,
      });
    }
  }

  return (
    <div className="page-shell">
      <Navbar />
      <main className="container" style={{ maxWidth: 640, paddingTop: 48 }}>
        <div className="card">
          <div className="card-body" style={{ textAlign: 'center', padding: 36 }}>
            <ShieldOff size={44} color="#dc2626" style={{ marginBottom: 12 }} />
            <h1 style={{ margin: '0 0 8px', fontSize: 24 }}>403 — Access Denied (RBAC)</h1>
            <p style={{ margin: '0 0 20px', color: 'var(--text-muted)', fontSize: 14 }}>
              Your account has the <strong>USER</strong> role. Only employees of the{' '}
              <strong>Accounts</strong> department with the <strong>ADMIN</strong> role can access
              salary modification and disbursement controls.
            </p>

            {apiError && (
              <div style={{ textAlign: 'left', marginBottom: 16 }}>
                <StatusBanner
                  type="error"
                  status={apiError.status}
                  title="Backend RBAC Verification"
                  message={apiError.message}
                  onDismiss={() => setApiError(null)}
                />
              </div>
            )}

            <div style={{ display: 'flex', justifyContent: 'center', gap: 10, flexWrap: 'wrap' }}>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate('/portal')}
              >
                Go to My Salary History
              </button>
              <button
                type="button"
                className="btn btn-danger-outline"
                onClick={verifyBackendRbac}
              >
                Verify Backend 403 Response
              </button>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}
