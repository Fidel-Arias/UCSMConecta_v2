import React, { useEffect } from 'react';
import { Navigate } from 'react-router-dom';
import { useAuthStore } from '../../../store/useAuthStore';
import { authApi } from '../api/authApi';
import type { UserRole } from '../../../types';
import { Loader2 } from 'lucide-react';

interface RequireAuthProps {
  children: React.ReactNode;
  allowedRoles?: UserRole[];
}

export const RequireAuth: React.FC<RequireAuthProps> = ({ children, allowedRoles }) => {
  const { isAuthenticated, user, isLoading } = useAuthStore();
  const needsLogin = !isLoading && (!isAuthenticated || !user);

  // El inicio de sesión lo ofrece el backend: se redirige a /login (el servidor lo proxea al backend)
  useEffect(() => {
    if (needsLogin) authApi.redirectToLogin();
  }, [needsLogin]);

  if (isLoading || !isAuthenticated || !user) {
    return (
      <div
        role="status"
        aria-live="polite"
        className="min-h-screen w-full flex flex-col items-center justify-center bg-slate-900 text-white gap-3"
      >
        <Loader2 className="w-8 h-8 text-[#3EC4AB] animate-spin" />
        <span className="text-xs font-semibold tracking-wider uppercase text-slate-400">
          {isLoading ? 'Verificando sesión en UCSM Conecta...' : 'Redirigiendo al inicio de sesión...'}
        </span>
      </div>
    );
  }

  if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
    return <Navigate to="/dashboard" replace />;
  }

  return <>{children}</>;
};
