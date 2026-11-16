import React, { useMemo, useState } from 'react';
import { FileSpreadsheet, RefreshCw, Search, Users, UserCheck, UserX, ListChecks } from 'lucide-react';
import type { ParticipantAttendance, ParticipantAttendanceReportResponse, ParticipantStatus } from '../types/reportTypes';

interface Props {
  report: ParticipantAttendanceReportResponse | null;
  isLoading: boolean;
  isExporting: boolean;
  searchTerm: string;
  onSearchChange: (value: string) => void;
  status: string;
  onStatusChange: (value: string) => void;
  onRefresh: () => void;
  onExport: () => void;
}

const STATUS_LABEL: Record<ParticipantStatus, string> = {
  REGISTERED: 'INSCRITO',
  OBSERVED: 'OBSERVADO',
  SUSPENDED: 'SUSPENDIDO',
  CANCELLED: 'CANCELADO',
  COMPLETED: 'COMPLETADO',
};

const STATUS_STYLE: Record<ParticipantStatus, string> = {
  REGISTERED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300',
  OBSERVED: 'bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300',
  SUSPENDED: 'bg-rose-50 text-rose-700 dark:bg-rose-950/40 dark:text-rose-300',
  CANCELLED: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  COMPLETED: 'bg-blue-50 text-blue-700 dark:bg-blue-950/40 dark:text-blue-300',
};

type SortMode = 'attended' | 'name';

const formatDate = (iso?: string | null) =>
  iso ? new Date(iso).toLocaleString('es-PE', { timeZone: 'America/Lima', dateStyle: 'short', timeStyle: 'short' }) : '—';

const formatDay = (iso: string) => new Date(`${iso}T00:00:00`).toLocaleDateString('es-PE', { day: '2-digit', month: '2-digit' });

