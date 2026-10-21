import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { portalApi } from '../api/portalApi';
import { apiClient } from '../api/apiClient';
import type { AuthUser } from '../types/portalTypes';

interface AuthContextType {
  user: AuthUser | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const logout = useCallback(async () => {
    try {
      await portalApi.logout();
    } finally {
      setUser(null);
    }
  }, []);

  const refreshUser = useCallback(async () => {
    try {
      const currentUser = await portalApi.getCurrentUser();
      setUser(currentUser);
    } catch (_) {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    // Escuchar respuestas 401
    apiClient.setOnUnauthorized(() => {
      setUser(null);
    });

    // Cargar usuario inicial al arrancar
    const initAuth = async () => {
      setIsLoading(true);
      try {
        await refreshUser();
      } finally {
        setIsLoading(false);
      }
    };

    initAuth();
  }, [refreshUser]);

  const login = async (username: string, password: string) => {
    const authUser = await portalApi.login(username, password);
    setUser(authUser);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        isLoading,
        login,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
