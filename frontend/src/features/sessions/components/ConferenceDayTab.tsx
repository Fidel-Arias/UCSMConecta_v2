import React, { useState, useEffect, useCallback } from 'react';
import { Calendar, Clock, Plus, Loader2, AlertCircle, CheckCircle, X } from 'lucide-react';
import { sessionsApi } from '../api/sessionsApi';
import { ConferenceDay, TimeBlock } from '../types/sessionTypes';

interface ConferenceDayTabProps {
  selectedCongressCode: string;
}

export const ConferenceDayTab: React.FC<ConferenceDayTabProps> = ({ selectedCongressCode }) => {
  const [days, setDays] = useState<ConferenceDay[]>([]);
  const [isLoadingDays, setIsLoadingDays] = useState(false);
  const [selectedDayCode, setSelectedDayCode] = useState<string | null>(null);

  const [timeBlocks, setTimeBlocks] = useState<TimeBlock[]>([]);
  const [isLoadingBlocks, setIsLoadingBlocks] = useState(false);

  // Modales
  const [isDayModalOpen, setIsDayModalOpen] = useState(false);
  const [isBlockModalOpen, setIsBlockModalOpen] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  // Form Day
  const [date, setDate] = useState('');

  // Form TimeBlock
  const [startTime, setStartTime] = useState('08:00');
  const [endTime, setEndTime] = useState('10:00');

  const fetchDays = useCallback(async () => {
    if (!selectedCongressCode) return;
    try {
      setIsLoadingDays(true);
      const data = await sessionsApi.getConferenceDays(selectedCongressCode);
      setDays(data.content);
      if (data.content.length > 0 && !selectedDayCode) {
        setSelectedDayCode(data.content[0].code);
      }
    } catch (err) {
      console.error('Error al cargar días del congreso:', err);
    } finally {
      setIsLoadingDays(false);
    }
  }, [selectedCongressCode]);

  const fetchBlocks = useCallback(async () => {
    if (!selectedCongressCode || !selectedDayCode) return;
    try {
      setIsLoadingBlocks(true);
      const data = await sessionsApi.getTimeBlocks(selectedCongressCode, selectedDayCode);
      setTimeBlocks(data.content);
    } catch (err) {
      console.error('Error al cargar bloques horarios:', err);
    } finally {
      setIsLoadingBlocks(false);
    }
  }, [selectedCongressCode, selectedDayCode]);

  useEffect(() => {
    fetchDays();
  }, [fetchDays]);

  useEffect(() => {
    fetchBlocks();
  }, [fetchBlocks]);

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 4000);
  };

  const handleCreateDay = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!date) {
      setErrorMsg('Selecciona una fecha válida.');
      return;
    }
    try {
      setIsSubmitting(true);
      await sessionsApi.createConferenceDay(selectedCongressCode, { date });
      showToast(`Día de conferencia (${date}) registrado correctamente.`);
      setIsDayModalOpen(false);
      setDate('');
      fetchDays();
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || 'Error al agregar el día.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleCreateBlock = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    if (!selectedDayCode) return;
    try {
      setIsSubmitting(true);
      await sessionsApi.createTimeBlock(selectedCongressCode, selectedDayCode, {
        startTime: startTime.length === 5 ? `${startTime}:00` : startTime,
        endTime: endTime.length === 5 ? `${endTime}:00` : endTime,
      });
      showToast(`Bloque horario (${startTime} - ${endTime}) creado correctamente.`);
      setIsBlockModalOpen(false);
      fetchBlocks();
    } catch (err: any) {
      setErrorMsg(err.response?.data?.message || 'Error al agregar el bloque horario.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleToggleActiveBlock = async (block: TimeBlock) => {
    if (!selectedDayCode) return;
    try {
      await sessionsApi.updateTimeBlock(selectedCongressCode, selectedDayCode, block.code, {
        isActive: !block.isActive,
      });
      showToast(`Bloque horario ${!block.isActive ? 'activado' : 'desactivado'} correctamente.`);
      fetchBlocks();
    } catch (err) {
      showToast('No se pudo cambiar el estado del bloque horario.');
    }
  };

  if (!selectedCongressCode) {
    return (
      <div className="p-10 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 text-center space-y-2">
        <Calendar className="w-10 h-10 text-amber-500 mx-auto" />
        <h4 className="font-bold text-sm text-slate-800 dark:text-slate-200">
          Por favor selecciona un Congreso primero
        </h4>
        <p className="text-xs text-slate-400">
          Selecciona un congreso en la barra superior para gestionar sus días de conferencia y bloques horarios.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMsg}</span>
        </div>
      )}

      {/* Días de Conferencia Header */}
      <div className="flex flex-col sm:flex-row items-center justify-between gap-3 p-4 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm">
        <div className="flex items-center gap-2">
          <Calendar className="w-5 h-5 text-[#3EC4AB]" />
          <div>
            <h3 className="font-bold text-slate-900 dark:text-white text-sm">
              Paso 2: Configurar Días y Bloques del Congreso
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Registra las fechas y bloques de hora en los que se llevarán a cabo las exposiciones.
            </p>
          </div>
        </div>

        <button
          onClick={() => setIsDayModalOpen(true)}
          className="px-4 py-2 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-md flex items-center gap-2 transition-all shrink-0"
        >
          <Plus className="w-4 h-4" />
          <span>Agregar Día de Conferencia</span>
        </button>
      </div>

      {/* Lista de Días */}
      {isLoadingDays ? (
        <div className="p-8 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 flex justify-center">
          <Loader2 className="w-6 h-6 text-[#3EC4AB] animate-spin" />
        </div>
      ) : days.length === 0 ? (
        <div className="p-8 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 text-center text-xs text-slate-400">
          No hay días registrados para este congreso. Haz clic en "Agregar Día de Conferencia".
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
          {/* Columna Izquierda: Pestañas de Días */}
          <div className="lg:col-span-1 space-y-2">
            <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider px-1">
              Días Registrados
            </span>
            <div className="space-y-1.5">
              {days.map((day, idx) => (
                <button
                  key={day.code}
                  onClick={() => setSelectedDayCode(day.code)}
                  className={`w-full text-left p-3 rounded-xl border text-xs font-semibold transition-all flex items-center justify-between ${
                    selectedDayCode === day.code
                      ? 'bg-[#3EC4AB] text-slate-950 border-transparent shadow-md'
                      : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-700 dark:text-slate-300 hover:bg-slate-50'
                  }`}
                >
                  <span className="flex items-center gap-2">
                    <Calendar className="w-4 h-4" />
                    Día {idx + 1}: {new Date(day.date + 'T00:00:00').toLocaleDateString('es-PE', { month: 'short', day: 'numeric' })}
                  </span>
                </button>
              ))}
            </div>
          </div>

          {/* Columna Derecha: Bloques Horarios del Día Seleccionado */}
          <div className="lg:col-span-3 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-5 space-y-4">
            <div className="flex items-center justify-between pb-3 border-b border-slate-100 dark:border-slate-800">
              <div className="flex items-center gap-2">
                <Clock className="w-4 h-4 text-[#3EC4AB]" />
                <h4 className="font-bold text-sm text-slate-900 dark:text-white">
                  Bloques Horarios del Día Seleccionado
                </h4>
              </div>
              <button
                onClick={() => setIsBlockModalOpen(true)}
                disabled={!selectedDayCode}
                className="px-3 py-1.5 bg-slate-100 dark:bg-slate-800 hover:bg-slate-200 text-slate-800 dark:text-slate-200 rounded-lg text-xs font-semibold flex items-center gap-1.5"
              >
                <Plus className="w-3.5 h-3.5" />
                <span>Nuevo Bloque Horario</span>
              </button>
            </div>

            {isLoadingBlocks ? (
              <div className="p-6 text-center text-xs text-slate-400 flex justify-center">
                <Loader2 className="w-5 h-5 animate-spin text-[#3EC4AB]" />
              </div>
            ) : timeBlocks.length === 0 ? (
              <div className="p-6 text-center text-xs text-slate-400">
                No hay bloques horarios creados para este día. Agrega uno (ej. 08:00 - 10:00 AM).
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {timeBlocks.map((block) => (
                  <div
                    key={block.code}
                    className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/50 border border-slate-200/60 dark:border-slate-700/60 flex items-center justify-between"
                  >
                    <div className="flex items-center gap-2.5">
                      <Clock className="w-4 h-4 text-[#3EC4AB]" />
                      <span className="font-mono font-bold text-xs text-slate-800 dark:text-slate-200">
                        {block.startTime.substring(0, 5)} - {block.endTime.substring(0, 5)} hrs
                      </span>
                    </div>

                    <div className="flex items-center gap-2">
                      {block.isActive ? (
                        <span className="text-[10px] px-2 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950 text-emerald-600 font-semibold">
                          Activo
                        </span>
                      ) : (
                        <span className="text-[10px] px-2 py-0.5 rounded-full bg-slate-200 dark:bg-slate-700 text-slate-400 font-semibold">
                          Inactivo
                        </span>
                      )}

                      <button
                        onClick={() => handleToggleActiveBlock(block)}
                        className={`text-[11px] font-semibold px-2 py-0.5 rounded-md transition-colors ${
                          block.isActive
                            ? 'text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-950/30'
                            : 'text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                        }`}
                      >
                        {block.isActive ? 'Desactivar' : 'Activar'}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Modal Agregar Día */}
      {isDayModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-sm bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100 dark:border-slate-800">
              <h3 className="font-bold text-sm text-slate-900 dark:text-white">Agregar Día de Conferencia</h3>
              <button onClick={() => setIsDayModalOpen(false)} className="text-slate-400"><X className="w-4 h-4" /></button>
            </div>
            <form onSubmit={handleCreateDay} className="p-5 space-y-4">
              {errorMsg && <div className="p-2.5 bg-red-50 text-red-600 text-xs rounded-lg">{errorMsg}</div>}
              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Fecha del Evento</label>
                <input
                  type="date"
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                  required
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 text-xs text-slate-900 dark:text-white dark:bg-slate-800"
                />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setIsDayModalOpen(false)} className="px-3 py-1.5 text-xs text-slate-500">Cancelar</button>
                <button type="submit" disabled={isSubmitting} className="px-4 py-1.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-xl">Guardar Día</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Agregar Bloque Horario */}
      {isBlockModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-sm bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100 dark:border-slate-800">
              <h3 className="font-bold text-sm text-slate-900 dark:text-white">Nuevo Bloque Horario</h3>
              <button onClick={() => setIsBlockModalOpen(false)} className="text-slate-400"><X className="w-4 h-4" /></button>
            </div>
            <form onSubmit={handleCreateBlock} className="p-5 space-y-4">
              {errorMsg && <div className="p-2.5 bg-red-50 text-red-600 text-xs rounded-lg">{errorMsg}</div>}
              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1">
                  <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Hora Inicio</label>
                  <input
                    type="time"
                    value={startTime}
                    onChange={(e) => setStartTime(e.target.value)}
                    required
                    className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                  />
                </div>
                <div className="space-y-1">
                  <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Hora Fin</label>
                  <input
                    type="time"
                    value={endTime}
                    onChange={(e) => setEndTime(e.target.value)}
                    required
                    className="w-full px-3 py-2 rounded-xl border text-xs dark:bg-slate-800 dark:text-white"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button type="button" onClick={() => setIsBlockModalOpen(false)} className="px-3 py-1.5 text-xs text-slate-500">Cancelar</button>
                <button type="submit" disabled={isSubmitting} className="px-4 py-1.5 bg-[#3EC4AB] text-slate-950 text-xs font-bold rounded-xl">Guardar Bloque</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
