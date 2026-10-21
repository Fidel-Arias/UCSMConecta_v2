import React from 'react';
import { Edit2, CheckCircle, XCircle, ChevronLeft, ChevronRight, GraduationCap } from 'lucide-react';
import { ProfessionalSchool } from '../types/schoolTypes';

interface SchoolListTableProps {
  schools: ProfessionalSchool[];
  isLoading: boolean;
  onEdit: (school: ProfessionalSchool) => void;
  onToggleActive: (school: ProfessionalSchool) => void;
  currentPage: number;
  totalPages: number;
  totalElements: number;
  onPageChange: (newPage: number) => void;
  isSuperAdmin: boolean;
}

export const SchoolListTable: React.FC<SchoolListTableProps> = ({
  schools,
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
      <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-8 flex flex-col items-center justify-center min-h-[300px] gap-3">
        <div className="w-10 h-10 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
        <span className="text-xs text-slate-400 font-medium">Cargando escuelas profesionales...</span>
      </div>
    );
  }

  if (schools.length === 0) {
    return (
      <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-12 flex flex-col items-center justify-center text-center gap-3">
        <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400 flex items-center justify-center">
          <GraduationCap className="w-6 h-6" />
        </div>
        <h4 className="text-sm font-semibold text-slate-800 dark:text-slate-200">
          No se encontraron escuelas profesionales
        </h4>
        <p className="text-xs text-slate-400 max-w-sm">
          No hay registros de escuelas que coincidan con la búsqueda o filtros aplicados.
        </p>
      </div>
    );
  }

  return (
    <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 overflow-hidden shadow-sm flex flex-col">
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="border-b border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/40 text-[11px] font-semibold text-slate-500 uppercase tracking-wider">
              <th className="py-3.5 px-6">Clave</th>
              <th className="py-3.5 px-6">Nombre de la Escuela</th>
              <th className="py-3.5 px-6">Estado</th>
              <th className="py-3.5 px-6">Fecha Registro</th>
              {isSuperAdmin && <th className="py-3.5 px-6 text-right">Acciones</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 text-xs">
            {schools.map((school) => (
              <tr 
                key={school.code} 
                className="hover:bg-slate-50/80 dark:hover:bg-slate-800/30 transition-colors"
              >
                {/* Clave / Siglas */}
                <td className="py-4 px-6 font-mono font-bold text-slate-900 dark:text-slate-100">
                  <span className="px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 border border-slate-200/60 dark:border-slate-700/60">
                    {school.schoolKey}
                  </span>
                </td>

                {/* Nombre de la escuela */}
                <td className="py-4 px-6 font-medium text-slate-800 dark:text-slate-200">
                  {school.name}
                </td>

                {/* Badge Activo / Inactivo */}
                <td className="py-4 px-6">
                  {school.isActive ? (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 border border-emerald-200/60 dark:border-emerald-800/60">
                      <CheckCircle className="w-3.5 h-3.5" />
                      Activo
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11px] font-semibold bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-400 border border-slate-200/60 dark:border-slate-700/60">
                      <XCircle className="w-3.5 h-3.5" />
                      Inactivo
                    </span>
                  )}
                </td>

                {/* Fecha Registro */}
                <td className="py-4 px-6 text-slate-400">
                  {new Date(school.createdAt).toLocaleDateString('es-PE', {
                    year: 'numeric',
                    month: 'short',
                    day: 'numeric',
                  })}
                </td>

                {/* Acciones */}
                {isSuperAdmin && (
                  <td className="py-4 px-6 text-right">
                    <div className="flex items-center justify-end gap-2">
                      <button
                        onClick={() => onEdit(school)}
                        className="p-2 rounded-lg text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                        title="Editar Escuela"
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => onToggleActive(school)}
                        className={`p-2 rounded-lg transition-colors text-xs font-semibold ${
                          school.isActive 
                            ? 'text-amber-600 dark:text-amber-400 hover:bg-amber-50 dark:hover:bg-amber-950/30' 
                            : 'text-emerald-600 dark:text-emerald-400 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                        }`}
                        title={school.isActive ? 'Desactivar Escuela' : 'Activar Escuela'}
                      >
                        {school.isActive ? 'Desactivar' : 'Activar'}
                      </button>
                    </div>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* Paginador */}
      <div className="px-6 py-3.5 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
        <span>
          Mostrando <strong className="text-slate-700 dark:text-slate-200">{schools.length}</strong> de <strong className="text-slate-700 dark:text-slate-200">{totalElements}</strong> escuelas
        </span>
        
        <div className="flex items-center gap-2">
          <button
            onClick={() => onPageChange(currentPage - 1)}
            disabled={currentPage === 0}
            className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 disabled:opacity-40 disabled:cursor-not-allowed hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-semibold text-slate-700 dark:text-slate-200 px-2">
            Página {currentPage + 1} de {Math.max(1, totalPages)}
          </span>
          <button
            onClick={() => onPageChange(currentPage + 1)}
            disabled={currentPage >= totalPages - 1}
            className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 disabled:opacity-40 disabled:cursor-not-allowed hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};
