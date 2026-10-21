import React, { useState } from 'react';
import { 
  Users, 
  MapPin, 
  Clock, 
  Calendar, 
  CheckCircle2, 
  Loader2, 
  AlertCircle, 
  Star, 
  X,
  UserCheck
} from 'lucide-react';
import type { 
  SessionSchedule, 
  MyAttendanceResponse, 
  MyVoteResponse 
} from '../../types/portalTypes';
import { StarRatingBar } from './StarRatingBar';

interface PresentationCardProps {
  session: SessionSchedule;
  date: string;
  startTime: string;
  endTime: string;
  attendance?: MyAttendanceResponse | null;
  existingVote?: MyVoteResponse | null;
  isRegistrationLoading?: boolean;
  isVoteLoading?: boolean;
  onRegister: (sessionCode: string) => void;
  onCancelRegistration: (registrationCode: string) => void;
  onVote: (attendanceCode: string, score: number) => void;
}

export const PresentationCard: React.FC<PresentationCardProps> = ({
  session,
  date,
  startTime,
  endTime,
  attendance,
  existingVote,
  isRegistrationLoading = false,
  isVoteLoading = false,
  onRegister,
  onCancelRegistration,
  onVote,
}) => {
  const [selectedScore, setSelectedScore] = useState<number>(existingVote?.score || 0);
  const [showConfirmVote, setShowConfirmVote] = useState<boolean>(false);
  const [showConfirmCancel, setShowConfirmCancel] = useState<boolean>(false);

  const isInscrito = session.myRegistration?.status === 'ACTIVE';
  const hasAttendance = !!attendance && (attendance.status === 'PRESENT' || attendance.status === 'ATTENDED');
  const hasVoted = !!existingVote;

  const capacity = session.location.capacity || 0;
  const registeredCount = session.registeredCount || 0;
  const isFull = capacity > 0 && registeredCount >= capacity;

  const speakersText = session.speakers.length > 0
    ? session.speakers.map((s) => s.fullName).join(', ')
    : 'Ponente por confirmar';

  const formatTime = (time: string) => {
    try {
      const parts = time.split(':');
      if (parts.length >= 2) {
        const hour = parseInt(parts[0] || '0', 10);
        const ampm = hour >= 12 ? 'PM' : 'AM';
        const formattedHour = hour % 12 || 12;
        return `${formattedHour}:${parts[1]} ${ampm}`;
      }
    } catch (_) {}
    return time;
  };

  const handleScoreSelected = (score: number) => {
    if (hasVoted) return;
    setSelectedScore(score);
    setShowConfirmVote(true);
  };

  const handleConfirmVote = () => {
    if (!attendance?.code || selectedScore < 1) return;
    onVote(attendance.code, selectedScore);
    setShowConfirmVote(false);
  };

  return (
    <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/90 dark:border-slate-800 p-5 sm:p-6 shadow-xs hover:shadow-sm transition-all space-y-4">
      
      {/* ─── Encabezado y Badges ─── */}
      <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
        
        {/* Título y Ponente */}
        <div className="space-y-1.5 flex-1 min-w-0">
          <h3 className="text-base sm:text-lg font-black text-slate-900 dark:text-white leading-snug tracking-tight">
            {session.presentation.title}
          </h3>

          <p className="text-xs font-semibold text-slate-600 dark:text-slate-300 flex items-center gap-1.5">
            <span className="w-1.5 h-1.5 rounded-full bg-[#3EC4AB]" />
            <span>{speakersText}</span>
          </p>
        </div>

        {/* Badges de Aforo e Inscripción */}
        <div className="flex flex-wrap sm:flex-col items-start sm:items-end gap-1.5 shrink-0">
          
          {/* Badge Aforo */}
          {capacity > 0 && (
            <span
              className={`inline-flex items-center gap-1 text-[11px] font-bold px-2.5 py-1 rounded-full border ${
                isFull
                  ? 'bg-rose-500/10 text-rose-600 dark:text-rose-400 border-rose-500/20'
                  : 'bg-blue-500/10 text-blue-600 dark:text-blue-400 border-blue-500/20'
              }`}
            >
              <Users className="w-3.5 h-3.5" />
              <span>{registeredCount} / {capacity} cupos</span>
            </span>
          )}

          {/* Badge Estado */}
          <span
            className={`inline-flex items-center gap-1 text-[11px] font-bold px-2.5 py-1 rounded-full border ${
              hasAttendance
                ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20'
                : isInscrito
                ? 'bg-[#3EC4AB]/15 text-[#1b7e6f] dark:text-[#3EC4AB] border-[#3EC4AB]/30'
                : 'bg-slate-100 dark:bg-slate-800 text-slate-500 border-slate-200 dark:border-slate-700'
            }`}
          >
            {hasAttendance ? (
              <>
                <UserCheck className="w-3.5 h-3.5" />
                <span>Asistido</span>
              </>
            ) : isInscrito ? (
              <>
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>Inscrito</span>
              </>
            ) : (
              <span>Sin inscribir</span>
            )}
          </span>

        </div>
      </div>

      {/* ─── Metadatos (Horario, Sala, Fecha) ─── */}
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1.5 text-xs text-slate-500 dark:text-slate-400 pt-1 border-t border-slate-100 dark:border-slate-800/80">
        <span className="flex items-center gap-1.5 font-medium">
          <Calendar className="w-3.5 h-3.5 text-[#3EC4AB]" />
          <span>{date}</span>
        </span>
        <span className="flex items-center gap-1.5 font-medium">
          <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" />
          <span>{formatTime(startTime)} – {formatTime(endTime)}</span>
        </span>
        <span className="flex items-center gap-1.5 font-medium">
          <MapPin className="w-3.5 h-3.5 text-slate-400" />
          <span className="text-slate-700 dark:text-slate-300 font-semibold">{session.location.name}</span>
        </span>
      </div>

      {/* ─── Botones de Acción (Inscripción / Cancelación) ─── */}
      {!hasAttendance && (
        <div className="pt-2">
          {isInscrito && session.myRegistration ? (
            <div>
              {!showConfirmCancel ? (
                <button
                  type="button"
                  disabled={isRegistrationLoading}
                  onClick={() => setShowConfirmCancel(true)}
                  className="w-full py-2.5 px-4 rounded-2xl border border-rose-200 dark:border-rose-900/60 bg-rose-50/50 hover:bg-rose-50 dark:bg-rose-950/20 text-xs font-bold text-rose-600 dark:text-rose-400 transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                >
                  <X className="w-4 h-4" />
                  <span>Cancelar mi inscripción previa</span>
                </button>
              ) : (
                <div className="p-3 bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 rounded-2xl space-y-2">
                  <p className="text-xs font-bold text-rose-700 dark:text-rose-300 text-center">
                    ¿Estás seguro de cancelar tu cupo en esta ponencia?
                  </p>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setShowConfirmCancel(false)}
                      className="flex-1 py-1.5 rounded-xl text-xs font-semibold bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 border border-slate-200 dark:border-slate-700 cursor-pointer"
                    >
                      Mantener cupo
                    </button>
                    <button
                      type="button"
                      disabled={isRegistrationLoading}
                      onClick={() => {
                        setShowConfirmCancel(false);
                        onCancelRegistration(session.myRegistration!.code);
                      }}
                      className="flex-1 py-1.5 rounded-xl text-xs font-bold bg-rose-600 hover:bg-rose-700 text-white shadow-xs transition-colors cursor-pointer flex items-center justify-center gap-1.5"
                    >
                      {isRegistrationLoading && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                      <span>Sí, cancelar cupo</span>
                    </button>
                  </div>
                </div>
              )}
            </div>
          ) : isFull ? (
            <button
              type="button"
              disabled
              className="w-full py-2.5 px-4 rounded-2xl bg-slate-100 dark:bg-slate-800 text-xs font-bold text-slate-400 dark:text-slate-500 cursor-not-allowed flex items-center justify-center gap-2"
            >
              <AlertCircle className="w-4 h-4" />
              <span>Capacidad máxima alcanzada ({session.location.name})</span>
            </button>
          ) : (
            <button
              type="button"
              disabled={isRegistrationLoading}
              onClick={() => onRegister(session.code)}
              className="w-full py-3 px-4 rounded-2xl bg-gradient-to-r from-[#3EC4AB] to-[#24a58f] hover:from-[#37b59e] hover:to-[#1e917d] text-xs font-bold text-white shadow-md shadow-[#3EC4AB]/25 transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-60"
            >
              {isRegistrationLoading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Procesando inscripción...</span>
                </>
              ) : (
                <>
                  <span>+ Inscribirme a esta ponencia</span>
                </>
              )}
            </button>
          )}
        </div>
      )}

      {/* ─── Sección de Calificación con Estrellas (Solo si asistió) ─── */}
      {hasAttendance && (
        <div className="pt-2">
          <div className="p-4 rounded-2xl bg-gradient-to-b from-amber-500/5 to-amber-500/10 border border-amber-300/40 dark:border-amber-900/40 flex flex-col items-center gap-2.5 text-center">
            
            <div className="flex items-center gap-1.5 text-xs font-bold text-amber-700 dark:text-amber-400">
              <Star className="w-4 h-4 fill-amber-400 text-amber-400" />
              <span>
                {hasVoted ? 'Tu Calificación' : '¿Qué te pareció esta ponencia?'}
              </span>
            </div>

            {isVoteLoading ? (
              <div className="py-2 flex items-center gap-2 text-xs font-semibold text-amber-600">
                <Loader2 className="w-4 h-4 animate-spin" />
                <span>Registrando tu voto...</span>
              </div>
            ) : (
              <>
                <StarRatingBar
                  rating={hasVoted ? existingVote.score : selectedScore}
                  onRatingChange={handleScoreSelected}
                  isReadOnly={hasVoted}
                  size="md"
                />

                {/* Confirmación de Calificación */}
                {!hasVoted && showConfirmVote && (
                  <div className="w-full pt-2 flex items-center justify-center gap-2 animate-in fade-in">
                    <button
                      type="button"
                      onClick={() => setShowConfirmVote(false)}
                      className="py-1.5 px-3 rounded-xl text-xs font-medium bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 border border-slate-200 dark:border-slate-700 cursor-pointer"
                    >
                      Cancelar
                    </button>
                    <button
                      type="button"
                      onClick={handleConfirmVote}
                      className="py-1.5 px-4 rounded-xl text-xs font-bold bg-amber-500 hover:bg-amber-600 text-white shadow-xs transition-colors cursor-pointer"
                    >
                      Confirmar {selectedScore} {selectedScore === 1 ? 'estrella' : 'estrellas'}
                    </button>
                  </div>
                )}
              </>
            )}

            {hasVoted && (
              <span className="text-[10px] text-emerald-600 dark:text-emerald-400 font-bold flex items-center gap-1">
                <CheckCircle2 className="w-3 h-3" /> ¡Gracias por tu calificación!
              </span>
            )}
          </div>
        </div>
      )}

    </div>
  );
};
