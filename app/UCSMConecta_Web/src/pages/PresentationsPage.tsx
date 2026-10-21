import React, { useState, useEffect, useCallback, useMemo } from 'react';
import { portalApi } from '../api/portalApi';
import type { 
  MeCongressResponse, 
  MeScheduleResponse, 
  MyAttendanceResponse, 
  MyVoteResponse, 
  SessionSchedule 
} from '../types/portalTypes';
import { PresentationCard } from '../components/presentations/PresentationCard';
import { 
  Presentation, 
  Calendar, 
  Search, 
  RefreshCw, 
  Loader2, 
  AlertCircle, 
  CheckCircle2, 
  X,
  Filter,
  Inbox
} from 'lucide-react';

interface AlertNotification {
  type: 'success' | 'error';
  message: string;
}

export const PresentationsPage: React.FC = () => {
  const [congresses, setCongresses] = useState<MeCongressResponse[]>([]);
  const [activeCongress, setActiveCongress] = useState<MeCongressResponse | null>(null);

  const [schedule, setSchedule] = useState<MeScheduleResponse | null>(null);
  const [attendances, setAttendances] = useState<MyAttendanceResponse[]>([]);
  const [votes, setVotes] = useState<MyVoteResponse[]>([]);

  // Estados de carga
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isRefreshing, setIsRefreshing] = useState<boolean>(false);
  const [loadingSessionCode, setLoadingSessionCode] = useState<string | null>(null);
  const [loadingVoteAttendanceCode, setLoadingVoteAttendanceCode] = useState<string | null>(null);

  // Filtros
  const [selectedDate, setSelectedDate] = useState<string>('all');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [filterMode, setFilterMode] = useState<'all' | 'registered' | 'attended'>('all');

  // Notificaciones de feedback
  const [notification, setNotification] = useState<AlertNotification | null>(null);

  const showNotification = (type: 'success' | 'error', message: string) => {
    setNotification({ type, message });
    setTimeout(() => {
      setNotification(null);
    }, 4500);
  };

  // Carga de asistencias y votos para enriquecer la tarjeta
  const loadComplementaryData = useCallback(async (congressCode: string) => {
    try {
      const [attRes, votesRes] = await Promise.allSettled([
        portalApi.getMyAttendances(congressCode),
        portalApi.getMyVotes(congressCode),
      ]);
      if (attRes.status === 'fulfilled') setAttendances(attRes.value);
      if (votesRes.status === 'fulfilled') setVotes(votesRes.value);
    } catch (_) {}
  }, []);

  // Carga del cronograma
  const loadScheduleData = useCallback(async (congressCode: string) => {
    try {
      const scheduleRes = await portalApi.getSchedule(congressCode);
      setSchedule(scheduleRes);
    } catch (err: any) {
      showNotification('error', err.message || 'Error al cargar el cronograma de ponencias.');
    }
  }, []);

  // Carga inicial
  const initData = useCallback(async () => {
    setIsLoading(true);
    try {
      const congressList = await portalApi.getMyCongresses();
      setCongresses(congressList);

      const active = congressList.find((c) => c.congress.isActive) || congressList[0] || null;
      setActiveCongress(active);

      if (active) {
        await Promise.all([
          loadScheduleData(active.congress.code),
          loadComplementaryData(active.congress.code),
        ]);
      }
    } catch (err: any) {
      showNotification('error', err.message || 'Error al conectar con los congresos.');
    } finally {
      setIsLoading(false);
    }
  }, [loadScheduleData, loadComplementaryData]);

  useEffect(() => {
    initData();
  }, [initData]);

  // Recarga manual
  const handleRefresh = async () => {
    if (!activeCongress) return;
    setIsRefreshing(true);
    try {
      await Promise.all([
        loadScheduleData(activeCongress.congress.code),
        loadComplementaryData(activeCongress.congress.code),
      ]);
    } finally {
      setIsRefreshing(false);
    }
  };

  // Inscripción a ponencia
  const handleRegister = async (sessionCode: string) => {
    if (!activeCongress) return;
    setLoadingSessionCode(sessionCode);
    try {
      await portalApi.registerToSession(activeCongress.congress.code, sessionCode);
      showNotification('success', '¡Te has inscrito correctamente a esta ponencia!');
      // Refrescar cronograma para actualizar cupos y estado
      await loadScheduleData(activeCongress.congress.code);
    } catch (err: any) {
      showNotification('error', err.message || 'No se pudo completar la inscripción.');
    } finally {
      setLoadingSessionCode(null);
    }
  };

  // Cancelación de inscripción
  const handleCancelRegistration = async (registrationCode: string) => {
    if (!activeCongress) return;
    setLoadingSessionCode(registrationCode);
    try {
      await portalApi.cancelRegistration(
        activeCongress.congress.code,
        registrationCode,
        'Cancelado desde la aplicación web'
      );
      showNotification('success', 'Inscripción cancelada. Se ha liberado tu cupo.');
      await loadScheduleData(activeCongress.congress.code);
    } catch (err: any) {
      showNotification('error', err.message || 'Error al cancelar la inscripción.');
    } finally {
      setLoadingSessionCode(null);
    }
  };

  // Votación con estrellas
  const handleVote = async (attendanceCode: string, score: number) => {
    if (!activeCongress) return;
    setLoadingVoteAttendanceCode(attendanceCode);
    try {
      await portalApi.createVote(activeCongress.congress.code, attendanceCode, score);
      showNotification('success', '¡Gracias! Tu calificación ha sido registrada.');
      await loadComplementaryData(activeCongress.congress.code);
    } catch (err: any) {
      showNotification('error', err.message || 'No se pudo registrar tu calificación.');
    } finally {
      setLoadingVoteAttendanceCode(null);
    }
  };

  // Mapeos rápidos para asistencias y votos
  const attendancesBySession = useMemo(() => {
    const map = new Map<string, MyAttendanceResponse>();
    attendances.forEach((att) => {
      const sessionCode = att.registration?.session?.code || att.presentationSession?.code;
      if (sessionCode && (att.status === 'PRESENT' || att.status === 'ATTENDED')) {
        map.set(sessionCode, att);
      }
    });
    return map;
  }, [attendances]);

  const votesBySession = useMemo(() => {
    const map = new Map<string, MyVoteResponse>();
    votes.forEach((v) => {
      if (v.attendance?.sessionCode) {
        map.set(v.attendance.sessionCode, v);
      }
    });
    return map;
  }, [votes]);

  // Lista de días disponibles
  const availableDates = useMemo(() => {
    if (!schedule?.days) return [];
    return schedule.days.map((d) => d.date);
  }, [schedule]);

  // Filtrado de sesiones
  const filteredDays = useMemo(() => {
    if (!schedule?.days) return [];

    return schedule.days
      .filter((day) => selectedDate === 'all' || day.date === selectedDate)
      .map((day) => {
        const filteredBlocks = day.blocks
          .map((block) => {
            const filteredSessions = block.sessions.filter((session) => {
              // Búsqueda por texto (título, ponentes o sala)
              const q = searchQuery.toLowerCase().trim();
              const matchesQuery =
                !q ||
                session.presentation.title.toLowerCase().includes(q) ||
                session.speakers.some((s) => s.fullName.toLowerCase().includes(q)) ||
                session.location.name.toLowerCase().includes(q);

              if (!matchesQuery) return false;

              // Filtro por estado
              const isInscrito = session.myRegistration?.status === 'ACTIVE';
              const hasAttendance = attendancesBySession.has(session.code);

              if (filterMode === 'registered') return isInscrito;
              if (filterMode === 'attended') return hasAttendance;

              return true;
            });

            return {
              ...block,
              sessions: filteredSessions,
            };
          })
          .filter((block) => block.sessions.length > 0);

        return {
          ...day,
          blocks: filteredBlocks,
        };
      })
      .filter((day) => day.blocks.length > 0);
  }, [schedule, selectedDate, searchQuery, filterMode, attendancesBySession]);

  const totalFilteredSessions = useMemo(() => {
    return filteredDays.reduce((acc, d) => {
      return acc + d.blocks.reduce((bAcc, b) => bAcc + b.sessions.length, 0);
    }, 0);
  }, [filteredDays]);

  if (isLoading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center gap-3">
        <Loader2 className="w-10 h-10 animate-spin text-[#3EC4AB]" />
        <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">
          Cargando cronograma de ponencias...
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-5 animate-in fade-in duration-300">
      
      {/* ─── Notificación Toast Flotante ─── */}
      {notification && (
        <div
          className={`fixed top-20 left-1/2 -translate-x-1/2 z-50 max-w-sm w-[90%] p-3.5 rounded-2xl shadow-xl border flex items-center justify-between gap-3 text-xs font-bold animate-in fade-in slide-in-from-top-4 ${
            notification.type === 'success'
              ? 'bg-emerald-600 text-white border-emerald-700'
              : 'bg-rose-600 text-white border-rose-700'
          }`}
        >
          <div className="flex items-center gap-2">
            {notification.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 shrink-0" />
            ) : (
              <AlertCircle className="w-4 h-4 shrink-0" />
            )}
            <span>{notification.message}</span>
          </div>
          <button
            onClick={() => setNotification(null)}
            className="p-1 hover:bg-white/20 rounded-lg cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* ─── Encabezado de la Sección ─── */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="text-lg sm:text-xl font-black text-slate-900 dark:text-white tracking-tight flex items-center gap-2">
            <Presentation className="w-5 h-5 text-[#3EC4AB]" />
            Cronograma de Ponencias
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {activeCongress ? activeCongress.congress.name : 'Sesiones y Conferencias'}
          </p>
        </div>

        <button
          onClick={handleRefresh}
          disabled={isRefreshing}
          className="self-start sm:self-auto flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300 hover:text-[#3EC4AB] bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 px-3 py-1.5 rounded-xl transition-all shadow-2xs cursor-pointer disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isRefreshing ? 'animate-spin text-[#3EC4AB]' : ''}`} />
          <span>Actualizar</span>
        </button>
      </div>

      {/* ─── Buscador y Filtros ─── */}
      <div className="space-y-3 bg-white dark:bg-slate-900 p-4 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-xs">
        
        {/* Barra de Búsqueda */}
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Buscar por ponencia, ponente o sala..."
            className="w-full pl-10 pr-4 py-2.5 bg-slate-50 dark:bg-slate-800/80 border border-slate-200/80 dark:border-slate-700 rounded-2xl text-xs sm:text-sm font-medium text-slate-800 dark:text-slate-200 placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
          {searchQuery && (
            <button
              onClick={() => setSearchQuery('')}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 cursor-pointer"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>

        {/* Selector de Días de Conferencia */}
        {availableDates.length > 1 && (
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pt-1">
            <button
              onClick={() => setSelectedDate('all')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all shrink-0 cursor-pointer ${
                selectedDate === 'all'
                  ? 'bg-slate-900 dark:bg-white text-white dark:text-slate-900 shadow-xs'
                  : 'bg-slate-100 dark:bg-slate-800 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Todos los días
            </button>

            {availableDates.map((date) => (
              <button
                key={date}
                onClick={() => setSelectedDate(date)}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-bold transition-all shrink-0 cursor-pointer ${
                  selectedDate === date
                    ? 'bg-[#3EC4AB] text-white shadow-xs'
                    : 'bg-slate-100 dark:bg-slate-800 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
                }`}
              >
                <Calendar className="w-3.5 h-3.5" />
                <span>{date}</span>
              </button>
            ))}
          </div>
        )}

        {/* Filtros Rápidos (Todas, Mis Inscripciones, Asistidas) */}
        <div className="flex items-center gap-2 pt-1 border-t border-slate-100 dark:border-slate-800/60 overflow-x-auto no-scrollbar">
          <button
            onClick={() => setFilterMode('all')}
            className={`text-xs font-semibold px-2.5 py-1 rounded-lg transition-colors cursor-pointer shrink-0 ${
              filterMode === 'all'
                ? 'bg-slate-200 dark:bg-slate-800 text-slate-900 dark:text-white font-bold'
                : 'text-slate-400 hover:text-slate-600'
            }`}
          >
            Todas
          </button>
          <button
            onClick={() => setFilterMode('registered')}
            className={`text-xs font-semibold px-2.5 py-1 rounded-lg transition-colors cursor-pointer shrink-0 ${
              filterMode === 'registered'
                ? 'bg-[#3EC4AB]/15 text-[#167868] dark:text-[#3EC4AB] font-bold'
                : 'text-slate-400 hover:text-slate-600'
            }`}
          >
            Mis Inscripciones
          </button>
          <button
            onClick={() => setFilterMode('attended')}
            className={`text-xs font-semibold px-2.5 py-1 rounded-lg transition-colors cursor-pointer shrink-0 ${
              filterMode === 'attended'
                ? 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-400 font-bold'
                : 'text-slate-400 hover:text-slate-600'
            }`}
          >
            Asistidas (para calificar)
          </button>
        </div>

      </div>

      {/* ─── Lista de Ponencias por Día y Bloque ─── */}
      {filteredDays.length === 0 ? (
        <div className="py-16 text-center space-y-3 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 shadow-xs">
          <div className="p-4 rounded-3xl bg-slate-100 dark:bg-slate-800 text-slate-400 inline-flex">
            <Inbox className="w-8 h-8" />
          </div>
          <div className="space-y-1">
            <h3 className="text-sm font-bold text-slate-800 dark:text-white">
              No se encontraron ponencias
            </h3>
            <p className="text-xs text-slate-400 max-w-xs mx-auto">
              {searchQuery
                ? `No hay resultados para "${searchQuery}". Prueba con otro término.`
                : 'No hay ponencias programadas que coincidan con los filtros seleccionados.'}
            </p>
          </div>
          {(searchQuery || filterMode !== 'all' || selectedDate !== 'all') && (
            <button
              onClick={() => {
                setSearchQuery('');
                setFilterMode('all');
                setSelectedDate('all');
              }}
              className="mt-2 text-xs font-bold text-[#3EC4AB] hover:underline cursor-pointer"
            >
              Restablecer filtros
            </button>
          )}
        </div>
      ) : (
        <div className="space-y-6">
          {filteredDays.map((day) => (
            <div key={day.code} className="space-y-4">
              
              {/* Encabezado del Día */}
              <div className="sticky top-16 z-20 bg-slate-50/90 dark:bg-slate-950/90 backdrop-blur-xs py-2 flex items-center justify-between">
                <span className="inline-flex items-center gap-1.5 text-xs font-black uppercase tracking-wider text-[#3EC4AB] bg-[#3EC4AB]/10 px-3 py-1 rounded-full border border-[#3EC4AB]/20">
                  <Calendar className="w-3.5 h-3.5" />
                  <span>Día: {day.date}</span>
                </span>
              </div>

              {/* Bloques de Horarios */}
              <div className="space-y-4">
                {day.blocks.map((block) => (
                  <div key={block.code} className="space-y-3">
                    
                    {/* Horario del Bloque */}
                    <div className="flex items-center gap-2 text-xs font-bold text-slate-400 px-1">
                      <span className="w-2 h-2 rounded-full bg-slate-300 dark:bg-slate-700" />
                      <span>Bloque: {block.startTime} – {block.endTime}</span>
                    </div>

                    {/* Tarjetas de Sesión */}
                    <div className="space-y-3">
                      {block.sessions.map((session) => {
                        const att = attendancesBySession.get(session.code);
                        const vote = votesBySession.get(session.code);
                        const isRegLoading = loadingSessionCode === session.code || 
                          (!!session.myRegistration && loadingSessionCode === session.myRegistration.code);
                        const isVoteLoading = att ? loadingVoteAttendanceCode === att.code : false;

                        return (
                          <PresentationCard
                            key={session.code}
                            session={session}
                            date={day.date}
                            startTime={block.startTime}
                            endTime={block.endTime}
                            attendance={att}
                            existingVote={vote}
                            isRegistrationLoading={isRegLoading}
                            isVoteLoading={isVoteLoading}
                            onRegister={handleRegister}
                            onCancelRegistration={handleCancelRegistration}
                            onVote={handleVote}
                          />
                        );
                      })}
                    </div>

                  </div>
                ))}
              </div>

            </div>
          ))}
        </div>
      )}

    </div>
  );
};
