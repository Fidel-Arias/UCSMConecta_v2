import React, { useState, useEffect, useRef } from 'react';
import { QrCode, CheckCircle2, AlertCircle, Camera, Users, MapPin, Clock, Calendar, Search, BookOpen, AlertTriangle } from 'lucide-react';
import type { DataResponseCollaborator, DataResponseAforo, ParticipantLookup } from '../types/attendanceTypes';
import { attendanceApi } from '../api/attendanceApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import { sessionsApi } from '../../sessions/api/sessionsApi';
import type { Congress } from '../../congresses/types/congressTypes';
import type { PresentationSession } from '../../sessions/types/sessionTypes';
import { CameraQrScannerModal } from './CameraQrScannerModal';

export const AttendanceScannerTab: React.FC = () => {
  // Catalog State
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState('');

  const [presentationSessions, setPresentationSessions] = useState<PresentationSession[]>([]);
  const [selectedSessionCode, setSelectedSessionCode] = useState('');
  const [selectedSession, setSelectedSession] = useState<PresentationSession | null>(null);

  const [loadingSessions, setLoadingSessions] = useState(false);

  // Scanner & Input State
  const [documentInput, setDocumentInput] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isCameraOpen, setIsCameraOpen] = useState(false);

  // Aforo Monitor
  const [aforoData, setAforoData] = useState<DataResponseAforo | null>(null);
  const [loadingAforo, setLoadingAforo] = useState(false);

  // Result & Lookup
  const [lastResult, setLastResult] = useState<{
    success: boolean;
    message: string;
    participant?: ParticipantLookup | null;
    timestamp: string;
  } | null>(null);

  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    loadCongresses();
  }, []);

  useEffect(() => {
    if (selectedCongressCode) {
      loadPresentationSessions(selectedCongressCode);
    } else {
      setPresentationSessions([]);
      setSelectedSessionCode('');
      setSelectedSession(null);
    }
  }, [selectedCongressCode]);

  useEffect(() => {
    if (selectedSessionCode && presentationSessions.length > 0) {
      const session = presentationSessions.find((s) => s.code === selectedSessionCode) || null;
      setSelectedSession(session);
      if (session && session.timeBlock.id) {
        fetchAforo(session.timeBlock.id, session.location.code);
      } else {
        setAforoData(null);
      }
    } else {
      setSelectedSession(null);
      setAforoData(null);
    }
  }, [selectedSessionCode, presentationSessions]);

  const loadCongresses = async () => {
    try {
      const list = await congressesApi.getAllCongresses();
      const activeList = list.filter((c) => c.isActive);
      setCongresses(activeList);
      if (activeList.length > 0) {
        setSelectedCongressCode(activeList[0].code);
      }
    } catch (e) {
      console.error('Error cargando congresos:', e);
    }
  };

  const loadPresentationSessions = async (congressCode: string) => {
    try {
      setLoadingSessions(true);
      const res = await sessionsApi.getPresentationSessions(congressCode);
      const activeSessions = res.content.filter((s) => s.isActive !== false);
      setPresentationSessions(activeSessions);

      if (activeSessions.length > 0) {
        setSelectedSessionCode(activeSessions[0].code);
      } else {
        setSelectedSessionCode('');
        setSelectedSession(null);
      }
    } catch (e) {
      console.error('Error cargando sesiones de presentación:', e);
      setPresentationSessions([]);
      setSelectedSessionCode('');
      setSelectedSession(null);
    } finally {
      setLoadingSessions(false);
    }
  };

  const fetchAforo = async (bloqueId: number, locCode?: string) => {
    try {
      setLoadingAforo(true);
      const data = await attendanceApi.getAforoPorBloque(bloqueId, locCode || undefined);
      setAforoData(data);
    } catch (e) {
      console.error('Error obteniendo aforo:', e);
    } finally {
      setLoadingAforo(false);
    }
  };

  const handleRegisterAttendance = async (inputVal?: string) => {
    const rawValue = (inputVal || documentInput).trim();
    if (!rawValue) return;

    if (!selectedSession || !selectedSession.timeBlock.id) {
      setLastResult({
        success: false,
        message: 'Por favor selecciona una Ponencia Programada (Sesión) válida.',
        timestamp: new Date().toLocaleTimeString(),
      });
      return;
    }

    setIsSubmitting(true);
    try {
      // Intentar lookup previo de participante por DNI
      const participantInfo = await attendanceApi.lookupParticipantByDocument(rawValue);

      const res: DataResponseCollaborator = await attendanceApi.registrarAsistencia({
        documentoParticipante: rawValue,
        bloqueId: selectedSession.timeBlock.id,
        ubicacionCod: selectedSession.location.code,
        congresoCod: selectedCongressCode || undefined,
      });

      const nowStr = new Date().toLocaleTimeString();

      if (res.error) {
        setLastResult({
          success: false,
          message: res.error,
          participant: participantInfo,
          timestamp: nowStr,
        });
      } else {
        setLastResult({
          success: true,
          message: res.success || `Asistencia registrada correctamente para DNI: ${rawValue}`,
          participant: participantInfo,
          timestamp: nowStr,
        });
        setDocumentInput('');
        // Refrescar aforo
        fetchAforo(selectedSession.timeBlock.id, selectedSession.location.code);
      }
    } catch (err: any) {
      console.error('Error al registrar asistencia:', err);
      const msg = err.response?.data?.message || err.message || 'Error interno al registrar la asistencia.';
      setLastResult({
        success: false,
        message: msg,
        timestamp: new Date().toLocaleTimeString(),
      });
    } finally {
      setIsSubmitting(false);
      if (inputRef.current) {
        inputRef.current.focus();
      }
    }
  };

  const handleFormSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    handleRegisterAttendance();
  };

  const handleCameraScan = (code: string) => {
    setDocumentInput(code);
    handleRegisterAttendance(code);
  };

  // Porcentaje aforo
  const pct = aforoData?.porcentajeOcupacion || 0;
  const aforoColor =
    pct >= 95 ? 'bg-rose-500 text-rose-500' : pct >= 75 ? 'bg-amber-500 text-amber-500' : 'bg-emerald-500 text-emerald-500';

  return (
    <div className="space-y-6">
      {/* Session Selection Header Card */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-5 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-extrabold text-slate-400 uppercase tracking-wider flex items-center gap-2">
            <BookOpen className="w-4 h-4 text-[#3EC4AB]" />
            Selección de Ponencia Programada (Sesión)
          </h3>
          <span className="text-[11px] font-bold text-amber-500 bg-amber-500/10 px-2.5 py-1 rounded-full border border-amber-500/20">
            Requerido para Control de Asistencia
          </span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {/* Congreso */}
          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Congreso Activo
            </label>
            <select
              value={selectedCongressCode}
              onChange={(e) => setSelectedCongressCode(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-medium outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {congresses.map((c) => (
                <option key={c.code} value={c.code}>
                  [{c.acronym}] {c.name}
                </option>
              ))}
            </select>
          </div>

          {/* Ponencia Programada */}
          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Ponencia / Sesión Programada (Bloque + Aula)
            </label>
            {loadingSessions ? (
              <div className="px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-400 text-xs animate-pulse">
                Cargando ponencias programadas...
              </div>
            ) : (
              <select
                value={selectedSessionCode}
                onChange={(e) => setSelectedSessionCode(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              >
                {presentationSessions.length === 0 ? (
                  <option value="">-- No hay ponencias programadas en este congreso --</option>
                ) : (
                  <>
                    <option value="">-- Seleccionar Ponencia Programada --</option>
                    {presentationSessions.map((s) => (
                      <option key={s.code} value={s.code}>
                        {s.presentation.title} ({s.timeBlock.startTime.substring(0, 5)} - {s.timeBlock.endTime.substring(0, 5)} hrs | {s.location.name})
                      </option>
                    ))}
                  </>
                )}
              </select>
            )}
          </div>
        </div>

        {/* Selected Session Info Details Box */}
        {selectedSession ? (
          <div className="p-4 rounded-2xl bg-[#3EC4AB]/5 border border-[#3EC4AB]/20 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-[10px] font-black uppercase text-[#3EC4AB] tracking-wider">
                Sesión Actual Seleccionada
              </span>
              <span className="text-xs font-mono font-bold text-slate-500">
                {selectedSession.timeBlock.date}
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
              <div>
                <span className="text-slate-400 block text-[10px] font-bold uppercase">Ponencia</span>
                <span className="font-extrabold text-slate-900 dark:text-white">
                  {selectedSession.presentation.title}
                </span>
              </div>

              <div>
                <span className="text-slate-400 block text-[10px] font-bold uppercase">Bloque Horario</span>
                <span className="font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1.5 mt-0.5">
                  <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" />
                  {selectedSession.timeBlock.startTime.substring(0, 5)} - {selectedSession.timeBlock.endTime.substring(0, 5)} hrs
                </span>
              </div>

              <div>
                <span className="text-slate-400 block text-[10px] font-bold uppercase">Ubicación / Aula</span>
                <span className="font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1.5 mt-0.5">
                  <MapPin className="w-3.5 h-3.5 text-[#3EC4AB]" />
                  {selectedSession.location.name}
                  {selectedSession.location.capacity && (
                    <span className="text-[10px] font-semibold text-slate-400">
                      (Cap. {selectedSession.location.capacity})
                    </span>
                  )}
                </span>
              </div>
            </div>
          </div>
        ) : (
          <div className="p-3.5 rounded-2xl bg-amber-500/10 border border-amber-500/20 text-amber-600 dark:text-amber-400 text-xs font-bold flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span>
              Por favor selecciona una Ponencia Programada arriba para activar la marcación de asistencia.
            </span>
          </div>
        )}
      </div>

      {/* Main Scanner Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left: Input & Scanner (2 cols) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="p-2.5 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
                  <QrCode className="w-6 h-6" />
                </div>
                <div>
                  <h3 className="font-extrabold text-base text-slate-900 dark:text-white">
                    Escaneo & Marcación de Asistencia
                  </h3>
                  <p className="text-xs text-slate-500">
                    Soporta lector de código de barras USB, cámara web o teclado.
                  </p>
                </div>
              </div>

              <button
                type="button"
                disabled={!selectedSession}
                onClick={() => setIsCameraOpen(true)}
                className="flex items-center gap-2 px-3.5 py-2 bg-slate-100 dark:bg-slate-800 hover:bg-[#3EC4AB]/10 hover:text-[#3EC4AB] text-slate-700 dark:text-slate-300 rounded-2xl text-xs font-bold transition-all border border-slate-200 dark:border-slate-700 disabled:opacity-40 disabled:cursor-not-allowed"
              >
                <Camera className="w-4 h-4 text-[#3EC4AB]" />
                <span>Usar Cámara</span>
              </button>
            </div>

            {/* Form Input */}
            <form onSubmit={handleFormSubmit} className="space-y-3">
              <div className="relative">
                <Search className="w-5 h-5 absolute left-4 top-3.5 text-slate-400" />
                <input
                  ref={inputRef}
                  type="text"
                  autoFocus
                  disabled={!selectedSession}
                  value={documentInput}
                  onChange={(e) => setDocumentInput(e.target.value)}
                  placeholder={
                    selectedSession
                      ? 'Escanea el QR o ingresa DNI de 8 dígitos...'
                      : 'Selecciona una ponencia programada para habilitar...'
                  }
                  className="w-full pl-12 pr-4 py-3.5 rounded-2xl border-2 border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/80 text-slate-900 dark:text-white font-mono text-base font-bold outline-none focus:border-[#3EC4AB] focus:ring-4 focus:ring-[#3EC4AB]/10 transition-all disabled:opacity-50 disabled:cursor-not-allowed"
                />
              </div>

              <button
                type="submit"
                disabled={!selectedSession || isSubmitting || !documentInput.trim()}
                className="w-full py-3 bg-[#3EC4AB] text-slate-950 font-black text-sm rounded-2xl hover:bg-[#3EC4AB]/90 transition-all shadow-lg shadow-[#3EC4AB]/20 disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
              >
                <CheckCircle2 className="w-4 h-4" />
                <span>{isSubmitting ? 'Registrando...' : 'Marcar Asistencia'}</span>
              </button>
            </form>
          </div>

          {/* Last Result Card */}
          {lastResult && (
            <div
              className={`p-6 rounded-3xl border shadow-xl animate-fade-in ${
                lastResult.success
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-900 dark:text-emerald-300'
                  : 'bg-rose-500/10 border-rose-500/30 text-rose-900 dark:text-rose-300'
              }`}
            >
              <div className="flex items-start gap-4">
                <div
                  className={`p-3 rounded-2xl shrink-0 ${
                    lastResult.success ? 'bg-emerald-500 text-slate-950' : 'bg-rose-500 text-white'
                  }`}
                >
                  {lastResult.success ? (
                    <CheckCircle2 className="w-6 h-6" />
                  ) : (
                    <AlertCircle className="w-6 h-6" />
                  )}
                </div>

                <div className="flex-1 space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-black uppercase tracking-wider">
                      {lastResult.success ? 'Asistencia Registrada Exitosamente' : 'Error en Registro'}
                    </span>
                    <span className="text-[11px] opacity-75 font-mono">{lastResult.timestamp}</span>
                  </div>

                  <p className="text-sm font-extrabold">{lastResult.message}</p>

                  {lastResult.participant && (
                    <div className="pt-3 mt-3 border-t border-current/10 grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                      <div>
                        <span className="opacity-60 block text-[10px] uppercase font-bold">Participante</span>
                        <span className="font-bold">{lastResult.participant.fullName}</span>
                      </div>

                      <div>
                        <span className="opacity-60 block text-[10px] uppercase font-bold">Documento / DNI</span>
                        <span className="font-mono font-bold">{lastResult.participant.documentNumber}</span>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Right: Live Aforo & Occupancy Gauge (1 col) */}
        <div className="space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Users className="w-5 h-5 text-[#3EC4AB]" />
                <h3 className="font-bold text-sm text-slate-900 dark:text-white">Aforo del Aula</h3>
              </div>
              <span className="text-[11px] font-semibold text-slate-400">
                {aforoData?.ubicacionesNombre || selectedSession?.location.name || 'General'}
              </span>
            </div>

            {loadingAforo ? (
              <div className="py-8 text-center text-xs text-slate-400 animate-pulse">Cargando aforo...</div>
            ) : aforoData ? (
              <div className="space-y-4">
                <div className="flex items-baseline justify-between">
                  <div className="flex items-baseline gap-1">
                    <span className="text-3xl font-black text-slate-900 dark:text-white">
                      {aforoData.aforoActual}
                    </span>
                    <span className="text-sm text-slate-400 font-bold">/ {aforoData.capacidadMaxima}</span>
                  </div>
                  <span className={`text-xs font-black px-2.5 py-1 rounded-full ${aforoColor.split(' ')[0]}/10 ${aforoColor.split(' ')[1]}`}>
                    {aforoData.porcentajeOcupacion}% Ocupado
                  </span>
                </div>

                {/* Progress bar */}
                <div className="w-full h-3 bg-slate-100 dark:bg-slate-800 rounded-full overflow-hidden p-0.5">
                  <div
                    className={`h-full rounded-full transition-all duration-500 ${aforoColor.split(' ')[0]}`}
                    style={{ width: `${Math.min(100, aforoData.porcentajeOcupacion)}%` }}
                  ></div>
                </div>

                {aforoData.aforoLleno && (
                  <div className="p-2.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-500 text-xs font-bold text-center">
                    ⚠️ AFORO MÁXIMO ALCANZADO EN ESTA SESIÓN
                  </div>
                )}
              </div>
            ) : (
              <div className="py-6 text-center text-xs text-slate-400">
                Selecciona una ponencia programada para monitorear el aforo en vivo.
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Camera Modal */}
      <CameraQrScannerModal
        isOpen={isCameraOpen}
        onClose={() => setIsCameraOpen(false)}
        onScan={handleCameraScan}
      />
    </div>
  );
};
