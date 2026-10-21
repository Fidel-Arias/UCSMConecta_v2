import React, { useState, useEffect } from 'react';
import { Users, RefreshCw, Clock, MapPin, IdCard, CheckCircle2 } from 'lucide-react';
import type { DataResponseAsistenciaRegistrada, DataResponseAforo } from '../types/attendanceTypes';
import { attendanceApi } from '../api/attendanceApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import { sessionsApi } from '../../sessions/api/sessionsApi';
import type { Congress } from '../../congresses/types/congressTypes';
import type { ConferenceDay, TimeBlock, Location } from '../../sessions/types/sessionTypes';

export const LiveOccupancyTab: React.FC = () => {
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState('');

  const [days, setDays] = useState<ConferenceDay[]>([]);
  const [selectedDayCode, setSelectedDayCode] = useState('');

  const [timeBlocks, setTimeBlocks] = useState<TimeBlock[]>([]);
  const [selectedTimeBlockId, setSelectedTimeBlockId] = useState<number | null>(null);

  const [locations, setLocations] = useState<Location[]>([]);
  const [selectedLocationCode, setSelectedLocationCode] = useState('');

  const [asistencias, setAsistencias] = useState<DataResponseAsistenciaRegistrada[]>([]);
  const [aforo, setAforo] = useState<DataResponseAforo | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    loadCongresses();
  }, []);

  useEffect(() => {
    if (selectedCongressCode) {
      loadDays(selectedCongressCode);
      loadLocations();
    }
  }, [selectedCongressCode]);

  useEffect(() => {
    if (selectedCongressCode && selectedDayCode) {
      loadTimeBlocks(selectedCongressCode, selectedDayCode);
    }
  }, [selectedCongressCode, selectedDayCode]);

  useEffect(() => {
    if (selectedTimeBlockId) {
      fetchData(selectedTimeBlockId, selectedLocationCode);
    }
  }, [selectedTimeBlockId, selectedLocationCode]);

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

  const loadDays = async (congressCode: string) => {
    try {
      const res = await sessionsApi.getConferenceDays(congressCode);
      setDays(res.content);
      if (res.content.length > 0) {
        setSelectedDayCode(res.content[0].code);
      }
    } catch (e) {
      console.error('Error cargando días:', e);
    }
  };

  const loadTimeBlocks = async (congressCode: string, dayCode: string) => {
    try {
      const res = await sessionsApi.getTimeBlocks(congressCode, dayCode);
      setTimeBlocks(res.content);
      if (res.content.length > 0 && res.content[0].id) {
        setSelectedTimeBlockId(res.content[0].id);
      }
    } catch (e) {
      console.error('Error cargando bloques:', e);
    }
  };

  const loadLocations = async () => {
    try {
      const res = await sessionsApi.getLocations(true);
      setLocations(res.content.filter((l) => l.isActive));
    } catch (e) {
      console.error('Error cargando ubicaciones:', e);
    }
  };

  const fetchData = async (bloqueId: number, locCode?: string) => {
    try {
      setIsLoading(true);
      const [listRes, aforoRes] = await Promise.all([
        attendanceApi.getAsistenciasPorBloque(bloqueId, locCode || undefined),
        attendanceApi.getAforoPorBloque(bloqueId, locCode || undefined),
      ]);
      setAsistencias(listRes);
      setAforo(aforoRes);
    } catch (e) {
      console.error('Error cargando datos de asistencias en vivo:', e);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Control Selector */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-5 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-xs font-extrabold text-slate-400 uppercase tracking-wider">
            Filtros de Bloque y Aula
          </h3>
          <button
            onClick={() => selectedTimeBlockId && fetchData(selectedTimeBlockId, selectedLocationCode)}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
          >
            <RefreshCw className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Congreso
            </label>
            <select
              value={selectedCongressCode}
              onChange={(e) => setSelectedCongressCode(e.target.value)}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {congresses.map((c) => (
                <option key={c.code} value={c.code}>
                  [{c.acronym}] {c.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Día del Congreso
            </label>
            <select
              value={selectedDayCode}
              onChange={(e) => setSelectedDayCode(e.target.value)}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {days.map((d) => (
                <option key={d.code} value={d.code}>
                  {d.dayName} ({d.date})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Bloque Horario
            </label>
            <select
              value={selectedTimeBlockId || ''}
              onChange={(e) => setSelectedTimeBlockId(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {timeBlocks.map((b) => (
                <option key={b.code} value={b.id}>
                  {b.startTime.substring(0, 5)} - {b.endTime.substring(0, 5)} hrs
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="text-[11px] font-semibold text-slate-700 dark:text-slate-300 block mb-1">
              Ubicación / Aula
            </label>
            <select
              value={selectedLocationCode}
              onChange={(e) => setSelectedLocationCode(e.target.value)}
              className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              <option value="">-- Todas las Aulas --</option>
              {locations.map((l) => (
                <option key={l.code} value={l.code}>
                  {l.name}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Aforo Metric Card */}
      {aforo && (
        <div className="p-6 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-sm flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="p-3 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Users className="w-6 h-6" />
            </div>
            <div>
              <h4 className="font-extrabold text-sm text-slate-900 dark:text-white">
                {aforo.ubicacionesNombre}
              </h4>
              <p className="text-xs text-slate-500">Monitoreo de ocupación en tiempo real</p>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <div className="text-right">
              <div className="text-2xl font-black text-slate-900 dark:text-white">
                {aforo.aforoActual} / {aforo.capacidadMaxima}
              </div>
              <span className="text-xs font-semibold text-slate-400">Asistencias Marcadas</span>
            </div>
            <div className="px-3 py-1.5 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB] font-black text-sm">
              {aforo.porcentajeOcupacion}%
            </div>
          </div>
        </div>
      )}

      {/* Asistencias Table */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl overflow-hidden shadow-xl">
        <div className="px-6 py-4 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between">
          <h4 className="text-xs font-extrabold text-slate-400 uppercase tracking-wider">
            Lista de Asistentes Marcados en este Bloque ({asistencias.length})
          </h4>
        </div>

        {isLoading ? (
          <div className="p-12 text-center text-xs text-slate-400 animate-pulse">
            Cargando asistencias en vivo...
          </div>
        ) : asistencias.length === 0 ? (
          <div className="p-12 text-center text-xs text-slate-400 italic">
            No se han registrado asistencias todavía en este bloque horario.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-800/40 text-[11px] font-bold text-slate-400 uppercase tracking-wider">
                  <th className="py-3.5 px-6">Participante</th>
                  <th className="py-3.5 px-6">DNI / Documento</th>
                  <th className="py-3.5 px-6">Hora de Marcación</th>
                  <th className="py-3.5 px-6 text-center">Estado</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 text-xs">
                {asistencias.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40">
                    <td className="py-3.5 px-6 font-bold text-slate-900 dark:text-white">
                      {item.nombreCompleto}
                    </td>
                    <td className="py-3.5 px-6 text-slate-600 dark:text-slate-300 font-mono">
                      {item.documentoNumber}
                    </td>
                    <td className="py-3.5 px-6 text-slate-500 font-mono">{item.horaAsistencia}</td>
                    <td className="py-3.5 px-6 text-center">
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-500/10 text-emerald-600 border border-emerald-500/20">
                        <CheckCircle2 className="w-3 h-3" /> {item.estado}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
