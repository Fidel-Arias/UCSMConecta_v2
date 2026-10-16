import React, { useState, useEffect, useCallback } from 'react';
import { Shield, Plus, Search, RefreshCw, UserCheck, UserX, Award, AlertTriangle } from 'lucide-react';
import type { AdminUser, CreateAdminRequest, UpdateAdminRequest } from '../types/adminTypes';
import { adminApi } from '../api/adminApi';
import { AdminListTable } from '../components/AdminListTable';
import { AdminModal } from '../components/AdminModal';
import { useAuthStore } from '../../../store/useAuthStore';

export const AdminsPage: React.FC = () => {
  const { user } = useAuthStore();
  const isSuperAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ROLE_SUPER_ADMIN';

  const [admins, setAdmins] = useState<AdminUser[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [activeFilter, setActiveFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL');

  // Paginación
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modal
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [adminToEdit, setAdminToEdit] = useState<AdminUser | null>(null);

  // Toast
  const [toast, setToast] = useState<{ message: string; type: 'success' | 'error' } | null>(null);

  const showToast = (message: string, type: 'success' | 'error' = 'success') => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 4000);
  };

  const fetchAdmins = useCallback(async () => {
    if (!isSuperAdmin) return;
    try {
      setIsLoading(true);
      const activeParam = activeFilter === 'ALL' ? undefined : activeFilter === 'ACTIVE';
      const data = await adminApi.getAdmins({
        search: searchTerm.trim() || undefined,
        active: activeParam,
        page: currentPage,
        size: 20,
      });
      setAdmins(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err) {
      console.error('Error cargando administradores:', err);
      showToast('Error al cargar la lista de administradores.', 'error');
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm, activeFilter, currentPage, isSuperAdmin]);

  useEffect(() => {
    fetchAdmins();
  }, [fetchAdmins]);

  const handleCreateOrUpdate = async (
    data: CreateAdminRequest | UpdateAdminRequest,
    userCode?: string
  ) => {
    if (userCode) {
      await adminApi.updateAdmin(userCode, data as UpdateAdminRequest);
      showToast('Administrador actualizado exitosamente.');
    } else {
      await adminApi.createAdmin(data as CreateAdminRequest);
      showToast('Administrador registrado exitosamente.');
    }
    fetchAdmins();
  };

  const handleEditClick = (admin: AdminUser) => {
    setAdminToEdit(admin);
    setIsModalOpen(true);
  };

  const handleToggleActive = async (admin: AdminUser) => {
    try {
      const newStatus = !admin.isActive;
      await adminApi.updateAdmin(admin.userCode, { isActive: newStatus });
      showToast(
        `Administrador ${admin.fullName} ${newStatus ? 'activado' : 'desactivado'} correctamente.`
      );
      fetchAdmins();
    } catch (e) {
      console.error('Error cambiando estado del administrador:', e);
      showToast('No se pudo actualizar el estado del administrador.', 'error');
    }
  };

  // Si no es Super Admin
  if (!isSuperAdmin) {
    return (
      <div className="p-8 max-w-xl mx-auto text-center my-12 bg-rose-50 dark:bg-rose-950/20 border border-rose-200 dark:border-rose-900/50 rounded-3xl animate-fade-in">
        <AlertTriangle className="w-12 h-12 text-rose-500 mx-auto mb-3" />
        <h2 className="text-lg font-bold text-slate-900 dark:text-white">Acceso Restringido</h2>
        <p className="text-xs text-slate-600 dark:text-slate-400 mt-2">
          Esta sección está reservada exclusivamente para el rol <strong>SUPER_ADMIN</strong>. No tienes los permisos necesarios para gestionar administradores.
        </p>
      </div>
    );
  }

  const activeCount = admins.filter((a) => a.isActive).length;
  const inactiveCount = admins.filter((a) => !a.isActive).length;
  const totalAssignedCongresses = admins.reduce((sum, a) => sum + a.assignedCongresses.length, 0);

  return (
    <div className="space-y-6 pb-12 animate-fade-in">
      {/* Toast Notification */}
      {toast && (
        <div
          className={`fixed bottom-6 right-6 z-50 px-4 py-3 rounded-2xl shadow-2xl border text-xs font-semibold flex items-center gap-2 animate-bounce ${
            toast.type === 'success'
              ? 'bg-emerald-500 text-slate-950 border-emerald-400'
              : 'bg-rose-600 text-white border-rose-500'
          }`}
        >
          <span>{toast.message}</span>
        </div>
      )}

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 dark:text-white tracking-tight">
              Gestión de Administradores
            </h1>
            <span className="px-2.5 py-0.5 rounded-full text-[10px] font-extrabold bg-amber-500/10 text-amber-500 border border-amber-500/20 uppercase tracking-wider">
              SUPER ADMIN
            </span>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Administra cuentas de gestores y asigna permisos específicos por congreso.
          </p>
        </div>

        <button
          onClick={() => {
            setAdminToEdit(null);
            setIsModalOpen(true);
          }}
          className="flex items-center justify-center gap-2 px-4 py-2.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-2xl hover:bg-[#3EC4AB]/90 transition-all shadow-lg shadow-[#3EC4AB]/20 shrink-0"
        >
          <Plus className="w-4 h-4" />
          <span>Nuevo Administrador</span>
        </button>
      </div>

      {/* Metric Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 shadow-sm flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
            <Shield className="w-6 h-6" />
          </div>
          <div>
            <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Total Admins</span>
            <h3 className="text-xl font-black text-slate-900 dark:text-white">{totalElements}</h3>
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 shadow-sm flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-emerald-500/10 text-emerald-500">
            <UserCheck className="w-6 h-6" />
          </div>
          <div>
            <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Activos en Página</span>
            <h3 className="text-xl font-black text-slate-900 dark:text-white">{activeCount}</h3>
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 shadow-sm flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-rose-500/10 text-rose-500">
            <UserX className="w-6 h-6" />
          </div>
          <div>
            <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Inactivos en Página</span>
            <h3 className="text-xl font-black text-slate-900 dark:text-white">{inactiveCount}</h3>
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 shadow-sm flex items-center gap-4">
          <div className="p-3 rounded-2xl bg-indigo-500/10 text-indigo-500">
            <Award className="w-6 h-6" />
          </div>
          <div>
            <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider">Asignaciones a Congresos</span>
            <h3 className="text-xl font-black text-slate-900 dark:text-white">{totalAssignedCongresses}</h3>
          </div>
        </div>
      </div>

      {/* Control Bar: Search and Status Filters */}
      <div className="flex flex-col md:flex-row items-stretch md:items-center justify-between gap-3 p-2 bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 rounded-2xl">
        {/* Search input */}
        <div className="relative flex-1">
          <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => {
              setSearchTerm(e.target.value);
              setCurrentPage(0);
            }}
            placeholder="Buscar administrador por nombre, DNI o correo..."
            className="w-full pl-10 pr-4 py-2 text-xs rounded-xl bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white border-0 outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {/* Status Filter Tabs */}
        <div className="flex items-center gap-1 bg-slate-100 dark:bg-slate-800/60 p-1 rounded-xl">
          <button
            onClick={() => {
              setActiveFilter('ALL');
              setCurrentPage(0);
            }}
            className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all ${
              activeFilter === 'ALL'
                ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
            }`}
          >
            Todos
          </button>
          <button
            onClick={() => {
              setActiveFilter('ACTIVE');
              setCurrentPage(0);
            }}
            className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all ${
              activeFilter === 'ACTIVE'
                ? 'bg-white dark:bg-slate-700 text-emerald-600 dark:text-emerald-400 shadow-sm'
                : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
            }`}
          >
            Activos
          </button>
          <button
            onClick={() => {
              setActiveFilter('INACTIVE');
              setCurrentPage(0);
            }}
            className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-all ${
              activeFilter === 'INACTIVE'
                ? 'bg-white dark:bg-slate-700 text-rose-600 dark:text-rose-400 shadow-sm'
                : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
            }`}
          >
            Inactivos
          </button>
        </div>

        {/* Refresh button */}
        <button
          onClick={fetchAdmins}
          title="Recargar datos"
          className="p-2 rounded-xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors shrink-0"
        >
          <RefreshCw className="w-4 h-4" />
        </button>
      </div>

      {/* Admin List Table */}
      <AdminListTable
        admins={admins}
        isLoading={isLoading}
        onEdit={handleEditClick}
        onToggleActive={handleToggleActive}
        currentPage={currentPage}
        totalPages={totalPages}
        totalElements={totalElements}
        pageSize={20}
        onPageChange={(newPage) => setCurrentPage(newPage)}
      />

      {/* Modal Form */}
      <AdminModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmit={handleCreateOrUpdate}
        adminToEdit={adminToEdit}
      />
    </div>
  );
};
