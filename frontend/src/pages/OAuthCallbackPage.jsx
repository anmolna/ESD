import React, { useEffect, useRef, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import StatusBanner from '../components/StatusBanner';

export default function OAuthCallbackPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { saveSession } = useAuth();
  const submittedRef = useRef(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (submittedRef.current) return;
    submittedRef.current = true;

    const oauthError = searchParams.get('error');
    if (oauthError) {
      setError({
        status: 401,
        message: `Google OAuth sign-in was cancelled or denied (${oauthError}).`,
      });
      return;
    }

    const code = searchParams.get('code');
    if (!code) {
      setError({
        status: 400,
        message: 'Missing Google OAuth authorization code in callback URL.',
      });
      return;
    }

    async function exchangeCode() {
      try {
        const redirectUri = `${window.location.origin}${window.location.pathname}`;
        const authRes = await api.loginWithGoogle({ code, redirectUri });
        saveSession(authRes);
        navigate(authRes.employee.role === 'ADMIN' ? '/admin' : '/portal', { replace: true });
      } catch (err) {
        setError({
          status: err.status,
          message: err.message,
          fieldErrors: err.fieldErrors,
        });
      }
    }

    exchangeCode();
  }, [searchParams, saveSession, navigate]);

  return (
    <div className="login-shell">
      <div className="card" style={{ width: '100%', maxWidth: 480 }}>
        <div className="card-body">
          <h2 style={{ marginTop: 0 }}>Completing Google Sign-In...</h2>
          {!error ? (
            <p style={{ color: 'var(--text-muted)', fontSize: 14 }}>
              Verifying your Google identity and checking RBAC role permissions...
            </p>
          ) : (
            <>
              <StatusBanner
                type="error"
                status={error.status}
                title="Google Sign-In Rejected"
                message={error.message}
                fieldErrors={error.fieldErrors}
              />
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate('/', { replace: true })}
              >
                Back to Login & Switch Account
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
