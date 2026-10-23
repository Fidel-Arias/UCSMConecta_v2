import React, { useState } from 'react';
import { AlertTriangle, UserX, X, Loader2, Calendar, MapPin, User, IdCard } from 'lucide-react';
import type { SessionParticipantRegistration } from '../types/presentationRegistrationTypes';

interface CancelRegistrationModalProps {
  isOpen: boolean;
  registration: SessionParticipantRegistration | null;
  sessionTitle: string;
  sessionLocation: string;
  sessionTime: string;
  isCancelling: boolean;
  onClose: () => void;
  onConfirm: (reason: string) => Promise<void>;
}

export const CancelRegistrationModal: React.FC<CancelRegistrationModalProps> = ({
  isOpen,
  registration,
  sessionTitle,
  sessionLocation,
  sessionTime,
  isCancelling,
  onClose,
  onConfirm,
}) => {
  const [reason, setReason] = useState<string>('Inasistencia del participante');

  if (!isOpen || !registration) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reason.trim()) return;
    onConfirm(reason.trim());
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-in fade-in duration-200"
      onClick={onClose}
    >
      <div
        className="relative w-full max-w-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl shadow-2xl p-6 overflow-hidden animate-in zoom-in-95 duration-200"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Botón cerrar */}
        <button
          onClick={onClose}
          disabled={isCancelling}
          className="absolute top-4 right-4 p-1.5 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
        >
          <X className="w-5 h-5" />
        </button>

        {/* Encabezado */}
        <div className="flex items-start gap-4">
          <div className="p-3 rounded-2xl bg-rose-500/10 text-rose-500 border border-rose-500/20 shrink-0">
            <UserX className="w-6 h-6" />
          </div>
          <div>
            <h3 className="text-lg font-bold text-slate-900 dark:text-white">
              Anular Inscripción y Liberar Cupo
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
              Libera el aforo de la sala para permitir que otro participante pueda registrarse.
            </p>
          </div>
        </div>

        {/* Detalle del Participante y la Ponencia */}
        <div className="my-5 p-4 rounded-2xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200/80 dark:border-slate-800/80 space-y-3">
          {/* Participante */}
          <div>
            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400 flex items-center gap-1">
              <User className="w-3.5 h-3.5" />
              Participante a desvincular
            </span>
            <p className="text-sm font-bold text-slate-900 dark:text-white mt-0.5">
              {registration.participant.fullName}
            </p>
            <div className="flex items-center gap-2 mt-1 text-xs text-slate-500 dark:text-slate-400">
              <span className="inline-flex items-center gap-1 font-mono">
                <IdCard className="w-3.5 h-3.5 text-slate-400" />
                {registration.participant.documentNumber}
              </span>
              <span>•</span>
              <span className="bg-slate-200 dark:bg-slate-800 px-2 py-0.5 rounded text-[11px] font-medium text-slate-700 dark:text-slate-300">
                {registration.participant.participantType}
              </span>
              {registration.participant.professionalSchool && (
                <>
                  <span>•</span>
                  <span className="truncate max-w-[150px]">{registration.participant.professionalSchool}</span>
                </>
              )}
            </div>
          </div>

          <div className="pt-2 border-t border-slate-200/60 dark:border-slate-800/60">
            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
              Sesión / Ponencia
            </span>
            <p className="text-sm font-semibold text-[#3EC4AB] mt-0.5">
              {sessionTitle}
            </p>
          </div>

          <div className="grid grid-cols-2 gap-2 pt-2 border-t border-slate-200/60 dark:border-slate-800/60 text-xs text-slate-600 dark:text-slate-300">
            <div className="flex items-center gap-1.5">
              <Calendar className="w-3.5 h-3.5 text-slate-400 shrink-0" />
              <span>{sessionTime}</span>
            </div>
            <div className="flex items-center gap-1.5">
              <MapPin className="w-3.5 h-3.5 text-slate-400 shrink-0" />
              <span className="truncate">{sessionLocation}</span>
            </div>
          </div>
        </div>

        {/* Formulario con Motivo */}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              Motivo de la cancelación / liberación de cupo:
            </label>
            <input
              type="text"
              required
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              placeholder="Ej. Inasistencia del participante, solicitó retiro..."
              className="w-full bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 text-slate-900 dark:text-white text-xs rounded-xl px-4 py-2.5 focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none transition-all"
            />
          </div>

          {/* Advertencia */}
          <div className="flex items-center gap-2 p-3 rounded-xl bg-amber-500/10 text-amber-700 dark:text-amber-400 border border-amber-500/20 text-xs">
            <AlertTriangle className="w-4 h-4 shrink-0 text-amber-500" />
            <span>El aforo ocupado en la sala se reducirá automáticamente (-1).</span>
          </div>

          {/* Botones de acción */}
          <div className="flex items-center justify-end gap-3 pt-2">
            <button
              type="button"
              onClick={onClose}
              disabled={isCancelling}
              className="px-4 py-2.5 text-xs font-semibold rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
            >
              Cerrar
            </button>
            <button
              type="submit"
              disabled={isCancelling || !reason.trim()}
              className="inline-flex items-center gap-2 px-5 py-2.5 text-xs font-semibold rounded-xl bg-rose-600 hover:bg-rose-700 text-white shadow-md shadow-rose-600/20 transition-all disabled:opacity-50"
            >
              {isCancelling ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Procesando...</span>
                </>
              ) : (
                <>
                  <UserX className="w-4 h-4" />
                  <span>Confirmar Anulación</span>
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
