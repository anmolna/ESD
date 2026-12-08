import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Users, AlertTriangle } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import StatusBanner from '../components/StatusBanner';

export default function LoginPage() {
  const { isAuthenticated, isAdmin, saveSession } = useAuth();
  const navigate = useNavigate();
  const gsiContainerRef = useRef(null);

  const [config, setConfig] = useState(null);
  const [loadingConfig, setLoadingConfig] = useState(true);
  const [signingIn, setSigningIn] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (isAuthenticated) {
      navigate(isAdmin ? '/admin' : '/portal', { replace: true });
    }
  }, [isAuthenticated, isAdmin, navigate]);

  useEffect(() => {
    let active = true;
    async function loadConfig() {
      try {
        const data = await api.getAuthConfig();
        if (active) setConfig(data);
      } catch (err) {
        if (active) {
          setError({
            status: err.status,
            message: err.message,
          });
        }
      } finally {
        if (active) setLoadingConfig(false);
      }
    }
    loadConfig();
    return () => {
      active = false;
    };
  }, []);

  const effectiveClientId =
    config?.googleClientId || import.meta.env.VITE_GOOGLE_CLIENT_ID || '';
  const isConfigured = Boolean(effectiveClientId);
  const oauthMode = config?.oauthMode || 'id_token';

  useEffect(() => {
    if (!isConfigured || oauthMode !== 'id_token' || !gsiContainerRef.current) {
      return;
    }

    const existingScript = document.getElementById('google-gsi-script');
    const renderButton = () => {
      if (!window.google?.accounts?.id || !gsiContainerRef.current) return;
      window.google.accounts.id.initialize({
        client_id: effectiveClientId,
        callback: async (response) => {
          setError(null);
          setSigningIn(true);
          try {
            const authRes = await api.loginWithGoogle({ idToken: response.credential });
            saveSession(authRes);
            navigate(authRes.employee.role === 'ADMIN' ? '/admin' : '/portal', {
              replace: true,
            });
          } catch (err) {
            setError({
              status: err.status,
              message: err.message,
              fieldErrors: err.fieldErrors,
            });
          } finally {
            setSigningIn(false);
          }
        },
      });
      gsiContainerRef.current.innerHTML = '';
      window.google.accounts.id.renderButton(gsiContainerRef.current, {
        theme: 'outline',
        size: 'large',
        width: 320,
        text: 'signin_with',
      });
    };

    if (existingScript) {
      renderButton();
      return;
    }

    const script = document.createElement('script');
    script.id = 'google-gsi-script';
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.onload = renderButton;
    document.body.appendChild(script);
  }, [isConfigured, oauthMode, effectiveClientId, navigate, saveSession]);

  function handleAuthorizationCodeSignIn() {
    if (!isConfigured) return;
    const redirectUri = config?.redirectUri || `${window.location.origin}/auth/callback`;
    const params = new URLSearchParams({
      client_id: effectiveClientId,
      redirect_uri: redirectUri,
      response_type: 'code',
      scope: 'openid email profile',
      prompt: 'select_account',
      access_type: 'online',
    });
    window.location.href = `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
  }

  return (
    <div className="login-shell">
      <div className="login-grid">
        <section className="login-hero">
          <div>
            <span
              className="badge"
              style={{ background: 'rgba(59,130,246,0.22)', color: '#bfdbfe', marginBottom: 16 }}
            >
              Academic ERP • Use Case 4.4
            </span>
            <h1 style={{ margin: '0 0 12px', fontSize: 28, lineHeight: 1.2 }}>
              Employee Salary Disbursement Portal
            </h1>
            <p style={{ margin: 0, color: '#cbd5e1', fontSize: 14 }}>
              Human Resources & Accounts payroll portal implementing role-based access control
              with Google OAuth 2.0 authentication.
            </p>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div
              style={{
                background: 'rgba(255,255,255,0.08)',
                borderRadius: 12,
                padding: 14,
                border: '1px solid rgba(255,255,255,0.12)',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, fontSize: 13 }}>
                <ShieldCheck size={16} color="#93c5fd" />
                Accounts Department (ADMIN Role)
              </div>
              <p style={{ margin: '6px 0 0', fontSize: 12, color: '#cbd5e1' }}>
                Modify employee salary details and disburse single or batch monthly payroll
                excluding the logged-in employee.
              </p>
            </div>

            <div
              style={{
                background: 'rgba(255,255,255,0.08)',
                borderRadius: 12,
                padding: 14,
                border: '1px solid rgba(255,255,255,0.12)',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, fontSize: 13 }}>
                <Users size={16} color="#5eead4" />
                Non-Accounts Employee (USER Role)
              </div>
              <p style={{ margin: '6px 0 0', fontSize: 12, color: '#cbd5e1' }}>
                View personal employee profile and salary disbursement history. Admin payroll
                actions are strictly blocked with HTTP 403.
              </p>
            </div>
          </div>
        </section>

        <section className="login-panel">
          <div>
            <h2 style={{ margin: '0 0 6px', fontSize: 22 }}>Sign in with Google</h2>
            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted)' }}>
              Use separate Google email accounts for Admin (Accounts) and Normal User login.
            </p>
          </div>

          {error && (
            <StatusBanner
              type="error"
              status={error.status}
              title="Authentication Failed"
              message={error.message}
              fieldErrors={error.fieldErrors}
              onDismiss={() => setError(null)}
            />
          )}

          {loadingConfig ? (
            <p style={{ fontSize: 13, color: 'var(--text-muted)' }}>
              Loading OAuth configuration...
            </p>
          ) : !isConfigured ? (
            <div className="banner banner-warning" style={{ marginBottom: 0 }}>
              <div style={{ display: 'flex', gap: 10 }}>
                <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
                <div>
                  <strong>Google OAuth Credentials Required</strong>
                  <p style={{ margin: '6px 0 0', fontSize: 12 }}>
                    Set <code>GOOGLE_CLIENT_ID</code> and <code>GOOGLE_CLIENT_SECRET</code> in your
                    backend environment (plus <code>APP_ADMIN_EMAIL</code> and{' '}
                    <code>APP_USER_EMAIL</code>), then restart the Spring Boot server. See{' '}
                    <code>.env.example</code> and <code>README.md</code> for setup steps.
                  </p>
                </div>
              </div>
            </div>
          ) : oauthMode === 'authorization_code' ? (
            <button
              type="button"
              onClick={handleAuthorizationCodeSignIn}
              disabled={signingIn}
              className="btn btn-primary"
              style={{ padding: '12px 18px', fontSize: 14 }}
            >
              {signingIn ? 'Authenticating...' : 'Continue with Google OAuth 2.0'}
            </button>
          ) : (
            <div ref={gsiContainerRef} style={{ minHeight: 44 }} />
          )}

          <div
            style={{
              background: 'var(--surface-muted)',
              border: '1px solid var(--border)',
              borderRadius: 10,
              padding: 12,
              fontSize: 12,
              color: 'var(--text-muted)',
            }}
          >
            <strong>RBAC Verification Rule:</strong> Access is granted only to registered emails in{' '}
            <code>employees</code>. Unregistered Google accounts receive a clean{' '}
            <code>HTTP 403 Forbidden</code> error.
          </div>
        </section>
      </div>
    </div>
  );
}
