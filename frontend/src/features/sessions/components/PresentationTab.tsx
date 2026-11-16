import React, { useState, useEffect, useCallback } from 'react';
import { Presentation as PresentationIcon, Plus, UserCheck, Clock, MapPin, Loader2, AlertCircle, CheckCircle, X, Award, AlertTriangle, RefreshCw, Users } from 'lucide-react';
import { sessionsApi } from '../api/sessionsApi';
import { Presentation, Speaker, ConferenceDay, TimeBlock, Location, PresentationSpeaker, PresentationSession } from '../types/sessionTypes';

interface PresentationTabProps {
  selectedCongressCode: string;
}

export const PresentationTab: React.FC<PresentationTabProps> = ({ selectedCongressCode }) => {
  const [presentations, setPresentations] = useState<Presentation[]>([]);
  const [presentationSpeakers, setPresentationSpeakers] = useState<Record<string, PresentationSpeaker[]>>({});
  const [presentationSessions, setPresentationSessions] = useState<PresentationSession[]>([]);
  const [activeTab, setActiveTab] = useState<'presentations' | 'sessions'>('presentations');
  const [isLoading, setIsLoading] = useState(false);

  // Catalogs
  const [speakers, setSpeakers] = useState<Speaker[]>([]);
  const [days, setDays] = useState<ConferenceDay[]>([]);
  const [selectedDayCode, setSelectedDayCode] = useState<string>('');
  const [timeBlocks, setTimeBlocks] = useState<TimeBlock[]>([]);
  const [locations, setLocations] = useState<Location[]>([]);

  // Modales
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [isAssignModalOpen, setIsAssignModalOpen] = useState(false);
  const [isScheduleModalOpen, setIsScheduleModalOpen] = useState(false);
  const [selectedPresentation, setSelectedPresentation] = useState<Presentation | null>(null);

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  // Form Presentation
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');

  // Form Assign Speaker
  const [selectedSpeakerCode, setSelectedSpeakerCode] = useState('');

  // Form Schedule Session
  const [selectedTimeBlockCode, setSelectedTimeBlockCode] = useState('');
  const [selectedLocationCode, setSelectedLocationCode] = useState('');

  const fetchPresentations = useCallback(async () => {
    if (!selectedCongressCode) return;
    try {
      setIsLoading(true);
      const data = await sessionsApi.getPresentations(selectedCongressCode);
      setPresentations(data.content);

      // Cargar ponentes asignados a cada ponencia
      const spMap: Record<string, PresentationSpeaker[]> = {};
      await Promise.all(
        data.content.map(async (p) => {
          try {
            const list = await sessionsApi.getPresentationSpeakers(selectedCongressCode, p.code);
            spMap[p.code] = list;
          } catch {
            spMap[p.code] = [];
          }
        })
      );
      setPresentationSpeakers(spMap);

      // Cargar sesiones programadas
      try {
        const sessRes = await sessionsApi.getPresentationSessions(selectedCongressCode);
        setPresentationSessions(sessRes.content);
      } catch (e) {
        console.error('Error al cargar sesiones programadas:', e);
      }
    } catch (err) {
      console.error('Error al cargar ponencias:', err);
    } finally {
      setIsLoading(false);
    }
  }, [selectedCongressCode]);

  useEffect(() => {
    fetchPresentations();
  }, [fetchPresentations]);

  // Polling cada 5s para actualizar registros de participantes en tiempo real
  useEffect(() => {
    if (activeTab === 'sessions' && selectedCongressCode) {
      const interval = setInterval(() => {
        sessionsApi.getPresentationSessions(selectedCongressCode)
          .then((res) => setPresentationSessions(res.content))
          .catch((e) => console.error(e));
      }, 5000);
      return () => clearInterval(interval);
    }
  }, [activeTab, selectedCongressCode]);

  const handleToggleActiveSession = async (session: PresentationSession) => {
    try {
      await sessionsApi.updatePresentationSession(selectedCongressCode, session.code, {
        isActive: !session.isActive,
      });
      showToast(
        `Sesión de "${session.presentation.title}" ${!session.isActive ? 'activada' : 'desactivada'} correctamente.`
      );
      fetchPresentations();
    } catch (err) {
      showToast('No se pudo cambiar el estado de la sesión.');
    }
  };

  const loadCatalogs = async () => {
    if (!selectedCongressCode) return;
    try {
      // Filtrar ÚNICAMENTE ponentes activos para asignación
      const spRes = await sessionsApi.getSpeakers(undefined, true);
      const activeSpeakersOnly = spRes.content.filter((s) => s.isActive);
      setSpeakers(activeSpeakersOnly);

      const dRes = await sessionsApi.getConferenceDays(selectedCongressCode);
      // Solo días activos: el backend rechaza programar en un día inactivo
      setDays(dRes.content.filter((d) => d.isActive));

      const locRes = await sessionsApi.getLocations(true);
      const activeLocations = locRes.content.filter((loc) => loc.isActive);
      setLocations(activeLocations);
    } catch (err) {
      console.error('Error cargando catálogos:', err);
    }
  };

  useEffect(() => {
    // Al cambiar de día (o de congreso) el bloque elegido ya no corresponde
    setSelectedTimeBlockCode('');
    setTimeBlocks([]);
    if (selectedCongressCode && selectedDayCode) {
      sessionsApi.getTimeBlocks(selectedCongressCode, selectedDayCode).then((res) => {
        // Solo bloques activos: el backend rechaza programar en un bloque inactivo
        setTimeBlocks(res.content.filter((b) => b.isActive));
      });
    }
  }, [selectedCongressCode, selectedDayCode]);

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 4000);
  };

  const handleToggleActivePresentation = async (p: Presentation) => {
    try {
      await sessionsApi.updatePresentation(selectedCongressCode, p.code, {
        isActive: !p.isActive,
      });
      showToast(`Ponencia "${p.title}" ${!p.isActive ? 'activada' : 'desactivada'} correctamente.`);
      fetchPresentations();
    } catch (err) {
      showToast('No se pudo cambiar el estado de la ponencia.');
    }
  };

  const handleCreatePresentation = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!title.trim()) {
      setErrorMsg('El título de la ponencia es obligatorio.');
      return;
    }
    try {
      setIsSubmitting(true);
      await sessionsApi.createPresentation(selectedCongressCode, {
        title: title.trim(),
        description: description.trim() || undefined,
      });
      showToast(`Ponencia "${title}" creada exitosamente.`);
      setIsModalOpen(false);
      setTitle('');
      setDescription('');
      fetchPresentations();
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || 'Error al crear la ponencia.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleRemoveSpeaker = async (p: Presentation, speakerCode: string, speakerName: string) => {
    try {
      await sessionsApi.removeSpeakerFromPresentation(selectedCongressCode, p.code, speakerCode);
      showToast(`Se desvinculó a "${speakerName}" de la ponencia.`);
      fetchPresentations();
    } catch (err) {
      showToast('No se pudo desvincular al ponente.');
    }
  };

  const handleOpenAssignModal = (p: Presentation) => {
    setSelectedPresentation(p);
    setSelectedSpeakerCode('');
    loadCatalogs();
    setIsAssignModalOpen(true);
  };

  const handleAssignSpeaker = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!selectedPresentation || !selectedSpeakerCode) return;
    try {
      setIsSubmitting(true);
      const currentAssigned = presentationSpeakers[selectedPresentation.code] || [];

      // Si ya hay ponentes asignados y es un cambio por emergencia, removemos los anteriores
      for (const curr of currentAssigned) {
        if (curr.speakerCode !== selectedSpeakerCode) {
          try {
            await sessionsApi.removeSpeakerFromPresentation(
              selectedCongressCode,
              selectedPresentation.code,
              curr.speakerCode
            );
          } catch (e) {
            console.error('Error removiendo ponente previo:', e);
          }
        }
      }

      await sessionsApi.assignSpeakerToPresentation(
        selectedCongressCode,
        selectedPresentation.code,
        selectedSpeakerCode
      );
      showToast(
        currentAssigned.length > 0
          ? 'Ponente cambiado exitosamente por emergencia.'
          : 'Ponente asignado exitosamente a la ponencia.'
      );
      setIsAssignModalOpen(false);
      setSelectedSpeakerCode('');
      fetchPresentations();
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || 'Error al asignar ponente.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleOpenScheduleModal = (p: Presentation) => {
    setSelectedPresentation(p);
    loadCatalogs();
    setIsScheduleModalOpen(true);
  };

  const handleScheduleSession = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!selectedPresentation || !selectedTimeBlockCode || !selectedLocationCode) {
      setErrorMsg('Selecciona el bloque horario y la ubicación / aula.');
      return;
    }
    try {
      setIsSubmitting(true);
      await sessionsApi.createPresentationSession(selectedCongressCode, {
        presentationCode: selectedPresentation.code,
        timeBlockCode: selectedTimeBlockCode,
        locationCode: selectedLocationCode,
      });
      showToast('Ponencia programada en la agenda del congreso.');
      setIsScheduleModalOpen(false);
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || 'Error al programar sesión.');
    } finally {
      setIsSubmitting(false);
    }
  };

  if (!selectedCongressCode) {
    return (
      <div className="p-10 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 text-center space-y-2">
        <PresentationIcon className="w-10 h-10 text-amber-500 mx-auto" />
        <h4 className="font-bold text-sm text-slate-800 dark:text-slate-200">
          Selecciona un Congreso
        </h4>
        <p className="text-xs text-slate-400">
          Selecciona un congreso en el selector superior para ver y crear ponencias.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMsg}</span>
        </div>
      )}

      {/* Sub-Navegación entre Ponencias y Agenda de Sesiones Programadas */}
      <div className="flex items-center gap-2 p-1.5 bg-slate-100 dark:bg-slate-800/80 rounded-2xl w-fit border border-slate-200/60 dark:border-slate-700/60">
        <button
          onClick={() => setActiveTab('presentations')}
          className={`px-4 py-2 rounded-xl text-xs font-bold transition-all flex items-center gap-2 ${
            activeTab === 'presentations'
              ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-sm'
              : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <PresentationIcon className="w-4 h-4 text-[#3EC4AB]" />
          <span>Ponencias ({presentations.length})</span>
        </button>

        <button
          onClick={() => setActiveTab('sessions')}
          className={`px-4 py-2 rounded-xl text-xs font-bold transition-all flex items-center gap-2 ${
            activeTab === 'sessions'
              ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-sm'
              : 'text-slate-500 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <Clock className="w-4 h-4 text-[#3EC4AB]" />
          <span>Agenda Programada ({presentationSessions.length} sesiones)</span>
        </button>
      </div>

      {activeTab === 'presentations' ? (
        <>
          {/* Header local y acciones */}
          <div className="flex flex-col sm:flex-row items-center justify-between gap-3 p-4 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm">
            <div className="flex items-center gap-2">
              <PresentationIcon className="w-5 h-5 text-[#3EC4AB]" />
              <div>
                <h3 className="font-bold text-slate-900 dark:text-white text-sm">
                  Paso 3: Ponencias, Asignación de Ponente y Programación
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Crea los temas de las charlas, vincula expositores registrados (Paso 1) y asigna su aula/horario (Paso 2).
                </p>
              </div>
            </div>

            <button
              onClick={() => setIsModalOpen(true)}
              className="w-full sm:w-auto px-4 py-2 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-md flex items-center justify-center gap-2 transition-all shrink-0"
            >
              <Plus className="w-4 h-4" />
              <span>Nueva Ponencia</span>
            </button>
          </div>

          {/* Grid de Ponencias */}
          {isLoading ? (
            <div className="p-12 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 flex justify-center">
              <Loader2 className="w-8 h-8 text-[#3EC4AB] animate-spin" />
            </div>
          ) : presentations.length === 0 ? (
            <div className="p-10 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 text-center space-y-2">
              <PresentationIcon className="w-10 h-10 text-slate-400 mx-auto" />
              <h4 className="font-bold text-sm text-slate-800 dark:text-slate-200">No hay ponencias registradas</h4>
              <p className="text-xs text-slate-400">Crea una nueva ponencia para este congreso.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {presentations.map((p) => {
                const assignedList = presentationSpeakers[p.code] || [];
                const hasSpeaker = assignedList.length > 0;
                const schedSession = presentationSessions.find((s) => s.presentation?.code === p.code);

                return (
                  <div
                    key={p.code}
                    className="p-5 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm space-y-4 flex flex-col justify-between"
                  >
                    <div className="space-y-3">
                      <div className="flex items-start justify-between gap-3">
                        <div className="space-y-1">
                          <h4 className="font-bold text-base text-slate-900 dark:text-white leading-snug">{p.title}</h4>
                          <p className="text-xs text-slate-500 dark:text-slate-400 line-clamp-2">
                            {p.description || 'Sin descripción ingresada.'}
                          </p>
                        </div>

                        <div className="flex flex-col items-end gap-1.5 shrink-0">
                          {p.isActive ? (
                            <span className="text-[10px] px-2.5 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950 text-emerald-600 font-bold">
                              Activo
                            </span>
                          ) : (
                            <span className="text-[10px] px-2.5 py-0.5 rounded-full bg-slate-200 dark:bg-slate-700 text-slate-400 font-bold">
                              Inactivo
                            </span>
                          )}

                          <button
                            onClick={() => handleToggleActivePresentation(p)}
                            className={`text-[11px] font-semibold px-2 py-0.5 rounded-md transition-colors ${
                              p.isActive
                                ? 'text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-950/30'
                                : 'text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                            }`}
                          >
                            {p.isActive ? 'Desactivar' : 'Activar'}
                          </button>
                        </div>
                      </div>

                      {/* Info Sesión Programada Badge */}
                      {schedSession ? (
                        <div className="p-3 bg-teal-50/70 dark:bg-teal-950/40 rounded-xl border border-teal-200/60 dark:border-teal-800/60 text-xs space-y-1">
                          <div className="flex items-center justify-between font-bold text-teal-800 dark:text-teal-300 text-[11px]">
                            <span className="flex items-center gap-1.5">
                              <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" /> Programación de Sesión Registrada
                            </span>
                            <span className={`text-[10px] px-2 py-0.2 rounded-full font-bold ${schedSession.isActive ? 'bg-emerald-100 dark:bg-emerald-950 text-emerald-600' : 'bg-slate-200 text-slate-500'}`}>
                              {schedSession.isActive ? 'Sesión Activa' : 'Inactiva'}
                            </span>
                          </div>
                          <div className="flex items-center gap-2.5 text-[11px] text-slate-700 dark:text-slate-300 font-medium pt-0.5 flex-wrap">
                            <span className="bg-white dark:bg-slate-900 px-2 py-0.5 rounded-md border border-teal-100 dark:border-teal-900">
                              📅 {schedSession.timeBlock.date}
                            </span>
                            <span className="bg-white dark:bg-slate-900 px-2 py-0.5 rounded-md border border-teal-100 dark:border-teal-900">
                              🕒 {schedSession.timeBlock.startTime} - {schedSession.timeBlock.endTime}
                            </span>
                            <span className="bg-white dark:bg-slate-900 px-2 py-0.5 rounded-md border border-teal-100 dark:border-teal-900">
                              📍 {schedSession.location.name}
                            </span>
                          </div>
                        </div>
                      ) : (
                        <div className="p-2.5 bg-slate-50 dark:bg-slate-800/40 rounded-xl border border-dashed border-slate-200 dark:border-slate-800 text-[11px] text-slate-400 flex items-center justify-between">
                          <span className="flex items-center gap-1.5">
                            <Clock className="w-3.5 h-3.5 text-slate-400" /> Sin horario / aula programado todavía
                          </span>
                        </div>
                      )}

                      {/* Sección Ponente Asignado */}
                      <div className="p-3 bg-slate-50 dark:bg-slate-800/50 rounded-xl border border-slate-100 dark:border-slate-800 space-y-2">
                        <div className="flex items-center justify-between text-xs font-semibold text-slate-700 dark:text-slate-300">
                          <span className="flex items-center gap-1.5">
                            <UserCheck className="w-4 h-4 text-[#3EC4AB]" />
                            Ponente Asignado:
                          </span>
                          {hasSpeaker && (
                            <span className="text-[10px] text-amber-600 dark:text-amber-400 font-bold bg-amber-50 dark:bg-amber-950/50 px-2 py-0.5 rounded-md border border-amber-200/50 dark:border-amber-800/50 flex items-center gap-1">
                              <RefreshCw className="w-3 h-3" /> Cambio disponible
                            </span>
                          )}
                        </div>

                        {hasSpeaker ? (
                          <div className="space-y-1.5">
                            {assignedList.map((sp) => (
                              <div key={sp.speakerCode} className="flex items-center justify-between gap-2 p-2 bg-white dark:bg-slate-900 rounded-lg border border-slate-200/60 dark:border-slate-700/60">
                                <div className="flex items-center gap-2 min-w-0">
                                  <div className="w-7 h-7 rounded-lg bg-teal-50 dark:bg-teal-950 text-[#3EC4AB] flex items-center justify-center font-bold text-xs shrink-0 border border-teal-200/60 dark:border-teal-800/60">
                                    {sp.fullName[0]}
                                  </div>
                                  <div className="min-w-0">
                                    <div className="flex items-center gap-1.5 flex-wrap">
                                      <p className="text-xs font-bold text-slate-800 dark:text-slate-200 truncate">
                                        {sp.fullName}
                                      </p>
                                      {sp.academicDegree && (
                                        <span className="text-[9px] font-bold px-1.5 py-0.2 bg-teal-50 dark:bg-teal-950 text-[#3EC4AB] rounded border border-teal-200 dark:border-teal-800">
                                          {sp.academicDegree.degreeKey}
                                        </span>
                                      )}
                                    </div>
                                    {sp.academicDegree && (
                                      <p className="text-[10px] text-slate-400 truncate">{sp.academicDegree.description}</p>
                                    )}
                                  </div>
                                </div>

                                <button
                                  onClick={() => handleRemoveSpeaker(p, sp.speakerCode, sp.fullName)}
                                  title="Desvincular ponente"
                                  className="text-slate-400 hover:text-red-500 p-1 rounded-md hover:bg-red-50 dark:hover:bg-red-950/40 transition-colors"
                                >
                                  <X className="w-3.5 h-3.5" />
                                </button>
                              </div>
                            ))}
                          </div>
                        ) : (
                          <p className="text-xs text-slate-400 italic flex items-center gap-1">
                            <AlertTriangle className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                            Sin ponente asignado todavía.
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="pt-3 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
                      <button
                        onClick={() => handleOpenAssignModal(p)}
                        className="px-3 py-1.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 flex items-center gap-1.5"
                      >
                        <UserCheck className="w-3.5 h-3.5 text-[#3EC4AB]" />
                        <span>{hasSpeaker ? 'Cambiar Ponente (Emergencia)' : 'Asignar Ponente'}</span>
                      </button>

                      <button
                        onClick={() => handleOpenScheduleModal(p)}
                        disabled={!p.isActive}
                        title={p.isActive ? undefined : 'Activa la ponencia para programarla'}
                        className="px-3 py-1.5 rounded-xl bg-slate-900 dark:bg-slate-800 text-white text-xs font-semibold hover:bg-slate-800 flex items-center gap-1.5 disabled:opacity-40 disabled:cursor-not-allowed"
                      >
                        <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" />
                        <span>Programar Hora / Aula</span>
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </>
      ) : (
        /* Vista Completa de Sesiones Programadas (Agenda) */
        <div className="space-y-4">
          <div className="p-4 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="p-2 bg-teal-50 dark:bg-teal-950 rounded-xl text-[#3EC4AB]">
                <Clock className="w-5 h-5" />
              </div>
              <div>
                <h3 className="font-bold text-sm text-slate-900 dark:text-white flex items-center gap-2">
                  Agenda de Sesiones Programadas (Presentation Sessions)
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-teal-50 dark:bg-teal-950 text-[#3EC4AB] font-bold border border-teal-200 dark:border-teal-800 flex items-center gap-1">
                    <RefreshCw className="w-3 h-3 animate-spin" /> Tiempo Real
                  </span>
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Monitoreo en tiempo real del registro previo de estudiantes por cada ponencia y control de aforo del aula.
                </p>
              </div>
            </div>
            <span className="text-xs font-bold px-3 py-1 bg-teal-50 dark:bg-teal-950 text-[#3EC4AB] rounded-xl border border-teal-200 dark:border-teal-800">
              Total: {presentationSessions.length} sesiones
            </span>
          </div>

          {isLoading ? (
            <div className="p-12 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 flex justify-center">
              <Loader2 className="w-8 h-8 text-[#3EC4AB] animate-spin" />
            </div>
          ) : presentationSessions.length === 0 ? (
            <div className="p-10 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 text-center space-y-2">
              <Clock className="w-10 h-10 text-slate-400 mx-auto" />
              <h4 className="font-bold text-sm text-slate-800 dark:text-slate-200">No hay sesiones programadas</h4>
              <p className="text-xs text-slate-400 max-w-sm mx-auto">
                Asigna un bloque horario y un aula a las ponencias registradas en la pestaña "Ponencias".
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              {presentationSessions.map((sess) => {
                const assignedSp = presentationSpeakers[sess.presentation?.code] || [];
                const capacity = sess.location?.capacity || 0;
                const registeredCount = sess.registeredCount || 0;
                const percent = capacity > 0 ? Math.min(100, Math.round((registeredCount / capacity) * 100)) : 0;
                const isFull = capacity > 0 && registeredCount >= capacity;

                return (
                  <div
                    key={sess.code}
                    className="p-5 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm space-y-4 transition-all hover:border-slate-200 dark:hover:border-slate-700"
                  >
                    <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4 border-b border-slate-100 dark:border-slate-800 pb-3">
                      <div className="space-y-1.5 max-w-lg min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="px-2.5 py-0.5 bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-bold text-[11px] rounded-lg border border-slate-200/60 dark:border-slate-700">
                            📅 {sess.timeBlock.date}
                          </span>
                          <span className="px-2.5 py-0.5 bg-teal-50 dark:bg-teal-950/60 text-[#3EC4AB] font-bold text-[11px] rounded-lg border border-teal-200/60 dark:border-teal-800/60 flex items-center gap-1">
                            <Clock className="w-3 h-3" /> {sess.timeBlock.startTime} - {sess.timeBlock.endTime}
                          </span>
                          <span className="px-2.5 py-0.5 bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 font-bold text-[11px] rounded-lg border border-slate-200/60 dark:border-slate-700 flex items-center gap-1">
                            <MapPin className="w-3 h-3 text-[#3EC4AB]" /> {sess.location.name}
                            {capacity > 0 ? ` (${capacity} cap.)` : ''}
                          </span>
                        </div>

                        <h4 className="font-bold text-base text-slate-900 dark:text-white leading-snug">
                          {sess.presentation?.title || 'Ponencia sin título'}
                        </h4>

                        {/* Ponente asignado */}
                        <div className="flex items-center gap-2 text-xs text-slate-600 dark:text-slate-300 pt-0.5">
                          <UserCheck className="w-4 h-4 text-[#3EC4AB] shrink-0" />
                          <span className="font-semibold">Ponente:</span>
                          {assignedSp.length > 0 ? (
                            <div className="flex items-center gap-1.5 flex-wrap">
                              {assignedSp.map((sp) => (
                                <span key={sp.speakerCode} className="px-2 py-0.5 bg-slate-50 dark:bg-slate-800 rounded-md border text-[11px] font-medium">
                                  {sp.academicDegree ? `[${sp.academicDegree.degreeKey}] ` : ''}{sp.fullName}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <span className="text-amber-600 dark:text-amber-400 italic text-[11px]">Sin ponente asignado aún</span>
                          )}
                        </div>
                      </div>

                      <div className="flex items-center gap-3 shrink-0 self-end md:self-center">
                        {sess.isActive ? (
                          <span className="text-xs px-3 py-1 rounded-full bg-emerald-100 dark:bg-emerald-950 text-emerald-600 font-bold">
                            Sesión Activa
                          </span>
                        ) : (
                          <span className="text-xs px-3 py-1 rounded-full bg-slate-200 dark:bg-slate-700 text-slate-400 font-bold">
                            Sesión Inactiva
                          </span>
                        )}

                        <button
                          onClick={() => handleToggleActiveSession(sess)}
                          className={`text-xs font-semibold px-3 py-1.5 rounded-xl border transition-colors ${
                            sess.isActive
                              ? 'border-amber-200 text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-950/30'
                              : 'border-emerald-200 text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                          }`}
                        >
                          {sess.isActive ? 'Desactivar Sesión' : 'Activar Sesión'}
                        </button>
                      </div>
                    </div>

                    {/* Barra de Progreso y Control de Aforo de Estudiantes Registrados */}
                    <div className="p-3 bg-slate-50 dark:bg-slate-800/60 rounded-xl border border-slate-100 dark:border-slate-800 space-y-2">
                      <div className="flex items-center justify-between text-xs font-semibold">
                        <span className="flex items-center gap-1.5 text-slate-700 dark:text-slate-300">
                          <Users className="w-4 h-4 text-[#3EC4AB]" />
                          Participantes Inscritos Previos:
                        </span>
                        <span className={`font-bold ${isFull ? 'text-red-500' : percent >= 80 ? 'text-amber-500' : 'text-[#3EC4AB]'}`}>
                          {registeredCount} / {capacity > 0 ? `${capacity} cupos` : 'Ilimitado'} ({percent}%)
                        </span>
                      </div>

                      {capacity > 0 && (
                        <div className="w-full h-2.5 bg-slate-200 dark:bg-slate-700 rounded-full overflow-hidden">
                          <div
                            className={`h-full transition-all duration-500 rounded-full ${
                              isFull ? 'bg-red-500' : percent >= 80 ? 'bg-amber-500' : 'bg-[#3EC4AB]'
                            }`}
                            style={{ width: `${percent}%` }}
                          />
                        </div>
                      )}

                      <div className="flex items-center justify-between text-[11px] text-slate-500 dark:text-slate-400 pt-0.5">
                        <span>
                          {isFull ? (
                            <span className="text-red-500 font-bold flex items-center gap-1">
                              <AlertCircle className="w-3.5 h-3.5" /> Aforo Completo (Lleno)
                            </span>
                          ) : capacity > 0 ? (
                            <span>Quedan <strong>{capacity - registeredCount}</strong> vacantes disponibles</span>
                          ) : (
                            <span>Registro sin límite de aforo</span>
                          )}
                        </span>
                        <span className="text-[10px] text-teal-600 dark:text-teal-400 font-semibold flex items-center gap-1">
                          Monitoreo en tiempo real
                        </span>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* Modal Crear Ponencia */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-md bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100 dark:border-slate-800">
              <h3 className="font-bold text-sm text-slate-900 dark:text-white">Nueva Ponencia</h3>
              <button onClick={() => setIsModalOpen(false)} className="text-slate-400"><X className="w-4 h-4" /></button>
            </div>
            <form onSubmit={handleCreatePresentation} className="p-5 space-y-4">
              {errorMsg && <div className="p-2.5 bg-red-50 text-red-600 text-xs rounded-lg">{errorMsg}</div>}
              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Título <span className="text-red-500">*</span></label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Ej. Inteligencia Artificial en Medicina"
                  required
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-xs text-slate-900 dark:text-white dark:bg-slate-800"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Descripción</label>
                <textarea
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Resumen del contenido de la ponencia..."
                  rows={3}
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-xs text-slate-900 dark:text-white dark:bg-slate-800"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setIsModalOpen(false)} className="px-3 py-1.5 text-xs text-slate-500">Cancelar</button>
                <button type="submit" disabled={isSubmitting} className="px-4 py-1.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-xl">Crear Ponencia</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Asignar o Cambiar Ponente */}
      {isAssignModalOpen && selectedPresentation && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-sm bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100 dark:border-slate-800">
              <h3 className="font-bold text-sm text-slate-900 dark:text-white flex items-center gap-2">
                <UserCheck className="w-4 h-4 text-[#3EC4AB]" />
                {presentationSpeakers[selectedPresentation.code]?.length
                  ? 'Cambiar Ponente (Emergencia)'
                  : 'Asignar Ponente'}
              </h3>
              <button onClick={() => setIsAssignModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>
            <form onSubmit={handleAssignSpeaker} className="p-5 space-y-4">
              {errorMsg && <div className="p-2.5 bg-red-50 text-red-600 text-xs rounded-lg">{errorMsg}</div>}

              {presentationSpeakers[selectedPresentation.code]?.length > 0 && (
                <div className="p-2.5 bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 text-amber-800 dark:text-amber-300 text-xs rounded-xl space-y-1">
                  <p className="font-bold flex items-center gap-1">
                    <AlertTriangle className="w-3.5 h-3.5 text-amber-600" /> Ponente Actual:
                  </p>
                  <p className="text-[11px]">
                    {presentationSpeakers[selectedPresentation.code].map((sp) => sp.fullName).join(', ')}
                  </p>
                  <p className="text-[10px] text-amber-600 dark:text-amber-400 italic">
                    Al seleccionar un nuevo ponente, este reemplazará al ponente actual en esta ponencia.
                  </p>
                </div>
              )}

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                  Seleccionar Ponente Activo
                </label>
                <select
                  value={selectedSpeakerCode}
                  onChange={(e) => setSelectedSpeakerCode(e.target.value)}
                  required
                  className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                >
                  <option value="">-- Seleccionar nuevo ponente --</option>
                  {speakers.map((s) => (
                    <option key={s.code} value={s.code}>
                      {s.academicDegree ? `[${s.academicDegree.degreeKey}] ` : ''}
                      {s.fullName || `${s.names} ${s.paternalSurname}`}
                    </option>
                  ))}
                </select>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setIsAssignModalOpen(false)} className="px-3 py-1.5 text-xs text-slate-500">
                  Cancelar
                </button>
                <button type="submit" disabled={isSubmitting} className="px-4 py-1.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-xl shadow-md">
                  {presentationSpeakers[selectedPresentation.code]?.length ? 'Reemplazar Ponente' : 'Vincular Ponente'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Programar Hora / Aula */}
      {isScheduleModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-md bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100 dark:border-slate-800">
              <h3 className="font-bold text-sm text-slate-900 dark:text-white">Programar Sesión en Agenda</h3>
              <button onClick={() => setIsScheduleModalOpen(false)} className="text-slate-400"><X className="w-4 h-4" /></button>
            </div>
            <form onSubmit={handleScheduleSession} className="p-5 space-y-4">
              {errorMsg && <div className="p-2.5 bg-red-50 text-red-600 text-xs rounded-lg">{errorMsg}</div>}

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">1. Día del Congreso</label>
                <select
                  value={selectedDayCode}
                  onChange={(e) => setSelectedDayCode(e.target.value)}
                  required
                  className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                >
                  <option value="">-- Seleccionar Día --</option>
                  {days.map((d, idx) => (
                    <option key={d.code} value={d.code}>
                      Día {idx + 1} ({d.date})
                    </option>
                  ))}
                </select>
              </div>

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">2. Bloque Horario</label>
                <select
                  value={selectedTimeBlockCode}
                  onChange={(e) => setSelectedTimeBlockCode(e.target.value)}
                  required
                  className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                >
                  <option value="">
                    {selectedDayCode && timeBlocks.length === 0
                      ? '-- No hay bloques activos en este día --'
                      : '-- Seleccionar Bloque Horario --'}
                  </option>
                  {timeBlocks.map((b) => (
                    <option key={b.code} value={b.code}>
                      {b.startTime.substring(0, 5)} - {b.endTime.substring(0, 5)} hrs
                    </option>
                  ))}
                </select>
              </div>

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">3. Ubicación / Aula</label>
                <select
                  value={selectedLocationCode}
                  onChange={(e) => setSelectedLocationCode(e.target.value)}
                  required
                  className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                >
                  <option value="">-- Seleccionar Aula / Auditorio --</option>
                  {locations.map((loc) => (
                    <option key={loc.code} value={loc.code}>
                      {loc.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setIsScheduleModalOpen(false)} className="px-3 py-1.5 text-xs text-slate-500">Cancelar</button>
                <button type="submit" disabled={isSubmitting} className="px-4 py-1.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-xl">Confirmar Programación</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
