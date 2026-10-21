import React from 'react';
import { Navbar, type PortalTab } from './Navbar';
import { useAuth } from '../../context/AuthContext';
import { LogOut, Radio } from 'lucide-react';
import appLogo from '../../ic_app.png';

interface ParticipantLayoutProps {
  currentTab: PortalTab;
  onSelectTab: (tab: PortalTab) => void;
  children: React.ReactNode;
}

export const ParticipantLayout: React.FC<ParticipantLayoutProps> = ({
  currentTab,
  onSelectTab,
  children,
}) => {
  const { user, logout } = useAuth();

  return (
    <div className="min-h-screen bg-slate-50/70 dark:bg-slate-950 flex flex-col">
      {/* ─── Top Header Bar ─── */}
      <header className="sticky top-0 z-30 bg-white/90 dark:bg-slate-900/90 backdrop-blur-md border-b border-slate-200/80 dark:border-slate-800">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          
          {/* Logo & Brand */}
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl overflow-hidden shadow-sm flex items-center justify-center border border-black/5 dark:border-white/10 shrink-0">
              <img src={appLogo} alt="UCSM Conecta" className="w-full h-full object-cover" />
            </div>
            <div>
              <div className="flex items-center gap-1.5">
                <span className="text-base font-black tracking-tight text-slate-900 dark:text-white">
                  UCSM<span className="text-[#3EC4AB]">Conecta</span>
                </span>
                <span className="flex items-center gap-1 text-[9px] font-black uppercase px-1.5 py-0.5 rounded-md bg-[#3EC4AB]/15 text-[#1a7a6b] dark:text-[#3EC4AB]">
                  <Radio className="w-2.5 h-2.5 animate-pulse text-emerald-500" />
                  Web
                </span>
              </div>
              <p className="text-[10px] text-slate-400 font-medium hidden sm:block">
                Portal del Participante
              </p>
            </div>
          </div>

          {/* Center Navigation on Desktop */}
          <Navbar
            currentTab={currentTab}
            onSelectTab={onSelectTab}
            onLogout={logout}
          />

          {/* Right: Desktop User Pill & Logout */}
          <div className="hidden md:flex items-center gap-3">
            {user && (
              <div className="flex items-center gap-2 text-right">
                <div className="text-xs">
                  <p className="font-bold text-slate-800 dark:text-slate-200 truncate max-w-[150px]">
                    {user.fullName}
                  </p>
                  <p className="text-[10px] text-slate-400">DNI {user.documentNumber}</p>
                </div>
              </div>
            )}
            <button
              onClick={logout}
              className="p-2 rounded-xl text-slate-400 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 transition-colors cursor-pointer"
              title="Cerrar sesión"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>

          {/* Mobile Right: Small User Badge */}
          <div className="md:hidden flex items-center gap-2">
            {user && (
              <span className="text-[11px] font-bold text-slate-600 dark:text-slate-300 bg-slate-100 dark:bg-slate-800 px-2.5 py-1 rounded-full">
                {user.documentNumber}
              </span>
            )}
          </div>
        </div>
      </header>

      {/* ─── Main Content Container (Mobile-first responsive width) ─── */}
      <main className="flex-1 w-full max-w-2xl mx-auto px-4 sm:px-6 py-6 pb-24 md:pb-12">
        {children}
      </main>

    </div>
  );
};
