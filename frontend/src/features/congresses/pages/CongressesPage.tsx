import React, { useState, useEffect, useCallback } from 'react';
import { 
  Calendar, 
  Plus, 
  Search, 
  Filter, 
  CheckCircle, 
  XCircle, 
  RefreshCw, 
  Award, 
  Building2 
} from 'lucide-react';
import { congressesApi } from '../api/congressesApi';
import { Congress, CreateCongressDTO, UpdateCongressDTO } from '../types/congressTypes';
import { CongressCard } from '../components/CongressCard';
import { CongressModal } from '../components/CongressModal';
import { useAuthStore } from '../../../store/useAuthStore';
import { schoolsApi } from '../../schools/api/schoolsApi';
import { ProfessionalSchool } from '../../schools/types/schoolTypes';

export const CongressesPage: React.FC = () => {
  const { user } = useAuthStore();
  const isSuperAdmin = user?.role === 'SUPER_ADMIN' || user?.role === 'ROLE_SUPER_ADMIN';

  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [schools, setSchools] = useState<ProfessionalSchool[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedSchoolCode, setSelectedSchoolCode] = useState('');
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);

  // Modal y Toasts
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [congressToEdit, setCongressToEdit] = useState<Congress | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const fetchCongresses = useCallback(async () => {
    try {
      setIsLoading(true);
      const data = await congressesApi.getAllCongresses();
      setCongresses(data);
    } catch (err: any) {
      console.error('Error al cargar congresos:', err);
      showToast('Error al conectar con el servidor para obtener los congresos.');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchCongresses();

    if (isSuperAdmin) {
      const loadSchools = async () => {
        try {
          const res = await schoolsApi.getSchools({ size: 100 });
          setSchools(res.content);
        } catch (err) {
          console.error('Error al cargar escuelas:', err);
        }
      };
      loadSchools();
    }
  }, [fetchCongresses, isSuperAdmin]);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const handleOpenCreateModal = () => {
    setCongressToEdit(null);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (congress: Congress) => {
    setCongressToEdit(congress);
    setIsModalOpen(true);
  };

  const handleCreateCongress = async (dto: CreateCongressDTO) => {
    await congressesApi.createCongress(dto);
    showToast(`Congreso "${dto.name}" creado exitosamente.`);
    fetchCongresses();
  };

  const handleUpdateCongress = async (code: string, dto: UpdateCongressDTO) => {
    await congressesApi.updateCongress(code, dto);
    showToast('Congreso actualizado exitosamente.');
    fetchCongresses();
  };

  const handleToggleActive = async (congress: Congress) => {
    try {
      await congressesApi.updateCongress(congress.code, {
        isActive: !congress.isActive,
      });
      showToast(
        `Congreso "${congress.name}" ${!congress.isActive ? 'activado' : 'desactivado'} correctamente.`
      );
      fetchCongresses();
    } catch (err: any) {
      showToast('No se pudo cambiar el estado del congreso.');
    }
  };

  // Filtrado local en tiempo real por búsqueda, escuela y estado activo
  const filteredCongresses = congresses.filter((c) => {
    const matchesSearch =
      c.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
      c.acronym.toLowerCase().includes(searchTerm.toLowerCase());

    const matchesSchool = isSuperAdmin && selectedSchoolCode ? c.professionalSchool?.code === selectedSchoolCode : true;

    const matchesActive = activeFilter !== undefined ? c.isActive === activeFilter : true;

    return matchesSearch && matchesSchool && matchesActive;
  });

  const activeCount = congresses.filter((c) => c.isActive).length;
  const totalCount = congresses.length;

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header y Acción Principal */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <Calendar className="w-4 h-4" />
            <span>Eventos Académicos UCSM</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Gestión de Congresos
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Administra los congresos de la UCSM, fechas, límites de asistencia y parámetros de refrigerio.
          </p>
        </div>

        {isSuperAdmin && (
          <button
            onClick={handleOpenCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-[#3EC4AB]/20 transition-all hover:scale-105"
          >
            <Plus className="w-4 h-4" />
            <span>Nuevo Congreso</span>
          </button>
        )}
      </div>

      {/* Métricas Rápidas */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Total Congresos</span>
            <div className="text-2xl font-bold text-slate-900 dark:text-white mt-1">
              {totalCount}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
            <Calendar className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Congresos Activos</span>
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
            <span className="text-xs text-slate-400 font-medium">Inactivos / Finalizados</span>
            <div className="text-2xl font-bold text-slate-400 mt-1">
              {totalCount - activeCount}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-400">
            <XCircle className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Barra de Filtros y Búsqueda */}
      <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex flex-col md:flex-row items-center justify-between gap-3 shadow-sm">
        {/* Input Búsqueda */}
        <div className="relative w-full md:w-80">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Buscar por siglas o nombre..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {/* Filtros */}
        <div className="flex flex-col sm:flex-row items-center gap-3 w-full md:w-auto">
          {isSuperAdmin && (
            <div className="relative w-full sm:w-64">
              <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
              <select
                value={selectedSchoolCode}
                onChange={(e) => setSelectedSchoolCode(e.target.value)}
                className="w-full pl-9 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              >
                <option value="">-- Todas las Escuelas --</option>
                {schools.map((school) => (
                  <option key={school.code} value={school.code}>
                    [{school.schoolKey}] {school.name}
                  </option>
                ))}
              </select>
            </div>
          )}

          {/* Filtro por Estado Activo */}
          <div className="inline-flex rounded-xl p-1 bg-slate-100 dark:bg-slate-800 text-xs shrink-0">
            <button
              onClick={() => setActiveFilter(undefined)}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === undefined
                  ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Todos
            </button>
            <button
              onClick={() => setActiveFilter(true)}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === true
                  ? 'bg-white dark:bg-slate-700 text-emerald-600 dark:text-emerald-400 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Activos
            </button>
            <button
              onClick={() => setActiveFilter(false)}
              className={`px-3 py-1 rounded-lg font-medium transition-all ${
                activeFilter === false
                  ? 'bg-white dark:bg-slate-700 text-slate-700 dark:text-slate-300 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Inactivos
            </button>
          </div>

          <button
            onClick={fetchCongresses}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors shrink-0"
            title="Recargar datos"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Grid de Congresos */}
      {isLoading ? (
        <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-12 flex flex-col items-center justify-center min-h-[300px] gap-3">
          <div className="w-10 h-10 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
          <span className="text-xs text-slate-400 font-medium">Cargando congresos académicos...</span>
        </div>
      ) : filteredCongresses.length === 0 ? (
        <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-12 flex flex-col items-center justify-center text-center gap-3">
          <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400 flex items-center justify-center">
            <Calendar className="w-6 h-6" />
          </div>
          <h4 className="text-sm font-semibold text-slate-800 dark:text-slate-200">
            No se encontraron congresos
          </h4>
          <p className="text-xs text-slate-400 max-w-sm">
            No hay congresos registrados que coincidan con los filtros aplicados.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {filteredCongresses.map((congress) => (
            <CongressCard
              key={congress.code}
              congress={congress}
              onEdit={handleOpenEditModal}
              onToggleActive={handleToggleActive}
              isSuperAdmin={isSuperAdmin}
            />
          ))}
        </div>
      )}

      {/* Modal de Alta y Edición */}
      <CongressModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmitCreate={handleCreateCongress}
        onSubmitUpdate={handleUpdateCongress}
        congressToEdit={congressToEdit}
      />
    </div>
  );
};
