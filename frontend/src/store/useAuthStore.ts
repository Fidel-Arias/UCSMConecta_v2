import { create } from 'zustand';
import type { User } from '../types';
import { authApi } from '../features/auth/api/authApi';

interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  setUser: (user: User) => void;
  clearAuth: () => void;
  initAuth: () => Promise<boolean>;
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  isAuthenticated: false,
  isLoading: true,

  setUser: (user) => {
    set({
      user,
      isAuthenticated: true,
      isLoading: false,
    });
  },

  clearAuth: () => {
    set({
      user: null,
      isAuthenticated: false,
      isLoading: false,
    });
    authApi.logout();
  },

  initAuth: async () => {
    try {
      set({ isLoading: true });
      const currentUser = await authApi.getCurrentUser();
      set({
        user: currentUser,
        isAuthenticated: true,
        isLoading: false,
      });
      return true;
    } catch (e) {
      set({
        user: null,
        isAuthenticated: false,
        isLoading: false,
      });
      return false;
    }
  },
}));
