import React, { useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { LoginForm } from './components/auth/LoginForm';
import { ParticipantLayout } from './components/layout/ParticipantLayout';
import type { PortalTab } from './components/layout/Navbar';
import { ProfilePage } from './pages/ProfilePage';
import { PresentationsPage } from './pages/PresentationsPage';
import { CommentsPage } from './pages/CommentsPage';
import { Loader2 } from 'lucide-react';
import appLogo from './ic_app.png';
import './index.css';

const MainAppContent: React.FC = () => {
  const { isAuthenticated, isLoading } = useAuth();
  const [currentTab, setCurrentTab] = useState<PortalTab>('profile');

  // Splash screen mientras se verifica la sesión existente
  if (isLoading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-slate-50 dark:bg-slate-950 p-4">
        <div className="flex flex-col items-center gap-4 animate-in fade-in zoom-in-95 duration-300">
          <div className="w-20 h-20 rounded-2xl overflow-hidden shadow-xl shadow-emerald-500/25 flex items-center justify-center border border-black/5 dark:border-white/10">
            <img src={appLogo} alt="UCSM Conecta" className="w-full h-full object-cover" />
          </div>
          <div className="text-center">
            <h1 className="text-2xl font-black text-slate-900 dark:text-white tracking-tight">
              UCSM<span className="text-[#3EC4AB]">Conecta</span>
            </h1>
            <p className="text-xs text-slate-400 font-medium mt-0.5">
              Cargando portal...
            </p>
          </div>
          <Loader2 className="w-5 h-5 animate-spin text-[#3EC4AB] mt-2" />
        </div>
      </div>
    );
  }

  // Si no está autenticado, mostramos el login del participante
  if (!isAuthenticated) {
    return (
      <div className="min-h-screen bg-slate-50/60 dark:bg-slate-950 flex items-center justify-center p-4">
        <LoginForm />
      </div>
    );
  }

  // Vista principal con layout responsivo y tabs
  return (
    <ParticipantLayout currentTab={currentTab} onSelectTab={setCurrentTab}>
      {currentTab === 'profile' && <ProfilePage />}
      {currentTab === 'ponencias' && <PresentationsPage />}
      {currentTab === 'comentarios' && <CommentsPage />}
    </ParticipantLayout>
  );
};

export function App() {
  return (
    <AuthProvider>
      <MainAppContent />
    </AuthProvider>
  );
}

export default App;
