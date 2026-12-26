import React, { createContext, useContext, useEffect, useState } from 'react';
import { User } from '../types';
import { apiFetch } from '../lib/api';

interface AuthContextType {
  user: User | null;
  token: string | null;
  isGuest: boolean;
  loading: boolean;
  login: (identifier: string, password: string) => Promise<void>;
  register: (data: { username: string; displayName: string; email: string; password: string }) => Promise<void>;
  continueAsGuest: () => void;
  logout: () => void;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('parallaxa_token'));
  const [isGuest, setIsGuest] = useState<boolean>(() => localStorage.getItem('parallaxa_guest') === 'true');
  const [loading, setLoading] = useState(true);

  const refreshUser = async () => {
    const t = localStorage.getItem('parallaxa_token');
    if (!t) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const me = await apiFetch<User>('/auth/me');
      setUser(me);
    } catch {
      localStorage.removeItem('parallaxa_token');
      setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    refreshUser();
  }, []);

  const login = async (identifier: string, password: string) => {
    const res = await apiFetch<{ token: string; user: User }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email: identifier, password }),
    });
    localStorage.setItem('parallaxa_token', res.token);
    localStorage.removeItem('parallaxa_guest');
    setToken(res.token);
    setIsGuest(false);
    setUser(res.user);
  };

  const register = async (data: { username: string; displayName: string; email: string; password: string }) => {
    const res = await apiFetch<{ token: string; user: User }>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(data),
    });
    localStorage.setItem('parallaxa_token', res.token);
    localStorage.removeItem('parallaxa_guest');
    setToken(res.token);
    setIsGuest(false);
    setUser(res.user);
  };

  const continueAsGuest = () => {
    localStorage.setItem('parallaxa_guest', 'true');
    setIsGuest(true);
  };

  const logout = () => {
    localStorage.removeItem('parallaxa_token');
    localStorage.removeItem('parallaxa_guest');
    setToken(null);
    setIsGuest(false);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, isGuest, loading, login, register, continueAsGuest, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
