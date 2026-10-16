import React from 'react';
import { X, ShieldCheck, User, Calendar, Cpu, Code, Copy, Check } from 'lucide-react';
import { AuditLogResponse } from '../types/auditTypes';

interface AuditDetailModalProps {
  isOpen: boolean;
  onClose: () => void;
  log: AuditLogResponse | null;
}

export const AuditDetailModal: React.FC<AuditDetailModalProps> = ({ isOpen, onClose, log }) => {
  const [copied, setCopied] = React.useState(false);

  if (!isOpen || !log) return null;

  const formatJson = (jsonStr: string | null) => {
    if (!jsonStr) return 'N/A';
    try {
      const obj = JSON.parse(jsonStr);
      return JSON.stringify(obj, null, 2);
    } catch (e) {
      return jsonStr;
    }
  };

  const handleCopyJson = () => {
    const textToCopy = JSON.stringify(log, null, 2);
    navigator.clipboard.writeText(textToCopy);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const formattedDate = new Date(log.createdAt).toLocaleString('es-PE', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 w-full max-w-2xl rounded-3xl shadow-2xl overflow-hidden flex flex-col max-h-[90vh]">
        {/* Header */}
        <div className="p-6 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between bg-slate-50/50 dark:bg-slate-800/30">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <ShieldCheck className="w-6 h-6" />
            </div>
            <div>
              <h3 className="font-black text-base text-slate-900 dark:text-white">
                Detalle del Registro de Auditoría #{log.id}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400 font-mono">
                {log.action}
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-2 rounded-xl text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content Body */}
        <div className="p-6 space-y-6 overflow-y-auto flex-1">
          {/* Main Info Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
            <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 space-y-1">
              <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block flex items-center gap-1.5">
                <User className="w-3.5 h-3.5 text-[#3EC4AB]" />
                Usuario Responsable
              </span>
              <span className="font-extrabold text-slate-900 dark:text-white block">
                {log.userFullName || 'Sistema Autómata / Anónimo'}
              </span>
              {log.userEmail && (
                <span className="text-slate-500 font-mono text-[11px] block">{log.userEmail}</span>
              )}
            </div>

            <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 space-y-1">
              <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block flex items-center gap-1.5">
                <Calendar className="w-3.5 h-3.5 text-[#3EC4AB]" />
                Fecha y Hora de Registro
              </span>
              <span className="font-extrabold text-slate-900 dark:text-white block font-mono">
                {formattedDate}
              </span>
            </div>

            <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 space-y-1">
              <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block flex items-center gap-1.5">
                <Cpu className="w-3.5 h-3.5 text-[#3EC4AB]" />
                Entidad Afectada
              </span>
              <span className="font-extrabold text-slate-900 dark:text-white block font-mono">
                {log.entityType} {log.entityId ? `(#${log.entityId})` : ''}
              </span>
            </div>

            <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 space-y-1">
              <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider block">
                Dirección IP & Origen
              </span>
              <span className="font-mono font-bold text-slate-900 dark:text-white block">
                {log.ipAddress || 'Interno / Loopback'}
              </span>
            </div>
          </div>

          {/* New Values / JSON Details */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1.5">
                <Code className="w-4 h-4 text-[#3EC4AB]" />
                Valores de Entrada / Contenido de Evento (JSON)
              </span>

              <button
                onClick={handleCopyJson}
                className="inline-flex items-center gap-1 text-[11px] font-bold text-[#3EC4AB] hover:underline"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-500" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copied ? 'Copiado' : 'Copiar JSON'}</span>
              </button>
            </div>

            <pre className="p-4 rounded-2xl bg-slate-950 text-emerald-400 font-mono text-xs overflow-x-auto border border-slate-800 leading-relaxed shadow-inner max-h-60">
              {formatJson(log.newValues)}
            </pre>
          </div>

          {/* Old Values if present */}
          {log.oldValues && (
            <div className="space-y-2">
              <span className="text-xs font-bold text-slate-400 uppercase tracking-wider block">
                Valores Anteriores (Estado Previo)
              </span>
              <pre className="p-4 rounded-2xl bg-slate-950 text-amber-400 font-mono text-xs overflow-x-auto border border-slate-800 leading-relaxed shadow-inner max-h-40">
                {formatJson(log.oldValues)}
              </pre>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-800/30 flex justify-end">
          <button
            onClick={onClose}
            className="px-5 py-2.5 bg-slate-900 hover:bg-slate-800 dark:bg-slate-800 dark:hover:bg-slate-700 text-white font-bold text-xs rounded-2xl transition-all"
          >
            Cerrar Detalle
          </button>
        </div>
      </div>
    </div>
  );
};
