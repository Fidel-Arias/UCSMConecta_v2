import React, { useState, useEffect, useCallback } from 'react';
import { 
  GraduationCap, 
  Plus, 
  Search, 
  Filter, 
  CheckCircle, 
  XCircle, 
  RefreshCw 
} from 'lucide-react';
import { schoolsApi } from '../api/schoolsApi';
import type { ProfessionalSchool, CreateProfessionalSchoolDTO, UpdateProfessionalSchoolDTO } from '../types/schoolTypes';
import { SchoolListTable } from '../components/SchoolListTable';
import { SchoolModal } from '../components/SchoolModal';
import { useAuthStore } from '../../../store/useAuthStore';

export const SchoolsPage: React.FC = () => {
  const { user } = useAuthStore();
  const isSuperAdmin = user?.role === 'ADMIN' || user?.role === 'SUPER_ADMIN';

  const [schools, setSchools] = useState<ProfessionalSchool[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);
  
  // Paginación
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modales y notificaciones
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [schoolToEdit, setSchoolToEdit] = useState<ProfessionalSchool | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const fetchSchools = useCallback(async () => {
    try {
      setIsLoading(true);
      const data = await schoolsApi.getSchools({
        search: searchTerm.trim() || undefined,
        active: activeFilter,
        page: currentPage,
        size: 15,
      });
      setSchools(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err: any) {
      console.error('Error al cargar escuelas profesionales:', err);
      setToastMessage('Error al conectar con el servidor.');
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm, activeFilter, currentPage]);

  useEffect(() => {
    fetchSchools();
  }, [fetchSchools]);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const handleOpenCreateModal = () => {
    setSchoolToEdit(null);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (school: ProfessionalSchool) => {
    setSchoolToEdit(school);
    setIsModalOpen(true);
  };

  const handleCreateSchool = async (dto: CreateProfessionalSchoolDTO) => {
    await schoolsApi.createSchool(dto);
    showToast(`Escuela "${dto.name}" creada exitosamente.`);
    fetchSchools();
  };

  const handleUpdateSchool = async (code: string, dto: UpdateProfessionalSchoolDTO) => {
    await schoolsApi.updateSchool(code, dto);
    showToast('Escuela profesional actualizada exitosamente.');
    fetchSchools();
  };

  const handleToggleActive = async (school: ProfessionalSchool) => {
    try {
      await schoolsApi.updateSchool(school.code, {
        isActive: !school.isActive,
      });
      showToast(
        `Escuela "${school.name}" ${!school.isActive ? 'activada' : 'desactivada'} correctamente.`
      );
      fetchSchools();
    } catch (err: any) {
      showToast('No se pudo cambiar el estado de la escuela.');
    }
  };

  const activeCount = schools.filter((s) => s.isActive).length;
  const inactiveCount = schools.filter((s) => !s.isActive).length;

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header & Acciones */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <GraduationCap className="w-4 h-4" />
            <span>Gestión Académica</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Escuelas Profesionales
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Administra las facultades y escuelas universitarias para la clasificación de congresos y participantes.
          </p>
        </div>

        {isSuperAdmin && (
          <button
            onClick={handleOpenCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-[#3EC4AB]/20 transition-all hover:scale-105"
          >
            <Plus className="w-4 h-4" />
            <span>Nueva Escuela</span>
          </button>
        )}
      </div>

      {/* Tarjetas de Métricas Rápidas */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Total Registradas</span>
            <div className="text-2xl font-bold text-slate-900 dark:text-white mt-1">
              {totalElements}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
            <GraduationCap className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Escuelas Activas</span>
            <div className="text-2xl font-bold text-emerald-600 dark:text-emerald-400 mt-1">
              {activeCount}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400">
            <CheckCircle className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Inactivas</span>
            <div className="text-2xl font-bold text-slate-400 mt-1">
              {inactiveCount}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-400">
            <XCircle className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Barra de Búsqueda y Filtros */}
      <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-3 shadow-sm">
        {/* Input Búsqueda */}
        <div className="relative w-full sm:w-80">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => {
              setSearchTerm(e.target.value);
              setCurrentPage(0);
            }}
            placeholder="Buscar por clave o nombre..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {/* Filtro por Estado */}
        <div className="flex items-center gap-2 w-full sm:w-auto justify-end">
          <div className="flex items-center gap-1.5 text-xs text-slate-500 font-medium mr-1">
            <Filter className="w-3.5 h-3.5" />
            <span>Estado:</span>
          </div>

          <div className="inline-flex rounded-xl p-1 bg-slate-100 dark:bg-slate-800 text-xs">
            <button
              onClick={() => { setActiveFilter(undefined); setCurrentPage(0); }}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === undefined
                  ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Todas
            </button>
            <button
              onClick={() => { setActiveFilter(true); setCurrentPage(0); }}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === true
                  ? 'bg-white dark:bg-slate-700 text-emerald-600 dark:text-emerald-400 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Activas
            </button>
            <button
              onClick={() => { setActiveFilter(false); setCurrentPage(0); }}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === false
                  ? 'bg-white dark:bg-slate-700 text-slate-700 dark:text-slate-300 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Inactivas
            </button>
          </div>

          <button
            onClick={fetchSchools}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors"
            title="Recargar datos"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Tabla Principal */}
      <SchoolListTable
        schools={schools}
        isLoading={isLoading}
        onEdit={handleOpenEditModal}
        onToggleActive={handleToggleActive}
        currentPage={currentPage}
        totalPages={totalPages}
        totalElements={totalElements}
        onPageChange={(page) => setCurrentPage(page)}
        isSuperAdmin={isSuperAdmin}
      />

      {/* Modal de Creación / Edición */}
      <SchoolModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmitCreate={handleCreateSchool}
        onSubmitUpdate={handleUpdateSchool}
        schoolToEdit={schoolToEdit}
      />
    </div>
  );
};
