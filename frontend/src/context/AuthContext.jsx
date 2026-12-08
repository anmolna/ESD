import React, { createContext, useContext, useEffect, useState } from 'react';
import { api } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('erp_token'));
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('erp_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [pictureUrl, setPictureUrl] = useState(() => localStorage.getItem('erp_picture') || '');
  const [loading, setLoading] = useState(Boolean(token));

  useEffect(() => {
    let active = true;
    async function verifySession() {
      if (!token) {
        setLoading(false);
        return;
      }
      try {
        const profile = await api.getMyProfile();
        if (!active) return;
        setUser(profile);
        localStorage.setItem('erp_user', JSON.stringify(profile));
      } catch {
        if (!active) return;
        logout();
      } finally {
        if (active) setLoading(false);
      }
    }
    verifySession();
    return () => {
      active = false;
    };
  }, [token]);

  function saveSession(authResponse) {
    localStorage.setItem('erp_token', authResponse.token);
    localStorage.setItem('erp_user', JSON.stringify(authResponse.employee));
    if (authResponse.googlePictureUrl) {
      localStorage.setItem('erp_picture', authResponse.googlePictureUrl);
      setPictureUrl(authResponse.googlePictureUrl);
    } else {
      localStorage.removeItem('erp_picture');
      setPictureUrl('');
    }
    setToken(authResponse.token);
    setUser(authResponse.employee);
  }

  function logout() {
    localStorage.removeItem('erp_token');
    localStorage.removeItem('erp_user');
    localStorage.removeItem('erp_picture');
    setToken(null);
    setUser(null);
    setPictureUrl('');
  }

  const value = {
    token,
    user,
    pictureUrl,
    loading,
    isAuthenticated: Boolean(token && user),
    isAdmin: user?.role === 'ADMIN',
    saveSession,
    logout,
    setUser,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
