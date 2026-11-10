import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  Clock,
  FlaskConical,
  Gauge,
  Info,
  Loader2,
  Mail,
  RefreshCw,
  RotateCcw,
  Search,
  Send,
  Users,
  X,
  XCircle,
} from 'lucide-react';
import { congressesApi } from '../../congresses/api/congressesApi';
import type { Congress } from '../../congresses/types/congressTypes';
import { credentialMailsApi, demoItems, demoSummary, isEndpointMissing } from '../api/credentialMailsApi';
import type {
  CredentialMailItem,
  CredentialMailStatus,
  CredentialMailSummary,
  MailProviderCheck,
} from '../types/credentialMailTypes';

const PAGE_SIZE = 15;

type StatusFilter = 'ALL' | CredentialMailStatus;

const FILTERS: { value: StatusFilter; label: string }[] = [
  { value: 'ALL', label: 'Todos' },
  { value: 'PENDING', label: 'Pendientes' },
  { value: 'SENT', label: 'Enviados' },
  { value: 'FAILED', label: 'Fallidos' },
];

const STATUS_STYLE: Record<CredentialMailStatus, { label: string; className: string; icon: React.ElementType }> = {
  PENDING: {
    label: 'Pendiente',
    className: 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700',
    icon: Clock,
  },
  SENDING: {
    label: 'Enviando',
    className: 'bg-sky-50 dark:bg-sky-950/40 text-sky-600 dark:text-sky-400 border-sky-200/60 dark:border-sky-800/60',
    icon: Loader2,
  },
  SENT: {
    label: 'Enviado',
    className:
      'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400 border-emerald-200/60 dark:border-emerald-800/60',
    icon: CheckCircle2,
  },
  FAILED: {
    label: 'Falló',
    className: 'bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400 border-rose-200/60 dark:border-rose-800/60',
    icon: XCircle,
  },
};