export const ParticipantAttendancePanel: React.FC<Props> = ({
  report, isLoading, isExporting, searchTerm, onSearchChange, status, onStatusChange, onRefresh, onExport,
}) => {
  const [sortMode, setSortMode] = useState<SortMode>('attended');

  const rows: ParticipantAttendance[] = useMemo(() => {
    if (!report) return [];
    const term = searchTerm.trim().toLowerCase();
    const filtered = term
      ? report.participants.filter(
          (p) =>
            p.documentNumber.toLowerCase().startsWith(term) ||
            p.fullName.toLowerCase().includes(term) ||
            (p.email ?? '').toLowerCase().includes(term)
        )
      : [...report.participants];
    if (sortMode === 'attended') filtered.sort((a, b) => b.attended - a.attended || a.fullName.localeCompare(b.fullName));
    return filtered;
  }, [report, searchTerm, sortMode]);

  const total = report?.total;
  const kpi = 'bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm';
  const label = 'text-[11px] font-bold uppercase tracking-wider text-slate-400';
  const value = 'text-2xl font-black text-slate-900 dark:text-white mt-1';

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className={kpi}>
          <span className={label}>Participantes</span>
          <h3 className={value} data-testid="pa-participants">{total?.participants ?? 0}</h3>
          <p className="text-[10px] text-slate-400 mt-2 flex items-center gap-1"><Users className="w-3 h-3" /> Según el filtro de estado</p>
        </div>
        <div className={kpi}>
          <span className={label}>Con asistencia</span>
          <h3 className={value}>{total?.withAttendance ?? 0}</h3>
          <p className="text-[10px] text-slate-400 mt-2 flex items-center gap-1"><UserCheck className="w-3 h-3" /> Al menos una asistencia</p>
        </div>
        <div className={kpi}>
          <span className={label}>Sin asistencia</span>
          <h3 className={value}>{total?.withoutAttendance ?? 0}</h3>
          <p className="text-[10px] text-slate-400 mt-2 flex items-center gap-1"><UserX className="w-3 h-3" /> Inscritos que nunca asistieron</p>
        </div>
        <div className={kpi}>
          <span className={label}>Total de asistencias</span>
          <h3 className={value} data-testid="pa-total">{total?.totalAttendances ?? 0}</h3>
          <p className="text-[10px] text-slate-400 mt-2 flex items-center gap-1"><ListChecks className="w-3 h-3" /> Solo asistencias válidas</p>
        </div>
      </div>

      {total && (
        <div className="flex flex-wrap gap-2 text-[11px] font-bold">
          {(Object.keys(STATUS_LABEL) as ParticipantStatus[]).map((s) => (
            <span key={s} className={`px-3 py-1 rounded-full ${STATUS_STYLE[s]}`}>
              {STATUS_LABEL[s]}: {total.participantsByStatus[s] ?? 0}
            </span>
          ))}
        </div>
      )}

      <div className="flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="flex flex-1 flex-wrap items-center gap-3 w-full sm:w-auto">
          <div className="relative flex-1 min-w-[200px] max-w-md">
            <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
            <input
              type="text"
              aria-label="Buscar participante"
              value={searchTerm}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder="Buscar por DNI, nombre o correo..."
              className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            />
          </div>
          <select
            aria-label="Estado del participante"
            value={status}
            onChange={(e) => onStatusChange(e.target.value)}
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          >
            <option value="">Todos los estados</option>
            {(Object.keys(STATUS_LABEL) as ParticipantStatus[]).map((s) => (
              <option key={s} value={s}>{STATUS_LABEL[s]}</option>
            ))}
          </select>
          <select
            aria-label="Orden"
            value={sortMode}
            onChange={(e) => setSortMode(e.target.value as SortMode)}
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          >
            <option value="attended">Orden: más asistencias</option>
            <option value="name">Orden: apellidos</option>
          </select>
          <button
            onClick={onRefresh}
            className="p-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
            title="Actualizar datos"
          >
            <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
          </button>
        </div>
        <button
          onClick={onExport}
          disabled={isExporting || isLoading}
          className="w-full sm:w-auto px-5 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-2xl transition-all shadow-md shadow-emerald-600/20 flex items-center justify-center gap-2 disabled:opacity-50 shrink-0"
        >
          {isExporting ? (
            <><RefreshCw className="w-4 h-4 animate-spin" /><span>Generando Excel...</span></>
          ) : (
            <><FileSpreadsheet className="w-4 h-4" /><span>Descargar Excel</span></>
          )}
        </button>
      </div>

      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="text-[11px] uppercase tracking-wider text-slate-400 border-b border-slate-100 dark:border-slate-800">
              <th className="px-4 py-3">DNI</th>
              <th className="px-4 py-3">Participante</th>
              <th className="px-4 py-3">Estado</th>
              <th className="px-4 py-3 text-right">Inscripciones</th>
              <th className="px-4 py-3 text-right">Total asistencias</th>
              {report?.days.map((d) => (
                <th key={d} className="px-4 py-3 text-right">{formatDay(d)}</th>
              ))}
              <th className="px-4 py-3">Última asistencia</th>
            </tr>
          </thead>
          <tbody data-testid="pa-rows">
            {rows.map((p) => (
              <tr key={p.documentNumber} className="border-b border-slate-50 dark:border-slate-800/60 hover:bg-slate-50 dark:hover:bg-slate-800/40">
                <td className="px-4 py-3 font-mono">{p.documentNumber}</td>
                <td className="px-4 py-3">
                  <div className="font-semibold text-slate-800 dark:text-slate-100">{p.fullName}</div>
                  <div className="text-[11px] text-slate-400">{p.participantType} · {p.professionalSchool}</div>
                </td>
                <td className="px-4 py-3">
                  <span className={`px-2.5 py-1 rounded-full text-[10px] font-bold ${STATUS_STYLE[p.status]}`}>{STATUS_LABEL[p.status]}</span>
                </td>
                <td className="px-4 py-3 text-right font-mono">{p.registrations}</td>
                <td className="px-4 py-3 text-right font-mono font-black text-slate-900 dark:text-white">{p.attended}</td>
                {p.attendedByDay.map((n, i) => (
                  <td key={i} className="px-4 py-3 text-right font-mono text-slate-500">{n}</td>
                ))}
                <td className="px-4 py-3 text-slate-500">{formatDate(p.lastAttendanceAt)}</td>
              </tr>
            ))}
            {!isLoading && rows.length === 0 && (
              <tr><td colSpan={6 + (report?.days.length ?? 0)} className="px-4 py-10 text-center text-slate-400">No hay participantes para mostrar.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};
