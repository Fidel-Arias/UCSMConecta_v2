import React from 'react';
import { 
  MapPin, 
  Edit3, 
  Power, 
  Users, 
  Calendar, 
  ChevronLeft, 
  ChevronRight, 
  Building2,
  CheckCircle2,
  XCircle
} from 'lucide-react';
import type { LocationResponse } from '../types/locationTypes';

interface LocationListTableProps {
  locations: LocationResponse[];
  isLoading: boolean;
  onEdit: (location: LocationResponse) => void;
  onToggleActive: (location: LocationResponse) => void;
  currentPage: number;
  totalPages: number;
  totalElements: number;
  onPageChange: (page: number) => void;
  isSuperAdmin: boolean;
}

export const LocationListTable: React.FC<LocationListTableProps> = ({
  locations,
  isLoading,
  onEdit,
  onToggleActive,
  currentPage,
  totalPages,
  totalElements,
  onPageChange,
  isSuperAdmin,
}) => {
  if (isLoading) {
    return (
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-8 flex flex-col items-center justify-center gap-3">
        <div className="w-8 h-8 border-4 border-[#3EC4AB] border-t-transparent rounded-full animate-spin" />
        <span className="text-xs font-medium text-slate-500">Cargando ubicaciones y aulas...</span>
      </div>
    );
  }

  if (locations.length === 0) {
    return (
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-12 text-center flex flex-col items-center justify-center gap-3">
        <div className="p-4 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400">
          <MapPin className="w-8 h-8" />
        </div>
        <div>
          <h3 className="text-sm font-bold text-slate-800 dark:text-slate-200">No se encontraron ubicaciones</h3>
          <p className="text-xs text-slate-400 mt-1">
            Intenta ajustar los términos de búsqueda o registra una nueva ubicación para ponencias.
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-xs border-collapse">
          <thead>
            <tr className="bg-slate-50 dark:bg-slate-800/60 border-b border-slate-100 dark:border-slate-800 text-slate-400 font-semibold uppercase tracking-wider">
              <th className="py-3.5 px-4">Ubicación / Recinto</th>
              <th className="py-3.5 px-4">Capacidad / Aforo</th>
              <th className="py-3.5 px-4">Descripción / Referencia</th>
              <th className="py-3.5 px-4">Estado</th>
              <th className="py-3.5 px-4">Registro</th>
              <th className="py-3.5 px-4 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60">
            {locations.map((loc) => (
              <tr
                key={loc.code}
                className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors group"
              >
                {/* Nombre de la Ubicación */}
                <td className="py-3.5 px-4">
                  <div className="flex items-center gap-3">
                    <div className={`p-2 rounded-xl shrink-0 ${
                      loc.isActive 
                        ? 'bg-[#3EC4AB]/10 text-[#3EC4AB]' 
                        : 'bg-slate-100 dark:bg-slate-800 text-slate-400'
                    }`}>
                      <Building2 className="w-4 h-4" />
                    </div>
                    <div>
                      <span className="font-bold text-slate-900 dark:text-white block group-hover:text-[#3EC4AB] transition-colors">
                        {loc.name}
                      </span>
                      <span className="text-[10px] font-mono text-slate-400">
                        ID: {loc.code.substring(0, 18)}...
                      </span>
                    </div>
                  </div>
                </td>

                {/* Capacidad */}
                <td className="py-3.5 px-4">
                  {loc.capacity ? (
                    <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-800 dark:text-slate-200 font-semibold text-[11px]">
                      <Users className="w-3 h-3 text-[#3EC4AB]" />
                      <span>{loc.capacity} personas</span>
                    </div>
                  ) : (
                    <span className="text-[11px] text-slate-400 italic">
                      Sin límite definido
                    </span>
                  )}
                </td>

                {/* Descripción */}
                <td className="py-3.5 px-4 max-w-xs truncate text-slate-600 dark:text-slate-300">
                  {loc.description || (
                    <span className="text-slate-400 italic">Sin descripción</span>
                  )}
                </td>

                {/* Estado */}
                <td className="py-3.5 px-4">
                  {loc.isActive ? (
                    <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 text-[10px] font-bold">
                      <CheckCircle2 className="w-3 h-3" />
                      Disponible
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-slate-500/10 text-slate-400 text-[10px] font-bold">
                      <XCircle className="w-3 h-3" />
                      Inactivo
                    </span>
                  )}
                </td>

                {/* Fecha Registro */}
                <td className="py-3.5 px-4 text-slate-500 dark:text-slate-400 text-[11px]">
                  <div className="flex items-center gap-1">
                    <Calendar className="w-3 h-3 text-slate-400" />
                    <span>
                      {new Date(loc.createdAt).toLocaleDateString('es-PE', {
                        day: '2-digit',
                        month: 'short',
                        year: 'numeric',
                      })}
                    </span>
                  </div>
                </td>

                {/* Acciones */}
                <td className="py-3.5 px-4 text-right">
                  <div className="flex items-center justify-end gap-1.5">
                    {isSuperAdmin && (
                      <>
                        <button
                          onClick={() => onEdit(loc)}
                          title="Editar Ubicación"
                          className="p-1.5 rounded-lg text-slate-400 hover:text-slate-900 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                        >
                          <Edit3 className="w-4 h-4" />
                        </button>
                        <button
                          onClick={() => onToggleActive(loc)}
                          title={loc.isActive ? 'Desactivar Ubicación' : 'Activar Ubicación'}
                          className={`p-1.5 rounded-lg transition-colors ${
                            loc.isActive
                              ? 'text-slate-400 hover:text-red-500 hover:bg-red-50 dark:hover:bg-red-950/30'
                              : 'text-slate-400 hover:text-emerald-500 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                          }`}
                        >
                          <Power className="w-4 h-4" />
                        </button>
                      </>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Paginación */}
      <div className="px-4 py-3 bg-slate-50/50 dark:bg-slate-900/50 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
        <span>
          Mostrando <strong className="text-slate-900 dark:text-white">{locations.length}</strong> de{' '}
          <strong className="text-slate-900 dark:text-white">{totalElements}</strong> ubicaciones
        </span>

        <div className="flex items-center gap-2">
          <button
            disabled={currentPage === 0}
            onClick={() => onPageChange(currentPage - 1)}
            className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40 hover:bg-white dark:hover:bg-slate-800 transition-colors"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-semibold text-slate-800 dark:text-slate-200">
            {currentPage + 1} / {totalPages || 1}
          </span>
          <button
            disabled={currentPage >= totalPages - 1}
            onClick={() => onPageChange(currentPage + 1)}
            className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40 hover:bg-white dark:hover:bg-slate-800 transition-colors"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};
