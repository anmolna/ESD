import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Shield } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import StatusBanner from '../components/StatusBanner';
import { formatCurrency, formatDate, resolveAvatarSrc } from '../utils/format';

export default function UserPortalPage() {
  const { user, pictureUrl, isAdmin } = useAuth();
  const [profile, setProfile] = useState(user);
  const [salaries, setSalaries] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    async function load() {
      try {
        const [meRes, salRes] = await Promise.all([api.getMyProfile(), api.getMySalaries()]);
        if (!active) return;
        setProfile(meRes);
        setSalaries(salRes);
      } catch (err) {
        if (active) setError({ status: err.status, message: err.message });
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="page-shell">
      <Navbar />

      <main className="container">
        <StatusBanner
          type="error"
          status={error?.status}
          title="Unable to Load Personal Salary History"
          message={error?.message}
          onDismiss={() => setError(null)}
        />

        {profile && (
          <section className="card" style={{ marginBottom: 22 }}>
            <div
              className="card-body"
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                flexWrap: 'wrap',
                gap: 16,
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
                <img
                  src={resolveAvatarSrc(profile.photographPath, pictureUrl)}
                  alt={profile.fullName}
                  className="avatar-lg"
                />
                <div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <h1 style={{ margin: 0, fontSize: 22 }}>{profile.fullName}</h1>
                    <span className={`badge ${isAdmin ? 'badge-admin' : 'badge-user'}`}>
                      {profile.role}
                    </span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-muted)', marginTop: 4 }}>
                    {profile.title} • {profile.departmentName} Department • {profile.email}
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', gap: 24, flexWrap: 'wrap' }}>
                <div>
                  <div className="kpi-label">Configured Monthly Salary</div>
                  <div style={{ fontSize: 20, fontWeight: 700 }}>
                    {formatCurrency(profile.baseSalary)}
                  </div>
                </div>
                <div>
                  <div className="kpi-label">Total Received</div>
                  <div style={{ fontSize: 20, fontWeight: 700, color: 'var(--accent)' }}>
                    {formatCurrency(profile.totalDisbursed)}
                  </div>
                </div>
              </div>
            </div>
          </section>
        )}

        {!isAdmin && (
          <div className="banner banner-warning">
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <Shield size={18} />
              <span>
                Signed in as <strong>Normal User</strong> ({profile?.departmentName} department).
                Salary modification and payroll disbursement are restricted to Accounts department{' '}
                <code>ADMIN</code> users.{' '}
                <Link to="/admin" style={{ textDecoration: 'underline', fontWeight: 600 }}>
                  Test Admin Route RBAC
                </Link>
              </span>
            </div>
          </div>
        )}

        <section className="card">
          <div className="card-body">
            <h2 style={{ margin: '0 0 14px', fontSize: 17 }}>
              My Salary Disbursement History ({salaries.length})
            </h2>
            {loading ? (
              <p style={{ color: 'var(--text-muted)' }}>Loading your salary records...</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Record ID</th>
                      <th>Payment Date</th>
                      <th>Amount</th>
                      <th>Description</th>
                    </tr>
                  </thead>
                  <tbody>
                    {salaries.length === 0 ? (
                      <tr>
                        <td colSpan={4} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>
                          No salary disbursements have been recorded for your account yet.
                        </td>
                      </tr>
                    ) : (
                      salaries.map((rec) => (
                        <tr key={rec.id}>
                          <td>#{rec.id}</td>
                          <td>{formatDate(rec.paymentDate)}</td>
                          <td style={{ fontWeight: 700 }}>{formatCurrency(rec.amount)}</td>
                          <td>{rec.description}</td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}
