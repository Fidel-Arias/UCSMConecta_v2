import React, { useCallback, useEffect, useState } from 'react';
import { Search, RefreshCw, Trash2, Loader2, CheckCircle2, AlertCircle, ChevronLeft, ChevronRight, Vote, ShieldAlert, X } from 'lucide-react';
import { attendanceApi } from '../api/attendanceApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import type { Congress } from '../../congresses/types/congressTypes';
import type { AdminAttendance } from '../types/attendanceTypes';
import { useAuthStore } from '../../../store/useAuthStore';
import { DeleteAttendanceModal } from './DeleteAttendanceModal';

const PAGE_SIZE = 20;

const formatTime = (iso: string) =>
  new Date(iso).toLocaleString('es-PE', { timeZone: 'America/Lima', day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit' });

const errorMessage = (err: any, fallback: string): string => {
  const data = err?.response?.data;
  if (err?.response?.status === 403) return 'No tienes permiso para esta acción. Solo los administradores pueden eliminar asistencias.';
  return data?.validationErrors ? Object.values<string>(data.validationErrors).join(' ') : data?.message || fallback;
};

/**
 * Gestión de asistencias: buscar por DNI/nombre o por día y, si eres administrador, eliminar una asistencia.
 * Eliminar es definitivo; el servidor lo registra en la auditoría con tu usuario, tu IP pública y el motivo.
 */
export const AttendanceManagementTab: React.FC = () => {
  const user = useAuthStore((s) => s.user);
  const canDelete = user?.role === 'SUPER_ADMIN' || user?.role === 'ADMIN';

  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [congressCode, setCongressCode] = useState('');
  const [text, setText] = useState('');
  const [query, setQuery] = useState('');
  const [date, setDate] = useState('');
  const [status, setStatus] = useState<'PRESENT' | 'CANCELLED' | ''>('PRESENT');
  const [page, setPage] = useState(0);

  const [rows, setRows] = useState<AdminAttendance[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [toDelete, setToDelete] = useState<AdminAttendance | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [toast, setToast] = useState<{ text: string; isError?: boolean } | null>(null);

  const showToast = (message: string, isError = false) => {
    setToast({ text: message, isError });
    setTimeout(() => setToast(null), 6000);
  };

  useEffect(() => {
    congressesApi
      .getAllCongresses()
      .then((list) => {
        const active = list.filter((c) => c.isActive);
        setCongresses(active);
        if (active[0]) setCongressCode(active[0].code);
      })
      .catch(() => setLoadError('No se pudieron cargar los congresos.'));
  }, []);

  // El texto se aplica 400 ms después de dejar de escribir
  useEffect(() => {
    const t = setTimeout(() => {
      setQuery(text.trim());
      setPage(0);
    }, 400);
    return () => clearTimeout(t);
  }, [text]);

  const load = useCallback(async () => {
    if (!congressCode) return;
    setIsLoading(true);
    setLoadError(null);
    try {
      const res = await attendanceApi.searchAttendances(congressCode, { q: query, date, status, page, size: PAGE_SIZE });
      setRows(res.content);
      setTotalElements(res.totalElements);
      setTotalPages(res.totalPages);
    } catch (err) {
      setLoadError(errorMessage(err, 'No se pudieron cargar las asistencias.'));
    } finally {
      setIsLoading(false);
    }
  }, [congressCode, query, date, status, page]);

  useEffect(() => {
    load();
  }, [load]);

  const confirmDelete = async (reason: string) => {
    if (!toDelete) return;
    setIsDeleting(true);
    setDeleteError(null);
    try {
      const res = await attendanceApi.deleteAttendance(congressCode, toDelete.code, reason);
      setToDelete(null);
      showToast(
        `Asistencia eliminada${res.deletedVote ? ' junto con su voto' : ''}. Registro de auditoría #${res.auditId ?? '—'}.`
      );
      // si era la única fila de la última página, se vuelve a la anterior
      if (rows.length === 1 && page > 0) setPage(page - 1);
      else await load();
    } catch (err) {
      setDeleteError(errorMessage(err, 'No se pudo eliminar la asistencia. No se borró nada.'));
    } finally {
      setIsDeleting(false);
    }
  };

  return (
    <div className="space-y-5">
      {!canDelete && (
        <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-200 dark:border-slate-800 flex items-start gap-3 text-xs text-slate-600 dark:text-slate-300">
          <ShieldAlert className="w-4 h-4 shrink-0 mt-0.5 text-slate-400" />
          <span className="font-medium">Puedes consultar las asistencias; solo los administradores pueden eliminarlas.</span>
        </div>
      )}

      {/* Filtros */}
      <div className="flex flex-col lg:flex-row gap-3 lg:items-center">
        <div className="relative flex-1 min-w-0">
          <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
          <input
            type="text"
            value={text}
            onChange={(e) => setText(e.target.value)}
            placeholder="Buscar por DNI o nombre..."
            aria-label="Buscar por DNI o nombre"
            className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {congresses.length > 1 && (
          <select
            value={congressCode}
            onChange={(e) => {
              setCongressCode(e.target.value);
              setPage(0);
            }}
            aria-label="Congreso"
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          >
            {congresses.map((c) => (
              <option key={c.code} value={c.code}>
                {c.name}
              </option>
            ))}
          </select>
        )}

        <div className="flex items-center gap-1.5">
          <input
            type="date"
            value={date}
            onChange={(e) => {
              setDate(e.target.value);
              setPage(0);
            }}
            aria-label="Día"
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
          {date && (
            <button onClick={() => setDate('')} aria-label="Quitar el filtro de día" className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 dark:hover:bg-slate-800">
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as 'PRESENT' | 'CANCELLED' | '');
            setPage(0);
          }}
          aria-label="Estado"
          className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
        >
          <option value="PRESENT">Presentes</option>
          <option value="CANCELLED">Canceladas</option>
          <option value="">Todas</option>
        </select>

        <button
          onClick={load}
          title="Actualizar"
          aria-label="Actualizar"
          className="p-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
        >
          <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
        </button>
      </div>

      {loadError && (
        <div role="alert" className="p-3.5 rounded-2xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 flex items-start gap-3 text-xs text-rose-700 dark:text-rose-300">
          <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
          <span className="font-medium">{loadError}</span>
        </div>
      )}

      {/* Tabla */}
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="bg-slate-50 dark:bg-slate-800/60 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                <th className="px-4 py-3">Participante</th>
                <th className="px-3 py-3">Ponencia</th>
                <th className="px-3 py-3">Día / Hora</th>
                <th className="px-3 py-3">Marcada</th>
                <th className="px-3 py-3">Estado</th>
                {canDelete && <th className="px-4 py-3 text-right">Acción</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800" data-testid="attendance-rows">
              {isLoading && rows.length === 0 && (
                <tr>
                  <td colSpan={canDelete ? 6 : 5} className="px-4 py-10 text-center text-slate-400">
                    <Loader2 className="w-5 h-5 animate-spin inline mr-2" />
                    Cargando asistencias...
                  </td>
                </tr>
              )}
              {!isLoading && rows.length === 0 && !loadError && (
                <tr>
                  <td colSpan={canDelete ? 6 : 5} className="px-4 py-10 text-center text-slate-400">
                    No hay asistencias con esos filtros.
                  </td>
                </tr>
              )}
              {rows.map((a) => {
                const { participant, session } = a.registration;
                return (
                  <tr key={a.code} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition-colors">
                    <td className="px-4 py-3">
                      <div className="font-bold text-slate-800 dark:text-slate-100">{participant.fullName}</div>
                      <div className="font-mono text-[11px] text-slate-400">DNI {participant.documentNumber}</div>
                    </td>
                    <td className="px-3 py-3 max-w-[260px]">
                      <div className="font-semibold text-slate-700 dark:text-slate-200 leading-snug">{session.presentation.title}</div>
                      <div className="text-[11px] text-slate-400">{session.location.name}</div>
                    </td>
                    <td className="px-3 py-3 whitespace-nowrap text-slate-600 dark:text-slate-300">
                      <div>{session.timeBlock.date}</div>
                      <div className="text-[11px] text-slate-400">
                        {session.timeBlock.startTime.slice(0, 5)}–{session.timeBlock.endTime.slice(0, 5)}
                      </div>
                    </td>
                    <td className="px-3 py-3 whitespace-nowrap font-mono text-[11px] text-slate-500">{formatTime(a.attendedAt)}</td>
                    <td className="px-3 py-3 whitespace-nowrap">
                      <span
                        className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-black uppercase tracking-wider border ${
                          a.status === 'PRESENT'
                            ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/30'
                            : 'bg-slate-500/10 text-slate-500 border-slate-500/30'
                        }`}
                      >
                        {a.status === 'PRESENT' && <CheckCircle2 className="w-3 h-3" />}
                        {a.status === 'PRESENT' ? 'Presente' : 'Cancelada'}
                      </span>
                      {a.hasVote && (
                        <span title="Tiene un voto" className="ml-1.5 inline-flex align-middle text-amber-500">
                          <Vote className="w-3.5 h-3.5" />
                        </span>
                      )}
                    </td>
                    {canDelete && (
                      <td className="px-4 py-3 text-right">
                        <button
                          onClick={() => {
                            setDeleteError(null);
                            setToDelete(a);
                          }}
                          className="px-3 py-1.5 rounded-xl text-[11px] font-bold text-rose-600 hover:bg-rose-500/10 border border-rose-500/20 transition-colors inline-flex items-center gap-1.5"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                          <span>Eliminar</span>
                        </button>
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="px-5 py-3.5 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
            <span>
              Página <strong className="text-slate-800 dark:text-slate-200">{page + 1}</strong> de{' '}
              <strong className="text-slate-800 dark:text-slate-200">{totalPages}</strong> ({totalElements} asistencias)
            </span>
            <div className="flex items-center gap-2">
              <button
                onClick={() => setPage(page - 1)}
                disabled={page === 0 || isLoading}
                aria-label="Página anterior"
                className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                onClick={() => setPage(page + 1)}
                disabled={page + 1 >= totalPages || isLoading}
                aria-label="Página siguiente"
                className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        )}
        {totalPages <= 1 && rows.length > 0 && (
          <div className="px-5 py-3 border-t border-slate-200 dark:border-slate-800 text-xs text-slate-500">{totalElements} asistencia(s)</div>
        )}
      </div>

      <DeleteAttendanceModal
        attendance={toDelete}
        isDeleting={isDeleting}
        error={deleteError}
        onClose={() => setToDelete(null)}
        onConfirm={confirmDelete}
      />

      {toast && (
        <div
          role="status"
          className={`fixed bottom-6 right-6 z-[60] max-w-sm px-4 py-3 rounded-2xl text-xs font-bold shadow-xl ${
            toast.isError ? 'bg-rose-600 text-white' : 'bg-slate-900 text-white dark:bg-white dark:text-slate-900'
          }`}
        >
          {toast.text}
        </div>
      )}
    </div>
  );
};
