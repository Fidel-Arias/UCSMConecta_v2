import React, { useEffect } from 'react';
import { NavLink } from 'react-router-dom';
import { 
  LayoutDashboard, 
  GraduationCap,
  Award,
  Calendar, 
  Users, 
  Presentation, 
  CheckCircle2, 
  FileSpreadsheet, 
  Mail,
  MapPin,
  ShieldCheck, 
  UserCheck,
  ScanQrCode,
  UserX,
  BarChart3,
  MessageSquare,
  LogOut,
  X
} from 'lucide-react';
import { useAuthStore } from '../../store/useAuthStore';
import icAppLogo from '../../ic_app.png';

interface SidebarProps {
  isOpen: boolean;
  onClose?: () => void;
}

const formatRoleLabel = (role?: string): string => {
  if (!role) return 'ORGANIZADOR';
  const cleanRole = role.replace(/^ROLE_/, '').toUpperCase();
  switch (cleanRole) {
    case 'SUPER_ADMIN':
      return 'SUPER ADMINISTRADOR';
    case 'ADMIN':
      return 'ADMINISTRADOR';
    case 'ORGANIZER':
      return 'ORGANIZADOR';
    case 'COLLABORATOR':
      return 'COLABORADOR';
    case 'ATTENDANCE_STAFF':
      return 'STAFF ASISTENCIA';
    case 'REFRESHMENT_STAFF':
      return 'STAFF REFRIGERIO';
    case 'STUDENT':
      return 'ESTUDIANTE';
    default:
      return cleanRole.replace(/_/g, ' ');
  }
};

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  const { user, clearAuth } = useAuthStore();

  // En móvil, el menú se cierra con la tecla Escape y bloquea el scroll de la página mientras está abierto
  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', onKeyDown);
    const isMobile = window.matchMedia('(max-width: 767px)').matches;
    const previousOverflow = document.body.style.overflow;
    if (isMobile) document.body.style.overflow = 'hidden';
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      document.body.style.overflow = previousOverflow;
    };
  }, [isOpen, onClose]);
  const isSuperAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ROLE_SUPER_ADMIN';

  const navItems = [
    { label: 'Dashboard', path: '/dashboard', icon: LayoutDashboard },
    ...(isSuperAdmin ? [{ label: 'Escuelas Profesionales', path: '/schools', icon: GraduationCap }] : []),
    ...(isSuperAdmin ? [{ label: 'Grados Académicos', path: '/degrees', icon: Award }] : []),
    { label: 'Ubicaciones & Aulas', path: '/locations', icon: MapPin },
    { label: 'Congresos', path: '/congresses', icon: Calendar },
    { label: 'Participantes', path: '/participants', icon: Users },
    { label: 'Ponencias & Salas', path: '/sessions', icon: Presentation },
    { label: 'Inscripción a Ponencias', path: '/presentation-registrations', icon: UserX },
    { label: 'Asistencia & QRs', path: '/attendance', icon: CheckCircle2 },
    { label: 'Comentarios', path: '/comments', icon: MessageSquare },
    { label: 'Reportes', path: '/reports', icon: BarChart3 },
    { label: 'Importación Masiva', path: '/participants/import', icon: FileSpreadsheet },
    { label: 'Envío de Credenciales', path: '/credential-mails', icon: Mail },
    { label: 'Auditoría', path: '/audit', icon: ShieldCheck },
    ...(isSuperAdmin ? [{ label: 'Identificar QR', path: '/qr-identify', icon: ScanQrCode }] : []),
    ...(isSuperAdmin ? [{ label: 'Administradores', path: '/admins', icon: UserCheck }] : []),
  ];

  return (
    <>
    {/* Fondo oscuro: solo móvil. Tocarlo cierra el menú */}
    <div
      aria-hidden="true"
      onClick={onClose}
      className={`fixed inset-0 z-[35] bg-slate-950/60 backdrop-blur-[1px] transition-opacity duration-300 md:hidden ${
        isOpen ? 'opacity-100' : 'pointer-events-none opacity-0'
      }`}
    />
    <aside
      id="sidebar-navigation"
      aria-label="Menú principal"
      className={`fixed top-0 left-0 z-40 w-64 h-screen transition-transform duration-300 bg-slate-900 text-slate-100 border-r border-slate-800 flex flex-col ${
        isOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
      }`}
    >
      {/* Sidebar Header / Brand */}
      <div className="h-16 flex items-center px-6 border-b border-slate-800 gap-3">
        <div className="w-8 h-8 rounded-lg overflow-hidden flex items-center justify-center shadow-md shrink-0 border border-white/10">
          <img src={icAppLogo} alt="UCSMConecta Logo" className="w-full h-full object-cover" />
        </div>
        <div className="flex flex-col min-w-0">
          <span className="font-bold text-sm tracking-tight">UCSMConecta</span>
          <span className="text-[10px] text-teal-400 font-medium tracking-wide uppercase">
            Panel de Gestión
          </span>
        </div>
        {/* Cerrar menú: solo móvil */}
        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar menú"
          className="ml-auto -mr-2 flex size-10 shrink-0 items-center justify-center rounded-lg text-slate-400 hover:text-slate-100 hover:bg-slate-800/60 transition-colors md:hidden"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      {/* Navigation Links */}
      <div className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.path}
              to={item.path}
              onClick={onClose}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-[#3EC4AB] text-slate-950 font-semibold shadow-lg shadow-[#3EC4AB]/20'
                    : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800/60'
                }`
              }
            >
              <Icon className="w-4 h-4 shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </div>

      {/* User Footer & Logout */}
      <div className="p-4 border-t border-slate-800 bg-slate-950/50">
        <div className="flex items-center justify-between gap-3">
          <div className="flex flex-col min-w-0">
            <span className="text-xs font-bold text-slate-200 truncate">
              {user?.fullName || 'Usuario UCSM'}
            </span>
            <span className="text-[10px] font-semibold text-[#3EC4AB] uppercase tracking-wider truncate">
              {formatRoleLabel(user?.role)}
            </span>
          </div>
          <button
            onClick={clearAuth}
            title="Cerrar Sesión"
            className="p-2 text-slate-400 hover:text-red-400 hover:bg-red-950/30 rounded-lg transition-colors"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </div>
    </aside>
    </>
  );
};
