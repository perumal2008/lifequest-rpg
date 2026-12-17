import React, { createContext, useContext, useEffect, useState } from 'react';
import { apiClient, getStoredSession, setStoredSession } from '../services/apiClient';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => getStoredSession());
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const onExpired = () => setSession(null);
    window.addEventListener('lifequest:session-expired', onExpired);
    return () => window.removeEventListener('lifequest:session-expired', onExpired);
  }, []);

  const persistAuth = (authData) => {
    setStoredSession(authData);
    setSession(authData);
    return authData;
  };

  const login = async (email, password) => {
    setLoading(true);
    try {
      const res = await apiClient.post('/auth/login', { email, password });
      return persistAuth(res.data.data);
    } finally {
      setLoading(false);
    }
  };

  const register = async (playerName, email, password) => {
    setLoading(true);
    try {
      const res = await apiClient.post('/auth/register', { playerName, email, password });
      return persistAuth(res.data.data);
    } finally {
      setLoading(false);
    }
  };

  const logout = async () => {
    try {
      if (session?.accessToken) {
        await apiClient.post('/auth/logout');
      }
    } catch {
      // clear local session regardless
    } finally {
      setStoredSession(null);
      setSession(null);
    }
  };

  const markOnboardingComplete = () => {
    if (!session) return;
    persistAuth({ ...session, onboardingCompleted: true });
  };

  return (
    <AuthContext.Provider
      value={{
        session,
        isAuthenticated: Boolean(session?.accessToken),
        loading,
        login,
        register,
        logout,
        markOnboardingComplete,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
