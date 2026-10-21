import React from 'react';
import { User, Presentation, MessageSquare, LogOut } from 'lucide-react';

export type PortalTab = 'profile' | 'ponencias' | 'comentarios';

interface NavbarProps {
  currentTab: PortalTab;
  onSelectTab: (tab: PortalTab) => void;
  onLogout: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  currentTab,
  onSelectTab,
  onLogout,
}) => {
  const navItems = [
    {
      id: 'profile' as PortalTab,
      label: 'Perfil',
      icon: User,
    },
    {
      id: 'ponencias' as PortalTab,
      label: 'Ponencias',
      icon: Presentation,
    },
    {
      id: 'comentarios' as PortalTab,
      label: 'Comentarios',
      icon: MessageSquare,
    },
  ];

  return (
    <>
      {/* ─── Bottom Navigation Bar (Mobile / Tablet) ─── */}
      <nav 
        aria-label="Navegación móvil"
        className="fixed bottom-0 left-0 right-0 z-40 bg-white/95 dark:bg-slate-900/95 backdrop-blur-lg border-t border-slate-200/80 dark:border-slate-800 md:hidden pb-safe"
      >
        <div className="max-w-md mx-auto grid grid-cols-4 px-2 py-1.5">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = currentTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => onSelectTab(item.id)}
                className={`flex flex-col items-center justify-center py-1.5 px-2 rounded-2xl transition-all cursor-pointer ${
                  isActive
                    ? 'text-slate-900 dark:text-white font-bold'
                    : 'text-slate-400 hover:text-slate-600 dark:hover:text-slate-300 font-medium'
                }`}
              >
                <div
                  className={`p-1.5 rounded-full transition-all ${
                    isActive ? 'bg-[#92F0EA]/50 dark:bg-[#3EC4AB]/25 text-[#178573] dark:text-[#3EC4AB]' : ''
                  }`}
                >
                  <Icon className="w-5 h-5" />
                </div>
                <span className="text-[11px] mt-0.5 tracking-tight">{item.label}</span>
              </button>
            );
          })}

          {/* Salir Button */}
          <button
            onClick={onLogout}
            className="flex flex-col items-center justify-center py-1.5 px-2 rounded-2xl text-slate-400 hover:text-rose-600 transition-all cursor-pointer font-medium"
          >
            <div className="p-1.5 rounded-full hover:bg-rose-50 dark:hover:bg-rose-950/30">
              <LogOut className="w-5 h-5" />
            </div>
            <span className="text-[11px] mt-0.5 tracking-tight">Salir</span>
          </button>
        </div>
      </nav>

      {/* ─── Desktop Header Navigation (md: screens) ─── */}
      <div className="hidden md:flex items-center gap-1 bg-slate-100 dark:bg-slate-800/60 p-1 rounded-2xl border border-slate-200/60 dark:border-slate-700/60">
        {navItems.map((item) => {
          const Icon = item.icon;
          const isActive = currentTab === item.id;
          return (
            <button
              key={item.id}
              onClick={() => onSelectTab(item.id)}
              className={`flex items-center gap-2 px-3.5 py-1.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                isActive
                  ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-xs'
                  : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <Icon className={`w-4 h-4 ${isActive ? 'text-[#3EC4AB]' : ''}`} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </div>
    </>
  );
};
