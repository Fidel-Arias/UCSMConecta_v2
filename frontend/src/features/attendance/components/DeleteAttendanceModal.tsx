import React, { useEffect, useState } from 'react';
import { AlertTriangle, Trash2, X, Loader2, Calendar, MapPin, IdCard, Vote } from 'lucide-react';
import type { AdminAttendance } from '../types/attendanceTypes';

interface Props {
  attendance: AdminAttendance | null;
  isDeleting: boolean;
  error: string | null;
  onClose: () => void;
  onConfirm: (reason: string) => Promise<void>;
}

const MIN_REASON = 5;

/** Confirmación para eliminar definitivamente una asistencia: pide un motivo y que se confirme que es irreversible. */
export const DeleteAttendanceModal: React.FC<Props> = ({ attendance, isDeleting, error, onClose, onConfirm }) => {
  const [reason, setReason] = useState('');
  const [understood, setUnderstood] = useState(false);

  useEffect(() => {
    setReason('');
    setUnderstood(false);
  }, [attendance?.code]);

  if (!attendance) return null;

  const { participant, session } = attendance.registration;
  const reasonOk = reason.trim().length >= MIN_REASON;
  const canSubmit = reasonOk && understood && !isDeleting;

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    if (canSubmit) onConfirm(reason.trim());
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm"
      onClick={isDeleting ? undefined : onClose}
      role="dialog"
      aria-modal="true"
      aria-labelledby="delete-attendance-title"
    >
      <div
        className="relative w-full max-w-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl shadow-2xl p-6 overflow-y-auto max-h-[92vh]"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          onClick={onClose}
          disabled={isDeleting}
          aria-label="Cerrar"
          className="absolute top-4 right-4 p-1.5 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors disabled:opacity-40"
        >
          <X className="w-5 h-5" />
        </button>

        <div className="flex items-start gap-4">
          <div className="p-3 rounded-2xl bg-rose-500/10 text-rose-500 border border-rose-500/20 shrink-0">
            <Trash2 className="w-6 h-6" />
          </div>
          <div>
            <h3 id="delete-attendance-title" className="text-lg font-bold text-slate-900 dark:text-white">
              Eliminar asistencia
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Se borra de la base de datos. Quedará registrado quién la eliminó, desde qué IP y por qué.
            </p>
          </div>
        </div>

        <div className="mt-5 p-4 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 space-y-2 text-xs">
          <p className="font-extrabold text-slate-900 dark:text-white text-sm">{participant.fullName}</p>
          <p className="flex items-center gap-1.5 text-slate-600 dark:text-slate-300 font-mono">
            <IdCard className="w-3.5 h-3.5 text-slate-400" /> DNI {participant.documentNumber}
          </p>
          <p className="text-slate-700 dark:text-slate-200 font-semibold">{session.presentation.title}</p>
          <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-slate-500 dark:text-slate-400">
            <span className="inline-flex items-center gap-1.5">
              <Calendar className="w-3.5 h-3.5" /> {session.timeBlock.date} · {session.timeBlock.startTime.slice(0, 5)}–{session.timeBlock.endTime.slice(0, 5)}
            </span>
            <span className="inline-flex items-center gap-1.5">
              <MapPin className="w-3.5 h-3.5" /> {session.location.name}
            </span>
          </p>
        </div>

        {attendance.hasVote && (
          <div className="mt-3 p-3 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-900/60 flex items-start gap-2.5 text-xs text-amber-800 dark:text-amber-300">
            <Vote className="w-4 h-4 shrink-0 mt-0.5" />
            <span className="font-medium">Esta asistencia tiene un voto. Al eliminarla, también se elimina el voto.</span>
          </div>
        )}

        <form onSubmit={submit} className="mt-4 space-y-4">
          <div className="space-y-1.5">
            <label htmlFor="delete-reason" className="text-xs font-bold text-slate-700 dark:text-slate-300">
              Motivo (obligatorio)
            </label>
            <textarea
              id="delete-reason"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              disabled={isDeleting}
              maxLength={500}
              rows={3}
              placeholder="Ej. Marcada por error en la puerta / doble marcación"
              className="w-full px-3.5 py-3 bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 rounded-2xl text-xs font-medium text-slate-900 dark:text-white placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-rose-400 resize-none"
            />
            <p className={`text-[11px] ${reason.length > 0 && !reasonOk ? 'text-rose-500' : 'text-slate-400'}`}>
              Mínimo {MIN_REASON} caracteres ({reason.trim().length}/500).
            </p>
          </div>

          <label className="flex items-start gap-2.5 text-xs text-slate-700 dark:text-slate-300 font-medium cursor-pointer">
            <input
              type="checkbox"
              checked={understood}
              onChange={(e) => setUnderstood(e.target.checked)}
              disabled={isDeleting}
              className="mt-0.5 w-4 h-4 accent-rose-500"
            />
            <span>Entiendo que esta acción no se puede deshacer.</span>
          </label>

          {error && (
            <div role="alert" className="p-3 rounded-2xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 flex items-start gap-2.5 text-xs text-rose-700 dark:text-rose-300">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
              <span className="font-medium">{error}</span>
            </div>
          )}

          <div className="flex items-center justify-end gap-3 pt-1">
            <button
              type="button"
              onClick={onClose}
              disabled={isDeleting}
              className="px-4 py-2.5 rounded-2xl text-xs font-bold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors disabled:opacity-40"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={!canSubmit}
              className="px-5 py-2.5 rounded-2xl bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold shadow-md shadow-rose-600/20 transition-all flex items-center gap-2 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {isDeleting ? <Loader2 className="w-4 h-4 animate-spin" /> : <Trash2 className="w-4 h-4" />}
              <span>{isDeleting ? 'Eliminando...' : 'Eliminar asistencia'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
