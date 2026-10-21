import React from 'react';
import { ParticipantCongressStatus } from '../types/participantTypes';
import { CheckCircle2, AlertCircle, XCircle, Clock, Award } from 'lucide-react';

interface Props {
  status: ParticipantCongressStatus;
  size?: 'sm' | 'md';
}

export const ParticipantStatusBadge: React.FC<Props> = ({ status, size = 'sm' }) => {
  const isSm = size === 'sm';
  const iconSize = isSm ? 'w-3 h-3' : 'w-4 h-4';
  const padding = isSm ? 'px-2.5 py-1 text-[11px]' : 'px-3 py-1.5 text-xs';

  switch (status) {
    case 'REGISTERED':
      return (
        <span
          className={`inline-flex items-center gap-1.5 font-bold rounded-full bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 border border-emerald-200/60 dark:border-emerald-800/60 ${padding}`}
        >
          <CheckCircle2 className={iconSize} />
          <span>Inscrito</span>
        </span>
      );

    case 'OBSERVED':
      return (
        <span
          className={`inline-flex items-center gap-1.5 font-bold rounded-full bg-amber-50 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400 border border-amber-200/60 dark:border-amber-800/60 ${padding}`}
        >
          <AlertCircle className={iconSize} />
          <span>Observado</span>
        </span>
      );

    case 'SUSPENDED':
      return (
        <span
          className={`inline-flex items-center gap-1.5 font-bold rounded-full bg-orange-50 dark:bg-orange-950/40 text-orange-600 dark:text-orange-400 border border-orange-200/60 dark:border-orange-800/60 ${padding}`}
        >
          <Clock className={iconSize} />
          <span>Suspendido</span>
        </span>
      );

    case 'CANCELLED':
      return (
        <span
          className={`inline-flex items-center gap-1.5 font-bold rounded-full bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400 border border-rose-200/60 dark:border-rose-800/60 ${padding}`}
        >
          <XCircle className={iconSize} />
          <span>Cancelado</span>
        </span>
      );

    case 'COMPLETED':
      return (
        <span
          className={`inline-flex items-center gap-1.5 font-bold rounded-full bg-indigo-50 dark:bg-indigo-950/40 text-indigo-600 dark:text-indigo-400 border border-indigo-200/60 dark:border-indigo-800/60 ${padding}`}
        >
          <Award className={iconSize} />
          <span>Completado</span>
        </span>
      );

    default:
      return (
        <span className={`inline-flex items-center gap-1 font-semibold rounded-full bg-slate-100 dark:bg-slate-800 text-slate-500 ${padding}`}>
          {status}
        </span>
      );
  }
};
