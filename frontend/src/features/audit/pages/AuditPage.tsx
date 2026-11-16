import React, { useState, useEffect, useCallback } from 'react';
import { 
  ShieldCheck, 
  History, 
  Search, 
  Filter, 
  RefreshCw, 
  ChevronLeft, 
  ChevronRight, 
  FileSpreadsheet, 
  UserCheck, 
  MapPin, 
  Eye, 
  Cpu, 
  Calendar,
  AlertCircle
} from 'lucide-react';
import { auditApi } from '../api/auditApi';
import { AuditLogResponse } from '../types/auditTypes';
import { AuditDetailModal } from '../components/AuditDetailModal';

export const AuditPage: React.FC = () => {
  const [logs, setLogs] = useState<AuditLogResponse[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  // Pagination
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  // Filters
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedAction, setSelectedAction] = useState('');
  const [selectedEntity, setSelectedEntity] = useState('');

  // Selected Log for Modal
  const [selectedLog, setSelectedLog] = useState<AuditLogResponse | null>(null);

  const fetchLogs = useCallback(async () => {
    try {
      setIsLoading(true);
      const res = await auditApi.getAuditLogs({
        search: searchTerm.trim() || undefined,
        action: selectedAction || undefined,
        entityType: selectedEntity || undefined,
        page,
        size: 15,
      });

      setLogs(res.content);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (e) {
      console.error('Error cargando registros de auditoría:', e);
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm, selectedAction, selectedEntity, page]);

  useEffect(() => {
    fetchLogs();
  }, [fetchLogs]);

  const formatDate = (isoStr: string) => {
    return new Date(isoStr).toLocaleString('es-PE', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });
  };

  const getActionBadgeColor = (action: string) => {
    if (action.includes('IMPORT')) {
      return 'bg-[#3EC4AB]/10 text-[#3EC4AB] border-[#3EC4AB]/30';
    }
    if (action.includes('ADMIN') || action.includes('ROLE')) {
      return 'bg-purple-500/10 text-purple-600 dark:text-purple-400 border-purple-500/30';
    }
    if (action.includes('CREATE') || action.includes('REGISTER')) {
      return 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/30';
    }
    if (action.includes('DELETE') || action.includes('CANCEL')) {
      return 'bg-rose-500/10 text-rose-500 border-rose-500/30';
    }
    return 'bg-blue-500/10 text-blue-600 dark:text-blue-400 border-blue-500/30';
  };

  const parseSummary = (jsonStr: string | null) => {
    if (!jsonStr) return '—';
    try {
      const parsed = JSON.parse(jsonStr);
      if (parsed.details) return parsed.details;
      if (parsed.reason) return `Motivo: ${parsed.reason}`;
      return JSON.stringify(parsed);
    } catch (e) {
      return jsonStr;
    }
  };

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2 text-xs font-bold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <ShieldCheck className="w-4 h-4" />
            <span>Seguridad & Trazabilidad Institucional</span>
          </div>
          <h1 className="text-2xl font-black text-slate-900 dark:text-white tracking-tight">
            Registros de Auditoría
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Historial inmutable de eventos, operaciones críticas, importaciones masivas y cambios del sistema.
          </p>
        </div>

        <button
          onClick={fetchLogs}
          className="px-4 py-2.5 bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-slate-700 dark:text-slate-200 font-bold text-xs rounded-2xl transition-all border border-slate-200 dark:border-slate-700 flex items-center gap-2 shrink-0"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isLoading ? 'animate-spin' : ''}`} />
          <span>Actualizar Historial</span>
        </button>
      </div>

      {/* Metric Cards Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-bold uppercase tracking-wider block">Total Auditados</span>
            <div className="text-2xl font-black text-slate-900 dark:text-white mt-1">
              {totalElements}
            </div>
          </div>
          <div className="p-3 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
            <History className="w-5 h-5 text-[#3EC4AB]" />
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-bold uppercase tracking-wider block">Importaciones</span>
            <div className="text-2xl font-black text-emerald-600 dark:text-emerald-400 mt-1">
              {logs.filter((l) => l.action.includes('IMPORT')).length}
            </div>
          </div>
          <div className="p-3 rounded-2xl bg-emerald-500/10 text-emerald-500">
            <FileSpreadsheet className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-bold uppercase tracking-wider block">Gestión Roles</span>
            <div className="text-2xl font-black text-purple-600 dark:text-purple-400 mt-1">
              {logs.filter((l) => l.action.includes('ADMIN') || l.action.includes('ROLE')).length}
            </div>
          </div>
          <div className="p-3 rounded-2xl bg-purple-500/10 text-purple-500">
            <UserCheck className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-bold uppercase tracking-wider block">Infraestructura</span>
            <div className="text-2xl font-black text-blue-500 mt-1">
              {logs.filter((l) => l.entityType.includes('Location') || l.entityType.includes('Congress')).length}
            </div>
          </div>
          <div className="p-3 rounded-2xl bg-blue-500/10 text-blue-500">
            <MapPin className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Filters Bar */}
      <div className="p-4 rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex flex-col md:flex-row items-center justify-between gap-3 shadow-sm">
        {/* Search Input */}
        <div className="relative w-full md:w-80">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => {
              setSearchTerm(e.target.value);
              setPage(0);
            }}
            placeholder="Buscar por acción, entidad o detalle..."
            className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {/* Action & Entity Filters */}
        <div className="flex flex-col sm:flex-row items-center gap-3 w-full md:w-auto">
          <div className="relative w-full sm:w-48">
            <Filter className="absolute left-3.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
            <select
              value={selectedAction}
              onChange={(e) => {
                setSelectedAction(e.target.value);
                setPage(0);
              }}
              className="w-full pl-9 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              <option value="">-- Todas las Acciones --</option>
              <option value="PARTICIPANT_BULK_IMPORT">PARTICIPANT_BULK_IMPORT</option>
              <option value="LOCATION_CREATE">LOCATION_CREATE</option>
              <option value="LOCATION_UPDATE">LOCATION_UPDATE</option>
              <option value="ADMIN_ROLE_ASSIGNED">ADMIN_ROLE_ASSIGNED</option>
              <option value="ATTENDANCE_RECORD">ATTENDANCE_RECORD</option>
              <option value="ATTENDANCE_DELETED">ATTENDANCE_DELETED</option>
            </select>
          </div>

          <div className="relative w-full sm:w-48">
            <Cpu className="absolute left-3.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
            <select
              value={selectedEntity}
              onChange={(e) => {
                setSelectedEntity(e.target.value);
                setPage(0);
              }}
              className="w-full pl-9 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              <option value="">-- Todas las Entidades --</option>
              <option value="ParticipantCongress">ParticipantCongress</option>
              <option value="Location">Location</option>
              <option value="Attendance">Attendance</option>
              <option value="Congress">Congress</option>
              <option value="UserAccount">UserAccount</option>
            </select>
          </div>
        </div>
      </div>

      {/* Main Audit Logs Table */}
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm">
        {isLoading ? (
          <div className="p-12 flex flex-col items-center justify-center min-h-[250px] gap-3">
            <div className="w-10 h-10 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
            <span className="text-xs text-slate-400 font-medium">Cargando registros de auditoría...</span>
          </div>
        ) : logs.length === 0 ? (
          <div className="p-12 text-center space-y-3">
            <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400 flex items-center justify-center mx-auto">
              <ShieldCheck className="w-6 h-6" />
            </div>
            <h4 className="text-sm font-bold text-slate-800 dark:text-slate-200">
              No se encontraron registros de auditoría
            </h4>
            <p className="text-xs text-slate-400 max-w-sm mx-auto">
              Aún no hay eventos registrados con los criterios de búsqueda seleccionados.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-extrabold uppercase tracking-wider text-slate-400">
                  <th className="p-4"># ID / Fecha</th>
                  <th className="p-4">Usuario Responsable</th>
                  <th className="p-4">Acción Realizada</th>
                  <th className="p-4">IP</th>
                  <th className="p-4">Entidad Afectada</th>
                  <th className="p-4">Resumen de Detalle</th>
                  <th className="p-4 text-right">Ver JSON</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-xs">
                {logs.map((log) => (
                  <tr key={log.id} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                    <td className="p-4">
                      <span className="font-mono font-bold text-slate-900 dark:text-white block">
                        #{log.id}
                      </span>
                      <span className="text-[10px] text-slate-400 font-mono block mt-0.5">
                        {formatDate(log.createdAt)}
                      </span>
                    </td>

                    <td className="p-4">
                      <span className="font-bold text-slate-900 dark:text-white block">
                        {log.userFullName || 'Sistema / Anónimo'}
                      </span>
                      {log.userEmail && (
                        <span className="text-[11px] text-slate-500 font-mono block">
                          {log.userEmail}
                        </span>
                      )}
                    </td>

                    <td className="p-4">
                      <span
                        className={`inline-flex items-center px-2.5 py-1 rounded-full text-[10px] font-black uppercase tracking-wider border ${getActionBadgeColor(
                          log.action
                        )}`}
                      >
                        {log.action}
                      </span>
                    </td>

                    <td className="p-4">
                      <span className="font-mono text-[11px] font-bold text-slate-700 dark:text-slate-300 block">
                        {log.ipAddress || '—'}
                      </span>
                    </td>

                    <td className="p-4">
                      <span className="font-mono font-bold text-slate-800 dark:text-slate-200 block">
                        {log.entityType}
                      </span>
                      {log.entityId && (
                        <span className="text-[10px] font-mono text-slate-400">
                          ID: #{log.entityId}
                        </span>
                      )}
                    </td>

                    <td className="p-4">
                      <p className="text-slate-600 dark:text-slate-300 font-medium line-clamp-2 max-w-xs text-[11px]">
                        {parseSummary(log.newValues)}
                      </p>
                    </td>

                    <td className="p-4 text-right">
                      <button
                        onClick={() => setSelectedLog(log)}
                        className="px-3 py-1.5 bg-slate-100 dark:bg-slate-800 hover:bg-[#3EC4AB]/10 hover:text-[#3EC4AB] text-slate-700 dark:text-slate-300 text-xs font-bold rounded-xl transition-all border border-slate-200 dark:border-slate-700 inline-flex items-center gap-1.5 ml-auto"
                      >
                        <Eye className="w-3.5 h-3.5" />
                        <span>Ver JSON</span>
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination */}
        {totalPages > 1 && (
          <div className="px-6 py-4 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
            <span>
              Página <strong className="text-slate-800 dark:text-slate-200">{page + 1}</strong> de{' '}
              <strong className="text-slate-800 dark:text-slate-200">{totalPages}</strong> ({totalElements} registros auditados)
            </span>
            <div className="flex items-center gap-2">
              <button
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                disabled={page === 0}
                className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 disabled:opacity-40 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                disabled={page >= totalPages - 1}
                className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 disabled:opacity-40 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Audit Detail JSON Modal */}
      <AuditDetailModal
        isOpen={!!selectedLog}
        onClose={() => setSelectedLog(null)}
        log={selectedLog}
      />
    </div>
  );
};
