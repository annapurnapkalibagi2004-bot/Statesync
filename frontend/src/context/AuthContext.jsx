import React, { createContext, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const stored = localStorage.getItem('statesync_user');
    return stored ? JSON.parse(stored) : null;
  });
  const [token, setToken] = useState(() => localStorage.getItem('statesync_token'));
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const handleUnauthorized = () => {
      setToken(null);
      setUser(null);
    };
    window.addEventListener('statesync:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('statesync:unauthorized', handleUnauthorized);
  }, []);

  useEffect(() => {
    if (token && !user && navigator.onLine) {
      authService.getProfile()
        .then((profile) => {
          setUser(profile);
          localStorage.setItem('statesync_user', JSON.stringify(profile));
        })
        .catch(() => {
          // Keep offline cached state if offline; otherwise clear
        });
    }
  }, [token, user]);

  const persistSession = (authResponse) => {
    localStorage.setItem('statesync_token', authResponse.token);
    localStorage.setItem('statesync_user', JSON.stringify(authResponse.user));
    if (authResponse.sessionTokenId) {
      localStorage.setItem('statesync_session_token', authResponse.sessionTokenId);
    }
    setToken(authResponse.token);
    setUser(authResponse.user);
  };

  const login = async (emailOrUsername, password) => {
    setLoading(true);
    try {
      const res = await authService.login(emailOrUsername, password);
      persistSession(res);
      return res;
    } finally {
      setLoading(false);
    }
  };

  const register = async (form) => {
    setLoading(true);
    try {
      const res = await authService.register(form);
      persistSession(res);
      return res;
    } finally {
      setLoading(false);
    }
  };

  const logout = async () => {
    await authService.logout();
    localStorage.removeItem('statesync_token');
    localStorage.removeItem('statesync_user');
    localStorage.removeItem('statesync_session_token');
    setToken(null);
    setUser(null);
  };

  const refreshProfile = async () => {
    const profile = await authService.getProfile();
    setUser(profile);
    localStorage.setItem('statesync_user', JSON.stringify(profile));
    return profile;
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token),
        loading,
        login,
        register,
        logout,
        refreshProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
