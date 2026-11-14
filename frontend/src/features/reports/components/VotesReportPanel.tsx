import React, { useMemo, useState } from 'react';
import {
  FileSpreadsheet,
  RefreshCw,
  Search,
  Star,
  ThumbsUp,
  Users,
  Presentation,
  BarChart3,
} from 'lucide-react';
import type { SessionVotes, VoteDistribution, VotesReportResponse } from '../types/reportTypes';

interface Props {
  report: VotesReportResponse | null;
  isLoading: boolean;
  isExporting: boolean;
  searchTerm: string;
  onSearchChange: (value: string) => void;
  onRefresh: () => void;
  onExport: () => void;
}

type SortMode = 'chronological' | 'average' | 'votes';

const SCORES = [5, 4, 3, 2, 1] as const;

const scoreOf = (d: VoteDistribution, score: number): number =>
  ({ 1: d.score1, 2: d.score2, 3: d.score3, 4: d.score4, 5: d.score5 } as Record<number, number>)[score] ?? 0;

const SCORE_COLOR: Record<number, string> = {
  1: 'bg-rose-500',
  2: 'bg-orange-400',
  3: 'bg-amber-400',
  4: 'bg-lime-500',
  5: 'bg-emerald-500',
};

const formatAverage = (value?: number | null): string => (value == null ? '—' : value.toFixed(2));

/** Barra apilada con la proporción de cada puntuación. */
const DistributionBar: React.FC<{ distribution: VoteDistribution; votes: number }> = ({ distribution, votes }) => (
  <div
    className="flex h-2.5 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800"
    role="img"
    aria-label={`Votos: ${SCORES.map((s) => `${s} estrellas ${scoreOf(distribution, s)}`).join(', ')}`}
  >
    {votes > 0 &&
      [1, 2, 3, 4, 5].map((s) => {
        const n = scoreOf(distribution, s);
        return n > 0 ? (
          <div key={s} className={SCORE_COLOR[s]} style={{ width: `${(n / votes) * 100}%` }} title={`${s} ★: ${n}`} />
        ) : null;
      })}
  </div>
);

const Stars: React.FC<{ value?: number | null }> = ({ value }) => (
  <div className="flex items-center gap-0.5" aria-hidden="true">
    {[1, 2, 3, 4, 5].map((i) => (
      <Star
        key={i}
        className={`w-3.5 h-3.5 ${value != null && value >= i - 0.25 ? 'fill-amber-400 text-amber-400' : 'text-slate-300 dark:text-slate-600'}`}
      />
    ))}
  </div>
);

