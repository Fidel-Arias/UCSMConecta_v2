import React from 'react';
import { CheckCircle2, Coffee, Presentation, CalendarDays } from 'lucide-react';

interface ParticipantStatsGridProps {
  totalAttendances: number;
  totalRefreshments: number;
  totalRegistrations: number;
}

export const ParticipantStatsGrid: React.FC<ParticipantStatsGridProps> = ({
  totalAttendances,
  totalRefreshments,
  totalRegistrations,
}) => {
  // Fecha y día actual en Arequipa / Lima, Perú
  const today = new Date();
  const dayNumber = today.getDate();
  const monthName = today.toLocaleDateString('es-PE', { month: 'short' }).toUpperCase().replace('.', '');

  const stats = [
    {
      label: 'Asistencias',
      sublabel: 'Confirmadas',
      value: totalAttendances,
      icon: CheckCircle2,
      accent: 'text-emerald-600 dark:text-emerald-400',
      badgeBg: 'bg-emerald-500/10 dark:bg-emerald-500/15',
      borderColor: 'border-emerald-200/80 dark:border-emerald-900/40',
    },
    {
      label: 'Refrigerios',
      sublabel: 'Entregados',
      value: totalRefreshments,
      icon: Coffee,
      accent: 'text-amber-600 dark:text-amber-400',
      badgeBg: 'bg-amber-500/10 dark:bg-amber-500/15',
      borderColor: 'border-amber-200/80 dark:border-amber-900/40',
    },
    {
      label: 'Inscripciones',
      sublabel: 'A Ponencias',
      value: totalRegistrations,
      icon: Presentation,
      accent: 'text-[#3EC4AB]',
      badgeBg: 'bg-[#3EC4AB]/10 dark:bg-[#3EC4AB]/15',
      borderColor: 'border-teal-200/80 dark:border-teal-900/40',
    },
    {
      label: 'Día Actual',
      sublabel: monthName,
      value: dayNumber,
      icon: CalendarDays,
      accent: 'text-blue-600 dark:text-blue-400',
      badgeBg: 'bg-blue-500/10 dark:bg-blue-500/15',
      borderColor: 'border-blue-200/80 dark:border-blue-900/40',
    },
  ];

  return (
    <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 sm:gap-4">
      {stats.map((stat, idx) => {
        const Icon = stat.icon;
        return (
          <div
            key={idx}
            className={`bg-white dark:bg-slate-900 rounded-3xl border ${stat.borderColor} p-4 sm:p-5 shadow-xs flex flex-col justify-between transition-all hover:scale-[1.02]`}
          >
            <div className="flex items-center justify-between">
              <span className={`p-2 rounded-2xl ${stat.badgeBg} ${stat.accent}`}>
                <Icon className="w-4 h-4" />
              </span>
              <span className="text-[10px] font-bold tracking-wider uppercase text-slate-400">
                {stat.sublabel}
              </span>
            </div>

            <div className="mt-3">
              <span className="text-3xl sm:text-4xl font-black text-slate-900 dark:text-white tracking-tight">
                {stat.value}
              </span>
              <p className="text-xs font-bold text-slate-600 dark:text-slate-300 mt-0.5">
                {stat.label}
              </p>
            </div>
          </div>
        );
      })}
    </div>
  );
};
