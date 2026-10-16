import React from 'react';
import { Calendar, Building2, Edit2, Award, Coffee, CheckCircle, XCircle } from 'lucide-react';
import { Congress } from '../types/congressTypes';

interface CongressCardProps {
  congress: Congress;
  onEdit: (congress: Congress) => void;
  onToggleActive: (congress: Congress) => void;
  isSuperAdmin: boolean;
}

export const CongressCard: React.FC<CongressCardProps> = ({
  congress,
  onEdit,
  onToggleActive,
  isSuperAdmin,
}) => {
  const formatDate = (dateStr: string) => {
    return new Date(dateStr + 'T00:00:00').toLocaleDateString('es-PE', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    });
  };

  return (
    <div className="p-5 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm hover:shadow-md transition-all flex flex-col justify-between space-y-4 group">
      {/* Targeta Superior: Siglas y Estado */}
      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <span className="px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 font-mono font-bold text-xs text-slate-800 dark:text-slate-200 border border-slate-200/60 dark:border-slate-700/60">
            {congress.acronym}
          </span>
          
          {congress.isActive ? (
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 border border-emerald-200/60 dark:border-emerald-800/60">
              <CheckCircle className="w-3 h-3" />
              Activo
            </span>
          ) : (
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-slate-100 dark:bg-slate-800 text-slate-400 border border-slate-200/60 dark:border-slate-700/60">
              <XCircle className="w-3 h-3" />
              Inactivo
            </span>
          )}
        </div>

        {/* Nombre y Escuela Organizadora */}
        <div>
          <h3 className="font-bold text-base text-slate-900 dark:text-white leading-snug group-hover:text-[#3EC4AB] transition-colors">
            {congress.name}
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1.5 flex items-center gap-1.5 font-medium">
            <Building2 className="w-3.5 h-3.5 text-[#3EC4AB] shrink-0" />
            <span className="truncate">{congress.professionalSchool?.name || 'Escuela No Asignada'}</span>
          </p>
        </div>
      </div>

      {/* Detalles: Fechas y Reglas de Asistencia */}
      <div className="pt-3 border-t border-slate-100 dark:border-slate-800 text-xs text-slate-600 dark:text-slate-400 space-y-2">
        <div className="flex items-center justify-between">
          <span className="flex items-center gap-1.5 text-slate-500">
            <Calendar className="w-3.5 h-3.5 text-slate-400" />
            Fechas del evento:
          </span>
          <span className="font-semibold text-slate-800 dark:text-slate-200">
            {formatDate(congress.startDate)} - {formatDate(congress.endDate)}
          </span>
        </div>

        <div className="grid grid-cols-2 gap-2 pt-1">
          <div className="p-2 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-100 dark:border-slate-800 flex items-center gap-2">
            <Award className="w-3.5 h-3.5 text-emerald-500 shrink-0" />
            <div className="flex flex-col text-[11px]">
              <span className="text-slate-400">Min. Asistencias</span>
              <span className="font-bold text-slate-800 dark:text-slate-200">{congress.minAttendanceRequired} sesiones</span>
            </div>
          </div>

          <div className="p-2 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-100 dark:border-slate-800 flex items-center gap-2">
            <Coffee className="w-3.5 h-3.5 text-amber-500 shrink-0" />
            <div className="flex flex-col text-[11px]">
              <span className="text-slate-400">Refrigerios (Máx/Día)</span>
              <span className="font-bold text-slate-800 dark:text-slate-200">{congress.maxRefreshmentsAllowed} ({congress.dailyRefreshmentLimit}/día)</span>
            </div>
          </div>
        </div>
      </div>

      {/* Acciones para Administradores */}
      {isSuperAdmin && (
        <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
          <button
            onClick={() => onToggleActive(congress)}
            className={`text-xs font-semibold px-3 py-1.5 rounded-xl transition-colors ${
              congress.isActive
                ? 'text-amber-600 dark:text-amber-400 hover:bg-amber-50 dark:hover:bg-amber-950/30'
                : 'text-emerald-600 dark:text-emerald-400 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
            }`}
          >
            {congress.isActive ? 'Desactivar' : 'Activar'}
          </button>
          
          <button
            onClick={() => onEdit(congress)}
            className="p-2 rounded-xl text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors flex items-center gap-1.5 text-xs font-medium"
          >
            <Edit2 className="w-3.5 h-3.5" />
            <span>Editar</span>
          </button>
        </div>
      )}
    </div>
  );
};
