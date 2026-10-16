import React, { useState, useEffect, useCallback } from 'react';
import { 
  MapPin, 
  Plus, 
  Search, 
  Filter, 
  CheckCircle, 
  XCircle, 
  RefreshCw,
  Users,
  Building2
} from 'lucide-react';
import { locationApi } from '../api/locationApi';
import type { LocationResponse, CreateLocationRequest, UpdateLocationRequest } from '../types/locationTypes';
import { LocationListTable } from '../components/LocationListTable';
import { LocationModal } from '../components/LocationModal';
import { useAuthStore } from '../../../store/useAuthStore';

export const LocationsPage: React.FC = () => {
  const { user } = useAuthStore();
  const isSuperAdmin = user?.role === 'ADMIN' || user?.role === 'SUPER_ADMIN';

  const [locations, setLocations] = useState<LocationResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);

  // Paginación
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modales y notificaciones
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [locationToEdit, setLocationToEdit] = useState<LocationResponse | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const fetchLocations = useCallback(async () => {
    try {
      setIsLoading(true);
      const data = await locationApi.getLocations({
        search: searchTerm.trim() || undefined,
        active: activeFilter,
        page: currentPage,
        size: 15,
      });
      setLocations(data.content);
      setTotalPages(data.totalPages);
      setTotalElements(data.totalElements);
    } catch (err: any) {
      console.error('Error al cargar ubicaciones:', err);
      showToast('Error al conectar con el servidor para obtener ubicaciones.');
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm, activeFilter, currentPage]);

  useEffect(() => {
    fetchLocations();
  }, [fetchLocations]);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const handleOpenCreateModal = () => {
    setLocationToEdit(null);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (location: LocationResponse) => {
    setLocationToEdit(location);
    setIsModalOpen(true);
  };

  const handleCreateLocation = async (dto: CreateLocationRequest) => {
    await locationApi.createLocation(dto);
    showToast(`Ubicación "${dto.name}" creada exitosamente.`);
    fetchLocations();
  };

  const handleUpdateLocation = async (code: string, dto: UpdateLocationRequest) => {
    await locationApi.updateLocation(code, dto);
    showToast('Ubicación actualizada exitosamente.');
    fetchLocations();
  };

  const handleToggleActive = async (location: LocationResponse) => {
    try {
      await locationApi.updateLocation(location.code, {
        isActive: !location.isActive,
      });
      showToast(
        `Ubicación "${location.name}" ${!location.isActive ? 'activada' : 'desactivada'} correctamente.`
      );
      fetchLocations();
    } catch (err: any) {
      showToast('No se pudo cambiar el estado de la ubicación.');
    }
  };

  const activeCount = locations.filter((l) => l.isActive).length;
  const inactiveCount = locations.filter((l) => !l.isActive).length;
  const totalCapacity = locations.reduce((sum, l) => sum + (l.capacity || 0), 0);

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
            <MapPin className="w-4 h-4" />
            <span>Infraestructura & Espacios</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Ubicaciones & Auditorios
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Administra los recintos, aulas y auditorios universitarios para la asignación de ponencias y control de aforo.
          </p>
        </div>

        {isSuperAdmin && (
          <button
            onClick={handleOpenCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-lg shadow-[#3EC4AB]/20 transition-all hover:scale-105"
          >
            <Plus className="w-4 h-4" />
            <span>Nueva Ubicación</span>
          </button>
        )}
      </div>

      {/* Tarjetas de Métricas Rápidas */}
      <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Total Registradas</span>
            <div className="text-2xl font-bold text-slate-900 dark:text-white mt-1">
              {totalElements}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
            <Building2 className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Disponibles</span>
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

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Capacidad Acumulada</span>
            <div className="text-2xl font-bold text-[#3EC4AB] mt-1">
              {totalCapacity} <span className="text-xs font-normal text-slate-400">aforos</span>
            </div>
          </div>
          <div className="p-3 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
            <Users className="w-5 h-5" />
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
            placeholder="Buscar por nombre o referencia..."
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
              Disponibles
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
            onClick={fetchLocations}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors"
            title="Recargar datos"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Tabla Principal */}
      <LocationListTable
        locations={locations}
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
      <LocationModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSubmitCreate={handleCreateLocation}
        onSubmitUpdate={handleUpdateLocation}
        locationToEdit={locationToEdit}
      />
    </div>
  );
};
