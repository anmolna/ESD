import React from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { LogOut, ShieldCheck, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { resolveAvatarSrc } from '../utils/format';

export default function Navbar() {
  const { user, pictureUrl, isAdmin, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/', { replace: true });
  }

  if (!user) return null;

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand">
          <div className="brand-icon">4.4</div>
          <div>
            <div className="brand-title">Academic ERP — Payroll & Disbursement</div>
            <div className="brand-sub">Human Resources Module (Use Case 4.4)</div>
          </div>
        </div>

        <nav className="nav-links" aria-label="Primary Navigation">
          {isAdmin && (
            <Link
              to="/admin"
              className={`nav-link ${location.pathname === '/admin' ? 'active' : ''}`}
            >
              Accounts Console
            </Link>
          )}
          <Link
            to="/portal"
            className={`nav-link ${location.pathname === '/portal' ? 'active' : ''}`}
          >
            My Salary History
          </Link>
        </nav>

        <div className="nav-user">
          <img
            src={resolveAvatarSrc(user.photographPath, pictureUrl)}
            alt={user.fullName}
            className="avatar-sm"
          />
          <div style={{ lineHeight: 1.25 }}>
            <div style={{ fontSize: 13, fontWeight: 600 }}>{user.fullName}</div>
            <div style={{ fontSize: 11, color: '#94a3b8' }}>
              {user.departmentName} • {user.email}
            </div>
          </div>
          <span className={`badge ${isAdmin ? 'badge-admin' : 'badge-user'}`}>
            {isAdmin ? <ShieldCheck size={12} /> : <User size={12} />}
            {user.role}
          </span>
          <button
            type="button"
            onClick={handleLogout}
            className="btn btn-dark-outline btn-sm"
            title="Sign out and switch Google account"
          >
            <LogOut size={14} />
            Sign Out
          </button>
        </div>
      </div>
    </header>
  );
}
