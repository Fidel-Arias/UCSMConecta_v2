import React, { useState, useEffect, useCallback, useRef } from 'react';
import {
  UserX,
  Search,
  Calendar,
  Clock,
  MapPin,
  RefreshCw,
  AlertTriangle,
  CheckCircle2,
  XCircle,
  Users,
  Presentation,
  Building2,
  ShieldAlert,
  ChevronRight,
  Filter,
  Check,
  Radio,
} from 'lucide-react';
import { congressesApi } from '../../congresses/api/congressesApi';
import { sessionsApi } from '../../sessions/api/sessionsApi';
import { presentationRegistrationApi } from '../api/presentationRegistrationApi';
import {
  createRegistrationStompClient,
  type PresentationRegistrationSocketMessage,
} from '../services/presentationRegistrationSocket';
import type { Congress } from '../../congresses/types/congressTypes';
import type { PresentationSession } from '../../sessions/types/sessionTypes';
import type {
  SessionParticipantRegistration,
  PresentationRegistrationStatus,
} from '../types/presentationRegistrationTypes';
import { CancelRegistrationModal } from '../components/CancelRegistrationModal';

export const PresentationRegistrationsPage: React.FC = () => {
  // Congresos
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');
  const [isLoadingCongresses, setIsLoadingCongresses] = useState<boolean>(true);

  // Sesiones / Salas
  const [sessions, setSessions] = useState<PresentationSession[]>([]);
  const [sessionSearch, setSessionSearch] = useState<string>('');
  const [selectedSession, setSelectedSession] = useState<PresentationSession | null>(null);
  const [isLoadingSessions, setIsLoadingSessions] = useState<boolean>(false);

  // Participantes inscritos en la sesión seleccionada
  const [registrations, setRegistrations] = useState<SessionParticipantRegistration[]>([]);
  const [participantSearch, setParticipantSearch] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'CANCELLED'>('ACTIVE');
  const [isLoadingRegistrations, setIsLoadingRegistrations] = useState<boolean>(false);
  const [currentPage, setCurrentPage] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(0);
  const [totalElements, setTotalElements] = useState<number>(0);

  // Estado WebSocket
  const [isWsConnected, setIsWsConnected] = useState<boolean>(false);

  // Modal de Cancelación / Liberación de Aforo
  const [registrationToCancel, setRegistrationToCancel] = useState<SessionParticipantRegistration | null>(null);
  const [isCancelling, setIsCancelling] = useState<boolean>(false);

  // Toast Notification
  const [toastMessage, setToastMessage] = useState<{ text: string; isError?: boolean } | null>(null);

  // Referencia a selectedSession para usar dentro del callback de WebSocket sin stale closures
  const selectedSessionRef = useRef<PresentationSession | null>(null);
  selectedSessionRef.current = selectedSession;

  const showToast = (text: string, isError = false) => {
    setToastMessage({ text, isError });
    setTimeout(() => setToastMessage(null), 4000);
  };

  // 1. Cargar Congresos
  useEffect(() => {
    const loadCongresses = async () => {
      try {
        setIsLoadingCongresses(true);
        const list = await congressesApi.getAllCongresses();
        setCongresses(list);
        if (list.length > 0) {
          const active = list.find((c) => c.isActive) || list[0];
          setSelectedCongressCode(active.code);
        }
      } catch (err) {
        console.error('Error al cargar congresos:', err);
        showToast('Error al conectar con el servidor para obtener congresos', true);
      } finally {
        setIsLoadingCongresses(false);
      }
    };
    loadCongresses();
  }, []);

  // 2. Cargar Sesiones / Salas al cambiar de Congreso
  useEffect(() => {
    if (!selectedCongressCode) {
      setSessions([]);
      setSelectedSession(null);
      return;
    }

    const loadSessions = async () => {
      try {
        setIsLoadingSessions(true);
        const res = await sessionsApi.getPresentationSessions(selectedCongressCode);
        const activeSessions = (res.content || []).filter((s) => s.isActive !== false);
        setSessions(activeSessions);
        // Seleccionar automáticamente la primera si existe
        if (activeSessions.length > 0) {
          setSelectedSession(activeSessions[0]);
        } else {
          setSelectedSession(null);
        }
      } catch (err) {
        console.error('Error al cargar sesiones del congreso:', err);
        showToast('Error al cargar las sesiones/salas del congreso', true);
      } finally {
        setIsLoadingSessions(false);
      }
    };

    loadSessions();
  }, [selectedCongressCode]);

  // 3. Cargar Participantes Inscritos en la Sesión Seleccionada
  const loadRegistrations = useCallback(
    async (isBackground = false) => {
      if (!selectedCongressCode || !selectedSession) {
        setRegistrations([]);
        setTotalElements(0);
        setTotalPages(0);
        return;
      }

      try {
        if (!isBackground) {
          setIsLoadingRegistrations(true);
        }
        const statusParam: PresentationRegistrationStatus | undefined =
          statusFilter === 'ACTIVE'
            ? 'ACTIVE'
            : statusFilter === 'CANCELLED'
            ? 'CANCELLED'
            : undefined;

        const res = await presentationRegistrationApi.getSessionRegistrations(
          selectedCongressCode,
          selectedSession.code,
          {
            status: statusParam,
            search: participantSearch.trim() || undefined,
            page: currentPage,
            size: 20,
          }
        );

        setRegistrations(res.content || []);
        setTotalPages(res.totalPages || 0);
        setTotalElements(res.totalElements || 0);
      } catch (err) {
        console.error('Error al cargar inscripciones de la sesión:', err);
        if (!isBackground) {
          showToast('Error al obtener inscripciones de la sala/sesión', true);
        }
      } finally {
        if (!isBackground) {
          setIsLoadingRegistrations(false);
        }
      }
    },
    [selectedCongressCode, selectedSession, statusFilter, participantSearch, currentPage]
  );

  // Resetear paginación cuando cambia la sesión o filtros
  useEffect(() => {
    setCurrentPage(0);
  }, [selectedSession, statusFilter, participantSearch]);

  useEffect(() => {
    loadRegistrations();
  }, [loadRegistrations]);

  // 4. Suscripción WebSocket en Tiempo Real para Asistencia e Inscripciones
  useEffect(() => {
    if (!selectedCongressCode) return;

    const { disconnect } = createRegistrationStompClient(
      selectedCongressCode,
      (event: PresentationRegistrationSocketMessage) => {
        const currentSession = selectedSessionRef.current;
        if (!currentSession) return;

        // Comprobar si el evento pertenece a la sesión actualmente abierta
        if (event.sessionCode === currentSession.code) {
          if (event.type === 'ATTENDANCE_RECORDED' && event.registrationCode) {
            // Actualización optimista instantánea en el estado de participantes
            setRegistrations((prev) =>
              prev.map((reg) => {
                if (reg.code === event.registrationCode) {
                  return {
                    ...reg,
                    hasAttended: true,
                    attendanceTime: event.attendedAt || new Date().toISOString(),
                    canCancel: false,
                  };
                }
                return reg;
              })
            );
            // Sincronización en segundo plano con el servidor
            loadRegistrations(true);
          } else if (event.type === 'ATTENDANCE_CANCELLED' && event.registrationCode) {
            setRegistrations((prev) =>
              prev.map((reg) => {
                if (reg.code === event.registrationCode) {
                  return {
                    ...reg,
                    hasAttended: false,
                    attendanceTime: null,
                    canCancel: true,
                  };
                }
                return reg;
              })
            );
            loadRegistrations(true);
          } else if (
            event.type === 'REGISTRATION_CHANGED' ||
            event.type === 'REGISTRATION_CREATED' ||
            event.type === 'REGISTRATION_CANCELLED'
          ) {
            loadRegistrations(true);
          }
        }
      },
      (connected) => {
        setIsWsConnected(connected);
      }
    );

    return () => {
      disconnect();
    };
  }, [selectedCongressCode, loadRegistrations]);

  // Confirmar cancelación / liberación de cupo
  const handleConfirmCancel = async (reason: string) => {
    if (!selectedCongressCode || !selectedSession || !registrationToCancel) return;

    try {
      setIsCancelling(true);
      await presentationRegistrationApi.cancelRegistration(
        selectedCongressCode,
        selectedSession.code,
        registrationToCancel.code,
        reason
      );
      showToast('Inscripción anulada y cupo de aforo liberado exitosamente.');
      setRegistrationToCancel(null);
      await loadRegistrations();
    } catch (err: any) {
      console.error('Error al anular inscripción:', err);
      const msg =
        err?.response?.data?.message ||
        'No se pudo anular la inscripción. Verifique si el participante ya registró asistencia.';
      showToast(msg, true);
    } finally {
      setIsCancelling(false);
    }
  };

  // Filtrar sesiones en memoria por texto (título ponencia o nombre de sala)
  const filteredSessions = sessions.filter((s) => {
    if (!sessionSearch.trim()) return true;
    const term = sessionSearch.toLowerCase();
    const title = s.presentation?.title?.toLowerCase() || '';
    const location = s.location?.name?.toLowerCase() || '';
    return title.includes(term) || location.includes(term);
  });

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      {/* Toast Notification */}
      {toastMessage && (
        <div
          className={`fixed bottom-6 right-6 z-50 flex items-center gap-3 px-5 py-3.5 rounded-2xl shadow-2xl text-xs font-semibold backdrop-blur-md transition-all ${
            toastMessage.isError
              ? 'bg-rose-500/90 text-white shadow-rose-500/20 border border-rose-400'
              : 'bg-emerald-600/90 text-white shadow-emerald-500/20 border border-emerald-400'
          }`}
        >
          {toastMessage.isError ? (
            <AlertTriangle className="w-4 h-4 shrink-0" />
          ) : (
            <Check className="w-4 h-4 shrink-0" />
          )}
          <span>{toastMessage.text}</span>
        </div>
      )}

      {/* Header Principal y Selector de Congreso */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <Presentation className="w-4 h-4" />
            <span>Supervisión de Aforos y Asistencia</span>
          </div>
          <div className="flex items-center gap-3">
            <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
              Inscripciones a Ponencias por Sala
            </h1>
            {/* Indicador de Conexión en Tiempo Real */}
            <span
              className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-semibold border transition-colors ${
                isWsConnected
                  ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20'
                  : 'bg-slate-100 dark:bg-slate-800 text-slate-500 border-slate-200 dark:border-slate-700'
              }`}
              title={
                isWsConnected
                  ? 'Conectado a WebSockets: Las asistencias se actualizan en vivo.'
                  : 'Conectando servicio en tiempo real...'
              }
            >
              <span
                className={`w-2 h-2 rounded-full ${
                  isWsConnected ? 'bg-emerald-500 animate-pulse' : 'bg-slate-400'
                }`}
              />
              <span className="hidden sm:inline">
                {isWsConnected ? 'En tiempo real' : 'Conectando...'}
              </span>
            </span>
          </div>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-2xl">
            Supervisa los asistentes inscritos por sala/sesión y anula inscripciones de participantes ausentes para liberar aforo inmediatamente.
          </p>
        </div>

        {/* Selector de Congreso */}
        <div className="flex flex-col space-y-1 min-w-[260px]">
          <label className="text-[11px] font-bold text-slate-600 dark:text-slate-400 uppercase tracking-wider">
            Congreso Activo
          </label>
          <div className="relative">
            <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <select
              value={selectedCongressCode}
              onChange={(e) => setSelectedCongressCode(e.target.value)}
              disabled={isLoadingCongresses}
              className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-50"
            >
              {congresses.map((c) => (
                <option key={c.code} value={c.code}>
                  [{c.acronym}] {c.name}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Grid Principal: Izquierda (Salas/Sesiones) - Derecha (Inscripciones de la Sala) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* PANEL IZQUIERDO: Lista de Salas / Ponencias */}
        <div className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-5 space-y-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <div className="p-2 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
                <MapPin className="w-4 h-4" />
              </div>
              <h2 className="text-sm font-bold text-slate-900 dark:text-white">
                Salas y Ponencias ({filteredSessions.length})
              </h2>
            </div>
            {isLoadingSessions && (
              <RefreshCw className="w-4 h-4 text-slate-400 animate-spin" />
            )}
          </div>

          {/* Buscador de Salas/Ponencias */}
          <div className="relative">
            <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <input
              type="text"
              value={sessionSearch}
              onChange={(e) => setSessionSearch(e.target.value)}
              placeholder="Buscar por ponencia o sala..."
              className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/80 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            />
          </div>

          {/* Listado de Salas / Sesiones */}
          <div className="space-y-2.5 max-h-[650px] overflow-y-auto pr-1">
            {isLoadingSessions ? (
              <div className="py-12 text-center text-xs text-slate-400">
                <RefreshCw className="w-6 h-6 animate-spin mx-auto mb-2 text-[#3EC4AB]" />
                Cargando salas y ponencias...
              </div>
            ) : filteredSessions.length === 0 ? (
              <div className="py-12 text-center text-xs text-slate-400 border border-dashed border-slate-200 dark:border-slate-800 rounded-2xl">
                No se encontraron ponencias programadas.
              </div>
            ) : (
              filteredSessions.map((s) => {
                const isSelected = selectedSession?.code === s.code;
                return (
                  <button
                    key={s.code}
                    onClick={() => setSelectedSession(s)}
                    className={`w-full text-left p-4 rounded-2xl transition-all border ${
                      isSelected
                        ? 'bg-[#3EC4AB]/10 border-[#3EC4AB] shadow-md shadow-[#3EC4AB]/5'
                        : 'bg-slate-50/60 dark:bg-slate-800/40 border-slate-200/70 dark:border-slate-800 hover:bg-slate-100/80 dark:hover:bg-slate-800/80'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="space-y-1 flex-1 min-w-0">
                        {/* Sala / Ubicación */}
                        <div className="flex items-center gap-1.5 text-xs font-bold text-[#3EC4AB] truncate">
                          <MapPin className="w-3.5 h-3.5 shrink-0" />
                          <span className="truncate">{s.location?.name || 'Sala General'}</span>
                          {s.location?.capacity && (
                            <span className="text-[10px] px-1.5 py-0.2 rounded-md bg-slate-200 dark:bg-slate-700 text-slate-700 dark:text-slate-300 font-normal">
                              Cap: {s.location.capacity}
                            </span>
                          )}
                        </div>

                        {/* Título de la ponencia */}
                        <h4 className="text-xs font-semibold text-slate-900 dark:text-white line-clamp-2 leading-relaxed">
                          {s.presentation?.title || 'Ponencia sin título'}
                        </h4>

                        {/* Fecha y Horario */}
                        <div className="flex flex-wrap items-center gap-3 text-[11px] text-slate-500 dark:text-slate-400 pt-1">
                          <span className="flex items-center gap-1">
                            <Calendar className="w-3 h-3 text-slate-400" />
                            {s.timeBlock?.date}
                          </span>
                          <span className="flex items-center gap-1 font-mono">
                            <Clock className="w-3 h-3 text-slate-400" />
                            {s.timeBlock?.startTime?.slice(0, 5)} - {s.timeBlock?.endTime?.slice(0, 5)}
                          </span>
                        </div>
                      </div>

                      <ChevronRight
                        className={`w-4 h-4 mt-1 shrink-0 transition-transform ${
                          isSelected ? 'text-[#3EC4AB] translate-x-1' : 'text-slate-300 dark:text-slate-600'
                        }`}
                      />
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>

        {/* PANEL DERECHO: Participantes Inscritos en la Sala */}
        <div className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 space-y-5">
          {selectedSession ? (
            <>
              {/* Header de la Sesión Seleccionada */}
              <div className="p-4 rounded-2xl bg-slate-50 dark:bg-slate-950/70 border border-slate-200/80 dark:border-slate-800/80 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-bold uppercase tracking-wider bg-[#3EC4AB]/15 text-[#3EC4AB] border border-[#3EC4AB]/20">
                      Sala Seleccionada
                    </span>
                    <span className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5 text-[#3EC4AB]" />
                      {selectedSession.location?.name}
                    </span>
                  </div>
                  <h3 className="text-sm font-bold text-slate-900 dark:text-white leading-snug">
                    {selectedSession.presentation?.title}
                  </h3>
                  <div className="flex items-center gap-3 text-xs text-slate-500 dark:text-slate-400">
                    <span className="flex items-center gap-1">
                      <Calendar className="w-3.5 h-3.5 text-slate-400" />
                      {selectedSession.timeBlock?.date}
                    </span>
                    <span>•</span>
                    <span className="flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5 text-slate-400" />
                      {selectedSession.timeBlock?.startTime?.slice(0, 5)} -{' '}
                      {selectedSession.timeBlock?.endTime?.slice(0, 5)}
                    </span>
                  </div>
                </div>

                <div className="flex items-center gap-3 self-end sm:self-center">
                  <div className="text-right">
                    <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block">
                      Registrados
                    </span>
                    <span className="text-base font-extrabold text-[#3EC4AB]">
                      {totalElements}
                    </span>
                  </div>
                  <button
                    onClick={() => loadRegistrations(false)}
                    disabled={isLoadingRegistrations}
                    className="p-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
                    title="Actualizar lista"
                  >
                    <RefreshCw
                      className={`w-4 h-4 ${isLoadingRegistrations ? 'animate-spin text-[#3EC4AB]' : ''}`}
                    />
                  </button>
                </div>
              </div>

              {/* Filtros y Buscador de Participantes */}
              <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3">
                {/* Pestañas de Estado */}
                <div className="flex items-center gap-1 p-1 bg-slate-100 dark:bg-slate-800/80 rounded-2xl w-fit">
                  <button
                    onClick={() => setStatusFilter('ACTIVE')}
                    className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                      statusFilter === 'ACTIVE'
                        ? 'bg-white dark:bg-slate-700 text-[#3EC4AB] shadow-sm'
                        : 'text-slate-500 dark:text-slate-400 hover:text-slate-900'
                    }`}
                  >
                    Activos
                  </button>
                  <button
                    onClick={() => setStatusFilter('ALL')}
                    className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                      statusFilter === 'ALL'
                        ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                        : 'text-slate-500 dark:text-slate-400 hover:text-slate-900'
                    }`}
                  >
                    Todos
                  </button>
                  <button
                    onClick={() => setStatusFilter('CANCELLED')}
                    className={`px-3 py-1.5 rounded-xl text-xs font-bold transition-all ${
                      statusFilter === 'CANCELLED'
                        ? 'bg-white dark:bg-slate-700 text-rose-500 shadow-sm'
                        : 'text-slate-500 dark:text-slate-400 hover:text-slate-900'
                    }`}
                  >
                    Anulados
                  </button>
                </div>

                {/* Buscador de participante dentro de la sesión */}
                <div className="relative flex-1 sm:max-w-xs">
                  <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                  <input
                    type="text"
                    value={participantSearch}
                    onChange={(e) => setParticipantSearch(e.target.value)}
                    placeholder="Buscar participante (DNI, nombre)..."
                    className="w-full pl-10 pr-4 py-2 text-xs rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>
              </div>

              {/* Listado de Participantes de la Sesión */}
              <div className="space-y-3">
                {isLoadingRegistrations ? (
                  <div className="py-16 text-center text-xs text-slate-400">
                    <RefreshCw className="w-6 h-6 animate-spin mx-auto mb-2 text-[#3EC4AB]" />
                    Cargando participantes inscritos...
                  </div>
                ) : registrations.length === 0 ? (
                  <div className="py-16 text-center text-xs text-slate-400 border border-dashed border-slate-200 dark:border-slate-800 rounded-3xl">
                    <Users className="w-10 h-10 text-slate-300 dark:text-slate-700 mx-auto mb-2" />
                    No hay participantes registrados con los criterios seleccionados.
                  </div>
                ) : (
                  registrations.map((reg) => {
                    const isActive = reg.status === 'ACTIVE';
                    return (
                      <div
                        key={reg.code}
                        className={`p-4 rounded-2xl border transition-all ${
                          isActive
                            ? 'bg-slate-50/70 dark:bg-slate-800/40 border-slate-200/80 dark:border-slate-800'
                            : 'bg-rose-500/5 dark:bg-rose-950/20 border-rose-500/20'
                        }`}
                      >
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                          {/* Info del Participante */}
                          <div className="space-y-1.5 flex-1 min-w-0">
                            <div className="flex flex-wrap items-center gap-2">
                              {/* Badge Asistencia */}
                              {reg.hasAttended ? (
                                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20 animate-in fade-in duration-300">
                                  <CheckCircle2 className="w-3 h-3" />
                                  Asistió
                                  {reg.attendanceTime && (
                                    <span className="font-normal opacity-75">
                                      ({new Date(reg.attendanceTime).toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit' })})
                                    </span>
                                  )}
                                </span>
                              ) : isActive ? (
                                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-amber-500/10 text-amber-600 dark:text-amber-400 border border-amber-500/20">
                                  <Clock className="w-3 h-3" />
                                  Sin Asistencia
                                </span>
                              ) : (
                                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-rose-500/10 text-rose-500 border border-rose-500/20">
                                  <XCircle className="w-3 h-3" />
                                  Inscripción Anulada
                                </span>
                              )}

                              <span className="text-[11px] font-mono text-slate-400">
                                DNI: {reg.participant.documentNumber}
                              </span>

                              <span className="text-[11px] px-2 py-0.5 rounded bg-slate-200 dark:bg-slate-700 text-slate-700 dark:text-slate-300 font-medium">
                                {reg.participant.participantType}
                              </span>
                            </div>

                            {/* Nombre del participante */}
                            <h4 className="text-sm font-bold text-slate-900 dark:text-white">
                              {reg.participant.fullName}
                            </h4>

                            <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500 dark:text-slate-400">
                              <span>{reg.participant.email}</span>
                              {reg.participant.professionalSchool && (
                                <>
                                  <span>•</span>
                                  <span className="truncate max-w-[200px]">
                                    {reg.participant.professionalSchool}
                                  </span>
                                </>
                              )}
                              <span>•</span>
                              <span>
                                Inscrito el {new Date(reg.registeredAt).toLocaleDateString('es-PE')}
                              </span>
                            </div>

                            {/* Motivo de cancelación si está cancelada */}
                            {!isActive && (
                              <div className="mt-2 text-xs bg-rose-500/10 text-rose-600 dark:text-rose-400 p-2 rounded-xl border border-rose-500/15">
                                <strong>Motivo de anulación:</strong>{' '}
                                {reg.cancellationReason || 'Cancelado por el Administrador'}
                                {reg.cancelledAt && (
                                  <span className="text-slate-400 ml-2">
                                    ({new Date(reg.cancelledAt).toLocaleString('es-PE')})
                                  </span>
                                )}
                              </div>
                            )}
                          </div>

                          {/* Botón de Cancelar / Liberar Cupo */}
                          {isActive && (
                            <div className="shrink-0 self-start sm:self-center">
                              {reg.canCancel ? (
                                <button
                                  onClick={() => setRegistrationToCancel(reg)}
                                  className="inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-bold rounded-xl text-rose-600 dark:text-rose-400 bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/20 transition-all shadow-sm"
                                  title="Anular inscripción y liberar cupo de aforo"
                                >
                                  <UserX className="w-4 h-4" />
                                  <span>Liberar Cupo</span>
                                </button>
                              ) : (
                                <span
                                  className="inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold rounded-xl text-slate-400 dark:text-slate-500 bg-slate-100 dark:bg-slate-800 border border-slate-200 dark:border-slate-700 cursor-not-allowed"
                                  title="No se puede anular porque el participante ya marcó asistencia"
                                >
                                  <ShieldAlert className="w-4 h-4" />
                                  <span>Asistencia Marcada</span>
                                </span>
                              )}
                            </div>
                          )}
                        </div>
                      </div>
                    );
                  })
                )}
              </div>

              {/* Paginación si hay más páginas */}
              {totalPages > 1 && (
                <div className="flex items-center justify-between pt-4 border-t border-slate-200/80 dark:border-slate-800 text-xs">
                  <span className="text-slate-500">
                    Página {currentPage + 1} de {totalPages} ({totalElements} participantes)
                  </span>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => setCurrentPage((p) => Math.max(p - 1, 0))}
                      disabled={currentPage === 0 || isLoadingRegistrations}
                      className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40"
                    >
                      Anterior
                    </button>
                    <button
                      onClick={() => setCurrentPage((p) => Math.min(p + 1, totalPages - 1))}
                      disabled={currentPage >= totalPages - 1 || isLoadingRegistrations}
                      className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 disabled:opacity-40"
                    >
                      Siguiente
                    </button>
                  </div>
                </div>
              )}
            </>
          ) : (
            <div className="py-24 text-center text-slate-400">
              <MapPin className="w-12 h-12 text-slate-300 dark:text-slate-700 mx-auto mb-3" />
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">
                Selecciona una Sala / Ponencia
              </h3>
              <p className="text-xs text-slate-400 max-w-sm mx-auto mt-1">
                Haz clic en una sala o ponencia de la columna izquierda para ver a los participantes inscritos y liberar cupos por inasistencia.
              </p>
            </div>
          )}
        </div>
      </div>

      {/* Modal de Cancelación */}
      <CancelRegistrationModal
        isOpen={Boolean(registrationToCancel)}
        registration={registrationToCancel}
        sessionTitle={selectedSession?.presentation?.title || ''}
        sessionLocation={selectedSession?.location?.name || ''}
        sessionTime={
          selectedSession
            ? `${selectedSession.timeBlock?.date} (${selectedSession.timeBlock?.startTime?.slice(0, 5)} - ${selectedSession.timeBlock?.endTime?.slice(0, 5)})`
            : ''
        }
        isCancelling={isCancelling}
        onClose={() => setRegistrationToCancel(null)}
        onConfirm={handleConfirmCancel}
      />
    </div>
  );
};