export const VotesReportPanel: React.FC<Props> = ({
  report,
  isLoading,
  isExporting,
  searchTerm,
  onSearchChange,
  onRefresh,
  onExport,
}) => {
  const [sortMode, setSortMode] = useState<SortMode>('chronological');

  const rows: SessionVotes[] = useMemo(() => {
    if (!report) return [];
    const term = searchTerm.trim().toLowerCase();
    const filtered = term
      ? report.sessions.filter(
          (s) => s.presentationTitle.toLowerCase().includes(term) || s.locationName.toLowerCase().includes(term)
        )
      : [...report.sessions];
    if (sortMode === 'average') {
      filtered.sort((a, b) => (b.averageScore ?? -1) - (a.averageScore ?? -1) || b.votesCount - a.votesCount);
    } else if (sortMode === 'votes') {
      filtered.sort((a, b) => b.votesCount - a.votesCount);
    }
    return filtered;
  }, [report, searchTerm, sortMode]);

  const total = report?.total;

  return (
    <div className="space-y-6">
      {/* KPIs */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
          <div className="flex items-center justify-between">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Total de Votos</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1" data-testid="votes-total">
                {total?.votesCount ?? 0}
              </h3>
            </div>
            <div className="w-12 h-12 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 flex items-center justify-center">
              <ThumbsUp className="w-6 h-6" />
            </div>
          </div>
          <p className="text-[10px] text-slate-400 mt-2">En todas las ponencias del congreso</p>
        </div>

        <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
          <div className="flex items-center justify-between">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Promedio General</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1" data-testid="votes-average">
                {formatAverage(total?.averageScore ?? null)}
                <span className="text-sm font-bold text-slate-400"> / 5</span>
              </h3>
            </div>
            <div className="w-12 h-12 rounded-2xl bg-amber-50 dark:bg-amber-950/40 text-amber-500 flex items-center justify-center">
              <Star className="w-6 h-6" />
            </div>
          </div>
          <p className="text-[10px] text-slate-400 mt-2">Promedio de todos los votos</p>
        </div>

        <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
          <div className="flex items-center justify-between">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Participación</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                {(total?.participationRatePercent ?? 0).toFixed(1)}%
              </h3>
            </div>
            <div className="w-12 h-12 rounded-2xl bg-blue-50 dark:bg-blue-950/40 text-blue-600 flex items-center justify-center">
              <Users className="w-6 h-6" />
            </div>
          </div>
          <p className="text-[10px] text-slate-400 mt-2">
            {total?.votesCount ?? 0} votos de {total?.attendedCount ?? 0} asistencias
          </p>
        </div>

        <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
          <div className="flex items-center justify-between">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Ponencias con Votos</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                {total?.sessionsWithVotes ?? 0}
                <span className="text-sm font-bold text-slate-400"> de {total?.totalSessions ?? 0}</span>
              </h3>
            </div>
            <div className="w-12 h-12 rounded-2xl bg-purple-50 dark:bg-purple-950/40 text-purple-600 flex items-center justify-center">
              <Presentation className="w-6 h-6" />
            </div>
          </div>
          <p className="text-[10px] text-slate-400 mt-2">Sesiones que recibieron al menos un voto</p>
        </div>
      </div>

      {/* Distribución general */}
      {total && (
        <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
          <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 flex items-center gap-1.5">
            <BarChart3 className="w-4 h-4 text-[#3EC4AB]" />
            <span>Distribución de todos los votos</span>
          </h4>
          <div className="space-y-2">
            {SCORES.map((score) => {
              const n = scoreOf(total.distribution, score);
              const pct = total.votesCount > 0 ? (n / total.votesCount) * 100 : 0;
              return (
                <div key={score} className="flex items-center gap-3 text-xs">
                  <span className="w-12 shrink-0 font-bold text-slate-600 dark:text-slate-300 flex items-center gap-1">
                    {score} <Star className="w-3 h-3 fill-amber-400 text-amber-400" />
                  </span>
                  <div className="flex-1 h-2.5 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                    <div className={`h-full ${SCORE_COLOR[score]}`} style={{ width: `${pct}%` }} />
                  </div>
                  <span className="w-24 shrink-0 text-right font-mono text-slate-600 dark:text-slate-300">
                    {n} <span className="text-slate-400">({pct.toFixed(0)}%)</span>
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Filtros y acciones */}
      <div className="flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="flex flex-1 items-center gap-3 w-full sm:w-auto">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder="Buscar por ponencia o sala..."
              className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            />
          </div>

          <select
            value={sortMode}
            onChange={(e) => setSortMode(e.target.value as SortMode)}
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          >
            <option value="chronological">Orden: cronológico</option>
            <option value="average">Orden: mejor promedio</option>
            <option value="votes">Orden: más votos</option>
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
            <>
              <RefreshCw className="w-4 h-4 animate-spin" />
              <span>Generando Excel...</span>
            </>
          ) : (
            <>
              <FileSpreadsheet className="w-4 h-4" />
              <span>Exportar a Excel (.xlsx)</span>
            </>
          )}
        </button>
      </div>

      {/* Tabla por ponencia */}
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="bg-slate-50 dark:bg-slate-800/60 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                <th className="px-4 py-3">Ponencia</th>
                <th className="px-3 py-3 text-right">Asistentes</th>
                <th className="px-3 py-3 text-right">Votos</th>
                <th className="px-3 py-3 text-right">Participación</th>
                <th className="px-3 py-3">Promedio</th>
                <th className="px-4 py-3 min-w-[220px]">Distribución (1★ a 5★)</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800" data-testid="votes-rows">
              {isLoading && rows.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-slate-400">Cargando votaciones...</td>
                </tr>
              )}
              {!isLoading && rows.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-10 text-center text-slate-400">No hay ponencias que coincidan.</td>
                </tr>
              )}
              {rows.map((s) => (
                <tr key={s.sessionCode} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/40 transition-colors">
                  <td className="px-4 py-3">
                    <div className="font-bold text-slate-800 dark:text-slate-100 leading-snug">{s.presentationTitle}</div>
                    <div className="text-[11px] text-slate-400 mt-0.5">
                      {s.conferenceDayDate} · {s.timeBlockFormatted} · {s.locationName}
                    </div>
                  </td>
                  <td className="px-3 py-3 text-right font-mono text-slate-700 dark:text-slate-300">{s.attendedCount}</td>
                  <td className="px-3 py-3 text-right font-mono font-bold text-slate-900 dark:text-white">{s.votesCount}</td>
                  <td className="px-3 py-3 text-right font-mono text-slate-700 dark:text-slate-300">
                    {s.participationRatePercent.toFixed(1)}%
                  </td>
                  <td className="px-3 py-3">
                    <div className="flex items-center gap-2">
                      <span className="font-mono font-black text-slate-900 dark:text-white w-10">{formatAverage(s.averageScore)}</span>
                      <Stars value={s.averageScore} />
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <DistributionBar distribution={s.distribution} votes={s.votesCount} />
                    <div className="flex justify-between mt-1 font-mono text-[10px] text-slate-400">
                      {[1, 2, 3, 4, 5].map((n) => (
                        <span key={n} title={`${n} estrella${n > 1 ? 's' : ''}`}>
                          {n}★ {scoreOf(s.distribution, n)}
                        </span>
                      ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
            {total && !searchTerm.trim() && (
              <tfoot>
                <tr className="bg-slate-100 dark:bg-slate-800 font-black text-slate-900 dark:text-white" data-testid="votes-footer">
                  <td className="px-4 py-3 uppercase tracking-wide text-[11px]">Total · {total.totalSessions} ponencias</td>
                  <td className="px-3 py-3 text-right font-mono">{total.attendedCount}</td>
                  <td className="px-3 py-3 text-right font-mono">{total.votesCount}</td>
                  <td className="px-3 py-3 text-right font-mono">{total.participationRatePercent.toFixed(1)}%</td>
                  <td className="px-3 py-3">
                    <div className="flex items-center gap-2">
                      <span className="font-mono w-10">{formatAverage(total.averageScore)}</span>
                      <Stars value={total.averageScore} />
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <DistributionBar distribution={total.distribution} votes={total.votesCount} />
                  </td>
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>
    </div>
  );
};
