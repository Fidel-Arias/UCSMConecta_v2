import React, { useState, useEffect, useCallback } from 'react';
import { 
  Award, 
  Plus, 
  Search, 
  Filter, 
  CheckCircle, 
  XCircle, 
  RefreshCw 
} from 'lucide-react';
import { academicDegreesApi } from '../api/academicDegreesApi';
import type { 
  AcademicDegree, 
  CreateAcademicDegreeDTO, 
  UpdateAcademicDegreeDTO 
} from '../types/academicDegreeTypes';
import { AcademicDegreeListTable } from '../components/AcademicDegreeListTable';
import { AcademicDegreeModal } from '../components/AcademicDegreeModal';
import { useAuthStore } from '../../../store/useAuthStore';

export const AcademicDegreesPage: React.FC = () => {
  const { user } = useAuthStore();
  const isSuperAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ROLE_SUPER_ADMIN';

  const [degrees, setDegrees] = useState<AcademicDegree[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);
  
  // Paginación
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modales y notificaciones
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [degreeToEdit, setDegreeToEdit] = useState<AcademicDegree | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const fetchDegrees = useCallback(async () => {
    try {
      setIsLoading(true);
      const data = await academicDegreesApi.getAcademicDegrees({
        search: searchTerm.trim() || undefined,
        active: activeFilter,
        page: currentPage,
        size: 15,
      });
      setDegrees(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err: any) {
      console.error('Error al cargar grados académicos:', err);
      setToastMessage('Error al conectar con el servidor.');
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm, activeFilter, currentPage]);

  useEffect(() => {
    fetchDegrees();
  }, [fetchDegrees]);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const handleOpenCreateModal = () => {
    setDegreeToEdit(null);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (degree: AcademicDegree) => {
    setDegreeToEdit(degree);
    setIsModalOpen(true);
  };

  const handleCreateDegree = async (dto: CreateAcademicDegreeDTO) => {
    await academicDegreesApi.createAcademicDegree(dto);
    showToast(`Grado académico "${dto.degreeKey}" creado exitosamente.`);
    fetchDegrees();
  };

  const handleUpdateDegree = async (code: string, dto: UpdateAcademicDegreeDTO) => {
    await academicDegreesApi.updateAcademicDegree(code, dto);
    showToast('Grado académico actualizado exitosamente.');
    fetchDegrees();
  };

  const handleToggleActive = async (degree: AcademicDegree) => {
    try {
      await academicDegreesApi.updateAcademicDegree(degree.code, {
        isActive: !degree.isActive,
      });
      showToast(
        `Grado "${degree.degreeKey}" ${!degree.isActive ? 'activado' : 'desactivado'} correctamente.`
      );
      fetchDegrees();
    } catch (err: any) {
      showToast('No se pudo cambiar el estado del grado académico.');
    }
  };

  return (
    <div className="w-full space-y-6">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 flex items-center gap-3 px-4 py-3 rounded-xl bg-slate-900 text-white text-xs shadow-xl border border-slate-700 animate-slide-up">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMessage}</span>
          <button 
            onClick={() => setToastMessage(null)}
            className="ml-2 text-slate-400 hover:text-white"
          >
            ✕
          </button>
        </div>
      )}

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-12 h-12 rounded-2xl bg-teal-50 dark:bg-teal-950/40 border border-teal-200/60 dark:border-teal-800/60 text-[#218F76] dark:text-[#3EC4AB] flex items-center justify-center shadow-sm">
            <Award className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-slate-900 dark:text-white tracking-tight">
              Grados Académicos
            </h1>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Catálogo y gestión de grados académicos y títulos universitarios
            </p>
          </div>
        </div>

        {isSuperAdmin && (
          <button
            onClick={handleOpenCreateModal}
            className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold text-xs shadow-md shadow-[#3EC4AB]/20 transition-all hover:shadow-lg hover:shadow-[#3EC4AB]/30 active:scale-95 self-start sm:self-auto"
          >
            <Plus className="w-4 h-4 stroke-[2.5]" />
            <span>Nuevo Grado Académico</span>
          </button>
        )}
      </div>

      {/* Toolbar & Filtros */}
      <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-4 shadow-sm flex flex-col md:flex-row items-center justify-between gap-3">
        {/* Input Buscador */}
        <div className="relative w-full md:w-80">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => {
              setSearchTerm(e.target.value);
              setCurrentPage(0);
            }}
            placeholder="Buscar por clave o descripción..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/50 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent transition-all"
          />
        </div>

        {/* Filtros de Estado y Recarga */}
        <div className="flex items-center gap-2.5 w-full md:w-auto justify-end">
          <div className="flex items-center gap-1.5 bg-slate-100 dark:bg-slate-800 p-1 rounded-xl text-xs">
            <button
              onClick={() => {
                setActiveFilter(undefined);
                setCurrentPage(0);
              }}
              className={`px-3 py-1.5 rounded-lg font-medium transition-all ${
                activeFilter === undefined
                  ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                  : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Todos
            </button>
            <button
              onClick={() => {
                setActiveFilter(true);
                setCurrentPage(0);
              }}
              className={`px-3 py-1.5 rounded-lg font-medium transition-all ${
                activeFilter === true
                  ? 'bg-white dark:bg-slate-700 text-emerald-600 dark:text-emerald-400 shadow-sm'
                  : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Activos
            </button>
            <button
              onClick={() => {
                setActiveFilter(false);
                setCurrentPage(0);
              }}
              className={`px-3 py-1.5 rounded-lg font-medium transition-all ${
                activeFilter === false
                  ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                  : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Inactivos
            </button>
          </div>

          <button
            onClick={() => fetchDegrees()}
            disabled={isLoading}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors disabled:opacity-50"
            title="Refrescar lista"
          >
            <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      {/* Tabla de Grados Académicos */}
      <AcademicDegreeListTable
        degrees={degrees}
        isLoading={isLoading}
        onEdit={handleOpenEditModal}
        onToggleActive={handleToggleActive}
        currentPage={currentPage}
        totalPages={totalPages}
        totalElements={totalElements}
        onPageChange={(page) => setCurrentPage(page)}
        isSuperAdmin={isSuperAdmin}
      />

      {/* Modal Crear / Editar */}
      <AcademicDegreeModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmitCreate={handleCreateDegree}
        onSubmitUpdate={handleUpdateDegree}
        degreeToEdit={degreeToEdit}
      />
    </div>
  );
};