const StatusChip: React.FC<{ status: CredentialMailStatus }> = ({ status }) => {
  const { label, className, icon: Icon } = STATUS_STYLE[status];
  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-1 text-[11px] font-bold rounded-full border ${className}`}
    >
      <Icon className={`w-3 h-3 ${status === 'SENDING' ? 'animate-spin' : ''}`} />
      <span>{label}</span>
    </span>
  );
};

const StatCard: React.FC<{
  label: string;
  value: number;
  icon: React.ElementType;
  tone: string;
}> = ({ label, value, icon: Icon, tone }) => (
  <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-5 flex items-center gap-4">
    <div className={`p-3 rounded-2xl ${tone}`}>
      <Icon className="w-5 h-5" />
    </div>
    <div>
      <p className="text-2xl font-bold text-slate-900 dark:text-white tabular-nums">{value.toLocaleString('es-PE')}</p>
      <p className="text-xs font-semibold text-slate-500 dark:text-slate-400">{label}</p>
    </div>
  </div>
);

const formatSentAt = (iso: string | null): string =>
  iso
    ? new Date(iso).toLocaleString('es-PE', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })
    : '—';

export const CredentialMailsPage: React.FC = () => {
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [congressCode, setCongressCode] = useState('');

  const [summary, setSummary] = useState<CredentialMailSummary | null>(null);
  const [items, setItems] = useState<CredentialMailItem[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);

  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL');
  const [searchInput, setSearchInput] = useState('');
  const [search, setSearch] = useState('');

  const [isLoading, setIsLoading] = useState(true);
  const [isDemo, setIsDemo] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [confirm, setConfirm] = useState<'pending' | 'failed' | null>(null);
  const [isSending, setIsSending] = useState(false);
  const [busyRow, setBusyRow] = useState<string | null>(null);
  const [checking, setChecking] = useState<string | null>(null);
  const [checks, setChecks] = useState<Record<string, MailProviderCheck>>({});
  const [toast, setToast] = useState<{ text: string; isError?: boolean } | null>(null);

  const showToast = (text: string, isError = false) => {
    setToast({ text, isError });
    setTimeout(() => setToast(null), 4500);
  };

  // Congresos
  useEffect(() => {
    congressesApi
      .getAllCongresses()
      .then((data) => {
        const active = data.filter((c) => c.isActive !== false);
        setCongresses(active);
        if (active.length > 0) setCongressCode((prev) => prev || active[0]?.code || '');
      })
      .catch(() => setLoadError('No se pudieron cargar los congresos.'));
  }, []);

  // Búsqueda con pausa para no consultar en cada tecla
  useEffect(() => {
    const t = setTimeout(() => {
      setSearch(searchInput.trim());
      setPage(0);
    }, 350);
    return () => clearTimeout(t);
  }, [searchInput]);

  const load = useCallback(
    async (showSpinner: boolean) => {
      if (!congressCode) return;
      if (showSpinner) setIsLoading(true);
      setLoadError(null);
      try {
        const [sum, list] = await Promise.all([
          credentialMailsApi.getSummary(congressCode),
          credentialMailsApi.list(congressCode, {
            status: statusFilter === 'ALL' ? undefined : statusFilter,
            search: search || undefined,
            page,
            size: PAGE_SIZE,
          }),
        ]);
        setIsDemo(false);
        setSummary(sum);
        setItems(list.content);
        setTotalPages(list.totalPages);
        setTotalElements(list.totalElements);
      } catch (err) {
        if (isEndpointMissing(err)) {
          const q = search.toLowerCase();
          const rows = demoItems.filter(
            (r) =>
              (statusFilter === 'ALL' || r.status === statusFilter) &&
              (!q || r.fullName.toLowerCase().includes(q) || r.documentNumber.includes(q) || r.email?.includes(q))
          );
          setIsDemo(true);
          setSummary(demoSummary);
          setItems(rows);
          setTotalPages(1);
          setTotalElements(rows.length);
        } else {
          setLoadError('No se pudo cargar el envío de credenciales. Intenta de nuevo.');
        }
      } finally {
        setIsLoading(false);
      }
    },
    [congressCode, statusFilter, search, page]
  );

  useEffect(() => {
    load(true);
  }, [load]);

  // Mientras haya correos en cola, se actualiza solo
  const sendingCount = summary?.sending ?? 0;
  useEffect(() => {
    if (isDemo || sendingCount === 0) return;
    const t = setInterval(() => load(false), 5000);
    return () => clearInterval(t);
  }, [isDemo, sendingCount, load]);

  const quota = useMemo(() => {
    const providers = (summary?.providers ?? []).filter((p) => p.enabled);
    const capacity = providers.reduce((n, p) => n + p.dailyLimit, 0);
    const used = providers.reduce((n, p) => n + p.sentToday, 0);
    return { capacity, used, remaining: Math.max(capacity - used, 0) };
  }, [summary]);

  const pendingToSend = Math.min(summary?.pending ?? 0, quota.remaining);
  const failedToSend = Math.min(summary?.failed ?? 0, quota.remaining);
  const leftForTomorrow = Math.max((summary?.pending ?? 0) - quota.remaining, 0);

  const runSend = async (onlyFailed: boolean) => {
    setIsSending(true);
    try {
      const res = await credentialMailsApi.send(congressCode, onlyFailed ? { onlyFailed: true } : {});
      showToast(`Se pusieron en cola ${res.queued} correos.`);
      setConfirm(null);
      await load(false);
    } catch {
      showToast('No se pudo iniciar el envío. Intenta de nuevo.', true);
    } finally {
      setIsSending(false);
    }
  };

  const resendRow = async (row: CredentialMailItem) => {
    setBusyRow(row.registrationCode);
    try {
      await credentialMailsApi.resend(congressCode, row.registrationCode);
      showToast(`${row.status === 'PENDING' ? 'Envío' : 'Reenvío'} en cola para ${row.fullName}.`);
      await load(false);
    } catch {
      showToast('No se pudo enviar el correo.', true);
    } finally {
      setBusyRow(null);
    }
  };

  const checkProvider = async (key: string) => {
    setChecking(key);
    try {
      const result = await credentialMailsApi.checkProvider(congressCode, key);
      setChecks((prev) => ({ ...prev, [key]: result }));
    } catch {
      setChecks((prev) => ({ ...prev, [key]: { ok: false, message: 'No se pudo comprobar. Intenta de nuevo.' } }));
    } finally {
      setChecking(null);
    }
  };

  const confirmCount = confirm === 'failed' ? failedToSend : pendingToSend;

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      {toast && (
        <div
          role="status"
          aria-live="polite"
          className={`fixed bottom-6 right-6 z-50 flex items-center gap-3 px-5 py-3.5 rounded-2xl shadow-2xl text-xs font-semibold backdrop-blur-md border ${
            toast.isError
              ? 'bg-rose-500/90 text-white border-rose-400 shadow-rose-500/20'
              : 'bg-emerald-600/90 text-white border-emerald-400 shadow-emerald-500/20'
          }`}
        >
          {toast.isError ? <AlertTriangle className="w-4 h-4 shrink-0" /> : <CheckCircle2 className="w-4 h-4 shrink-0" />}
          <span>{toast.text}</span>
        </div>
      )}

      {/* Encabezado y selector de congreso */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <Mail className="w-4 h-4" />
            <span>Correos a Participantes</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">Envío de Credenciales</h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-2xl">
            Cada participante recibe un correo individual con su acceso. Los envíos se reparten entre los proveedores
            según la cuota diaria de cada uno.
          </p>
        </div>

        <div className="flex flex-col space-y-1 min-w-[260px]">
          <label
            htmlFor="credential-congress"
            className="text-[11px] font-bold text-slate-600 dark:text-slate-400 uppercase tracking-wider"
          >
            Congreso
          </label>
          <div className="relative">
            <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <select
              id="credential-congress"
              value={congressCode}
              onChange={(e) => {
                setCongressCode(e.target.value);
                setPage(0);
              }}
              className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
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

      {isDemo && (
        <div className="flex items-start gap-3 p-4 rounded-2xl bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-900 text-amber-800 dark:text-amber-300 text-xs">
          <FlaskConical className="w-4 h-4 shrink-0 mt-0.5" />
          <p>
            <span className="font-bold">Datos de ejemplo.</span> El servicio de envío todavía no está conectado al
            servidor, así que lo que ves es ficticio y los botones de envío están desactivados.
          </p>
        </div>
      )}

      {loadError && (
        <div
          role="alert"
          className="flex items-center justify-between gap-3 p-4 rounded-2xl bg-rose-50 dark:bg-rose-950/30 border border-rose-200 dark:border-rose-900 text-rose-700 dark:text-rose-300 text-xs"
        >
          <span className="flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            {loadError}
          </span>
          <button
            type="button"
            onClick={() => load(true)}
            className="px-3 py-1.5 rounded-lg bg-rose-600 text-white font-semibold hover:bg-rose-700 transition-colors"
          >
            Reintentar
          </button>
        </div>
      )}

      {/* Resumen */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard label="Participantes" value={summary?.total ?? 0} icon={Users} tone="bg-[#3EC4AB]/10 text-[#3EC4AB]" />
        <StatCard
          label="Pendientes"
          value={summary?.pending ?? 0}
          icon={Clock}
          tone="bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-300"
        />
        <StatCard
          label="Enviados"
          value={summary?.sent ?? 0}
          icon={CheckCircle2}
          tone="bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400"
        />
        <StatCard
          label="Fallidos"
          value={summary?.failed ?? 0}
          icon={XCircle}
          tone="bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400"
        />
      </div>

      {/* Cuota de hoy y acciones */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <section
          aria-labelledby="quota-title"
          className="lg:col-span-7 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 space-y-5"
        >
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Gauge className="w-4 h-4" />
            </div>
            <h2 id="quota-title" className="text-sm font-bold text-slate-900 dark:text-white">
              Cuota de envío de hoy
            </h2>
            <span className="ml-auto text-xs font-semibold text-slate-500 dark:text-slate-400 tabular-nums">
              {quota.used} de {quota.capacity}
            </span>
          </div>

          <ul className="space-y-4">
            {(summary?.providers ?? []).map((p) => {
              const pct = p.dailyLimit > 0 ? Math.min(Math.round((p.sentToday / p.dailyLimit) * 100), 100) : 0;
              return (
                <li key={p.key} className={p.enabled ? '' : 'opacity-50'}>
                  <div className="flex items-center justify-between text-xs mb-1.5">
                    <span className="font-bold text-slate-800 dark:text-slate-100">
                      {p.name}
                      {!p.enabled && <span className="ml-2 font-medium text-slate-400">desactivado</span>}
                    </span>
                    <span className="font-semibold text-slate-500 dark:text-slate-400 tabular-nums">
                      {p.sentToday} / {p.dailyLimit}
                    </span>
                  </div>
                  <div className="flex items-center gap-2 mb-1.5 text-[11px]">
                    <button
                      type="button"
                      disabled={isDemo || checking === p.key}
                      onClick={() => checkProvider(p.key)}
                      className="inline-flex items-center gap-1 font-semibold text-[#2a9d8a] dark:text-[#3EC4AB] hover:underline disabled:opacity-50 disabled:no-underline"
                    >
                      {checking === p.key && <Loader2 className="w-3 h-3 animate-spin" />}
                      Probar conexión
                    </button>
                    {checks[p.key] && (
                      <span
                        role="status"
                        className={checks[p.key]!.ok ? 'text-emerald-600 dark:text-emerald-400' : 'text-rose-600 dark:text-rose-400'}
                      >
                        {checks[p.key]!.message}
                      </span>
                    )}
                  </div>
                  <div
                    role="progressbar"
                    aria-label={`Cuota de ${p.name}`}
                    aria-valuemin={0}
                    aria-valuemax={p.dailyLimit}
                    aria-valuenow={p.sentToday}
                    className="h-2.5 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden"
                  >
                    <div
                      className={`h-full rounded-full ${pct >= 100 ? 'bg-amber-500' : 'bg-[#3EC4AB]'}`}
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </li>
              );
            })}
          </ul>

          <p className="text-xs text-slate-500 dark:text-slate-400">
            Disponibles hoy: <span className="font-bold text-slate-800 dark:text-slate-100">{quota.remaining}</span>. Los
            límites son los del plan gratuito de cada proveedor y se reinician cada día.
          </p>
        </section>

        <section
          aria-labelledby="send-title"
          className="lg:col-span-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 space-y-4"
        >
          <h2 id="send-title" className="text-sm font-bold text-slate-900 dark:text-white">
            Enviar ahora
          </h2>

          <button
            type="button"
            disabled={isDemo || pendingToSend === 0}
            onClick={() => setConfirm('pending')}
            className="w-full flex items-center justify-center gap-2 py-3 px-4 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold text-sm shadow-lg shadow-[#3EC4AB]/20 transition-colors disabled:opacity-50 disabled:cursor-not-allowed disabled:shadow-none"
          >
            <Send className="w-4 h-4" />
            Enviar a {pendingToSend} pendientes
          </button>

          <button
            type="button"
            disabled={isDemo || failedToSend === 0}
            onClick={() => setConfirm('failed')}
            className="w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 font-semibold text-xs hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <RotateCcw className="w-4 h-4" />
            Reintentar {failedToSend} fallidos
          </button>

          {leftForTomorrow > 0 && (
            <p className="flex items-start gap-2 text-xs text-amber-700 dark:text-amber-300 bg-amber-50 dark:bg-amber-950/30 border border-amber-200/70 dark:border-amber-900 rounded-xl p-3">
              <Info className="w-4 h-4 shrink-0 mt-0.5" />
              <span>
                La cuota de hoy alcanza para {quota.remaining}. Los {leftForTomorrow} restantes quedarán pendientes
                para mañana.
              </span>
            </p>
          )}
        </section>
      </div>

      {/* Lista */}
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm overflow-hidden">
        <div className="p-5 flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-100 dark:border-slate-800">
          <div role="tablist" aria-label="Filtrar por estado" className="flex flex-wrap gap-2">
            {FILTERS.map((f) => (
              <button
                key={f.value}
                type="button"
                role="tab"
                aria-selected={statusFilter === f.value}
                onClick={() => {
                  setStatusFilter(f.value);
                  setPage(0);
                }}
                className={`px-3.5 py-1.5 rounded-full text-xs font-semibold transition-colors ${
                  statusFilter === f.value
                    ? 'bg-[#3EC4AB] text-slate-950'
                    : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>

          <div className="flex items-center gap-2">
            <div className="relative">
              <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
              <input
                type="search"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Buscar por nombre, DNI o correo"
                aria-label="Buscar participante"
                className="w-full md:w-72 pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-xs text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              />
            </div>
            <button
              type="button"
              onClick={() => load(true)}
              aria-label="Actualizar lista"
              className="p-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-900 dark:hover:text-white hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors"
            >
              <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
            </button>
          </div>
        </div>

        {isLoading && items.length === 0 ? (
          <div className="flex items-center justify-center gap-2 p-16 text-xs font-semibold text-slate-500">
            <Loader2 className="w-4 h-4 animate-spin text-[#3EC4AB]" />
            Cargando participantes...
          </div>
        ) : items.length === 0 ? (
          <div className="p-16 text-center text-xs text-slate-500 dark:text-slate-400">
            No hay participantes con ese filtro.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="p-4">Participante</th>
                  <th className="p-4">Correo</th>
                  <th className="p-4">Estado</th>
                  <th className="p-4">Proveedor</th>
                  <th className="p-4">Enviado</th>
                  <th className="p-4 text-right">Acción</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-xs">
                {items.map((row) => (
                  <tr key={row.registrationCode} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                    <td className="p-4">
                      <span className="font-bold text-slate-900 dark:text-white block">{row.fullName}</span>
                      <span className="font-mono text-[11px] text-slate-500">{row.documentNumber}</span>
                    </td>
                    <td className="p-4 text-slate-600 dark:text-slate-300">
                      {row.email ?? <span className="text-rose-500 font-semibold">Sin correo</span>}
                    </td>
                    <td className="p-4">
                      <StatusChip status={row.status} />
                      {row.status === 'FAILED' && row.lastError && (
                        <span className="block mt-1 text-[11px] text-rose-500 max-w-[220px]">{row.lastError}</span>
                      )}
                    </td>
                    <td className="p-4 text-slate-600 dark:text-slate-300">{row.provider ?? '—'}</td>
                    <td className="p-4 text-slate-600 dark:text-slate-300 tabular-nums">{formatSentAt(row.sentAt)}</td>
                    <td className="p-4 text-right">
                      {row.status !== 'SENDING' && (
                        <button
                          type="button"
                          disabled={isDemo || busyRow === row.registrationCode || !row.email}
                          onClick={() => resendRow(row)}
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-[11px] font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                        >
                          {busyRow === row.registrationCode ? (
                            <Loader2 className="w-3 h-3 animate-spin" />
                          ) : row.status === 'PENDING' ? (
                            <Send className="w-3 h-3" />
                          ) : (
                            <RotateCcw className="w-3 h-3" />
                          )}
                          {row.status === 'PENDING' ? 'Enviar' : 'Reenviar'}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="flex items-center justify-between p-4 border-t border-slate-100 dark:border-slate-800 text-xs text-slate-500 dark:text-slate-400">
          <span>{totalElements.toLocaleString('es-PE')} participantes</span>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(p - 1, 0))}
              className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 font-semibold hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              Anterior
            </button>
            <span className="tabular-nums">
              {totalPages === 0 ? 0 : page + 1} / {totalPages}
            </span>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 font-semibold hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              Siguiente
            </button>
          </div>
        </div>
      </div>

      {/* Confirmación de envío */}
      {confirm && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-[1px]"
          onClick={() => !isSending && setConfirm(null)}
          onKeyDown={(e) => e.key === 'Escape' && !isSending && setConfirm(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="confirm-title"
            className="w-full max-w-md bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-2xl p-6 space-y-4"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3">
              <h3 id="confirm-title" className="text-base font-bold text-slate-900 dark:text-white">
                {confirm === 'failed' ? 'Reintentar envíos fallidos' : 'Enviar credenciales'}
              </h3>
              <button
                type="button"
                aria-label="Cerrar"
                disabled={isSending}
                onClick={() => setConfirm(null)}
                className="p-1.5 -mr-1.5 rounded-lg text-slate-400 hover:text-slate-700 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <p className="text-sm text-slate-600 dark:text-slate-300">
              Se enviarán <span className="font-bold text-slate-900 dark:text-white">{confirmCount}</span> correos con el
              acceso de cada participante. Esta acción no se puede deshacer.
            </p>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Quedarán {Math.max(quota.remaining - confirmCount, 0)} envíos disponibles hoy.
              {confirm === 'pending' && leftForTomorrow > 0
                ? ` ${leftForTomorrow} participantes seguirán pendientes para mañana.`
                : ''}
            </p>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                disabled={isSending}
                onClick={() => setConfirm(null)}
                className="px-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={isSending || confirmCount === 0}
                onClick={() => runSend(confirm === 'failed')}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 text-xs font-bold disabled:opacity-60"
              >
                {isSending ? <Loader2 className="w-4 h-4 animate-spin" /> : <Send className="w-4 h-4" />}
                {isSending ? 'Enviando...' : 'Enviar correos'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
