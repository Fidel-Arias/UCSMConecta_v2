import React, { useState } from 'react';
import { 
  CheckCircle2, 
  Calendar, 
  Clock, 
  MapPin, 
  Coffee, 
  Presentation, 
  ListFilter,
  Inbox,
  AlertCircle
} from 'lucide-react';
import type { 
  MyAttendanceResponse, 
  MyRefreshmentResponse, 
  MyRegistrationResponse 
} from '../../types/portalTypes';

interface AttendancesListCardProps {
  attendances: MyAttendanceResponse[];
  refreshments: MyRefreshmentResponse[];
  registrations: MyRegistrationResponse[];
  isLoading: boolean;
}

type TabType = 'attendances' | 'registrations' | 'refreshments';

export const AttendancesListCard: React.FC<AttendancesListCardProps> = ({
  attendances,
  refreshments,
  registrations,
  isLoading,
}) => {
  const [activeTab, setActiveTab] = useState<TabType>('attendances');

  const formatDateTime = (isoString?: string | null): string => {
    if (!isoString) return '--';
    try {
      const date = new Date(isoString);
      return date.toLocaleDateString('es-PE', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        hour12: true,
      });
    } catch (_) {
      return isoString;
    }
  };

  const tabs = [
    {
      id: 'attendances' as TabType,
      label: 'Asistencias',
      count: attendances.length,
      icon: CheckCircle2,
      activeColor: 'text-emerald-600 dark:text-emerald-400 border-emerald-500',
      badgeColor: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
    },
    {
      id: 'registrations' as TabType,
      label: 'Inscripciones',
      count: registrations.length,
      icon: Presentation,
      activeColor: 'text-[#3EC4AB] border-[#3EC4AB]',
      badgeColor: 'bg-[#3EC4AB]/10 text-[#3EC4AB]',
    },
    {
      id: 'refreshments' as TabType,
      label: 'Refrigerios',
      count: refreshments.length,
      icon: Coffee,
      activeColor: 'text-amber-600 dark:text-amber-400 border-amber-500',
      badgeColor: 'bg-amber-500/10 text-amber-600 dark:text-amber-400',
    },
  ];

  return (
    <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-xs overflow-hidden">
      
      {/* Tabs Header */}
      <div className="border-b border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-900/50 px-4 sm:px-6 pt-3">
        <div className="flex items-center gap-2 sm:gap-4 overflow-x-auto no-scrollbar">
          {tabs.map((tab) => {
            const Icon = tab.icon;
            const isActive = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id)}
                className={`flex items-center gap-2 py-3 px-3 sm:px-4 text-xs font-bold border-b-2 transition-all shrink-0 cursor-pointer ${
                  isActive
                    ? `${tab.activeColor} bg-white dark:bg-slate-900 rounded-t-xl shadow-xs`
                    : 'border-transparent text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{tab.label}</span>
                <span className={`text-[10px] px-1.5 py-0.5 rounded-full font-black ${tab.badgeColor}`}>
                  {tab.count}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Tab Content */}
      <div className="p-4 sm:p-6">
        {isLoading ? (
          <div className="py-12 flex flex-col items-center justify-center gap-3 text-slate-400">
            <div className="w-6 h-6 border-2 border-[#3EC4AB] border-t-transparent rounded-full animate-spin" />
            <p className="text-xs font-medium">Cargando actividades...</p>
          </div>
        ) : (
          <>
            {/* Tab: ASISTENCIAS */}
            {activeTab === 'attendances' && (
              <div className="space-y-3">
                {attendances.length === 0 ? (
                  <EmptyState message="Aún no tienes asistencias registradas en este congreso." />
                ) : (
                  attendances.map((item) => {
                    const session = item.registration?.session;
                    return (
                      <div
                        key={item.code}
                        className="p-4 rounded-2xl border border-slate-100 dark:border-slate-800/80 bg-slate-50/50 dark:bg-slate-800/40 hover:bg-slate-50 dark:hover:bg-slate-800/70 transition-all flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                      >
                        <div className="space-y-1">
                          <div className="flex items-center gap-2">
                            <span className="text-xs font-bold text-slate-900 dark:text-white">
                              {session?.presentation?.title || 'Control de Asistencia'}
                            </span>
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                              PRESENTE
                            </span>
                          </div>

                          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500 dark:text-slate-400">
                            <span className="flex items-center gap-1 font-medium">
                              <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" />
                              {formatDateTime(item.attendedAt)}
                            </span>
                            {session?.location && (
                              <span className="flex items-center gap-1">
                                <MapPin className="w-3.5 h-3.5 text-slate-400" />
                                {session.location.name}
                              </span>
                            )}
                          </div>
                        </div>

                        <div className="text-[10px] font-mono font-bold text-slate-400 uppercase tracking-wider">
                          Cod: {item.code.slice(0, 8)}
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
            )}

            {/* Tab: INSCRIPCIONES */}
            {activeTab === 'registrations' && (
              <div className="space-y-3">
                {registrations.length === 0 ? (
                  <EmptyState message="No te has preinscrito a ninguna ponencia aún." />
                ) : (
                  registrations.map((item) => {
                    const session = item.session;
                    const isCancelled = item.status === 'CANCELLED';
                    return (
                      <div
                        key={item.code}
                        className="p-4 rounded-2xl border border-slate-100 dark:border-slate-800/80 bg-slate-50/50 dark:bg-slate-800/40 hover:bg-slate-50 dark:hover:bg-slate-800/70 transition-all space-y-2"
                      >
                        <div className="flex items-start justify-between gap-3">
                          <h4 className="text-xs sm:text-sm font-bold text-slate-900 dark:text-white leading-snug">
                            {session.presentation.title}
                          </h4>
                          <span
                            className={`text-[10px] font-bold px-2 py-0.5 rounded-full shrink-0 border ${
                              isCancelled
                                ? 'bg-rose-500/10 text-rose-600 border-rose-500/20'
                                : 'bg-[#3EC4AB]/10 text-[#3EC4AB] border-[#3EC4AB]/20'
                            }`}
                          >
                            {isCancelled ? 'CANCELADA' : 'INSCRITO'}
                          </span>
                        </div>

                        <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-500 dark:text-slate-400">
                          <span className="flex items-center gap-1 font-medium">
                            <Calendar className="w-3.5 h-3.5 text-[#3EC4AB]" />
                            {session.timeBlock.date}
                          </span>
                          <span className="flex items-center gap-1 font-medium">
                            <Clock className="w-3.5 h-3.5 text-[#3EC4AB]" />
                            {session.timeBlock.startTime} - {session.timeBlock.endTime}
                          </span>
                          <span className="flex items-center gap-1">
                            <MapPin className="w-3.5 h-3.5 text-slate-400" />
                            {session.location.name}
                          </span>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
            )}

            {/* Tab: REFRIGERIOS */}
            {activeTab === 'refreshments' && (
              <div className="space-y-3">
                {refreshments.length === 0 ? (
                  <EmptyState message="No registras entrega de refrigerios hasta el momento." />
                ) : (
                  refreshments.map((item, index) => (
                    <div
                      key={item.code}
                      className="p-4 rounded-2xl border border-slate-100 dark:border-slate-800/80 bg-slate-50/50 dark:bg-slate-800/40 hover:bg-slate-50 dark:hover:bg-slate-800/70 transition-all flex items-center justify-between gap-3"
                    >
                      <div className="flex items-center gap-3">
                        <div className="p-2.5 rounded-xl bg-amber-500/10 text-amber-600 dark:text-amber-400">
                          <Coffee className="w-4 h-4" />
                        </div>
                        <div>
                          <p className="text-xs font-bold text-slate-900 dark:text-white">
                            Refrigerio #{refreshments.length - index}
                          </p>
                          <p className="text-[11px] text-slate-500 dark:text-slate-400">
                            Entregado: {formatDateTime(item.deliveredAt)}
                          </p>
                        </div>
                      </div>

                      <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 border border-emerald-500/20">
                        ENTREGADO
                      </span>
                    </div>
                  ))
                )}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

const EmptyState: React.FC<{ message: string }> = ({ message }) => (
  <div className="py-10 flex flex-col items-center justify-center text-center gap-2 text-slate-400">
    <div className="p-3 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-400">
      <Inbox className="w-6 h-6" />
    </div>
    <p className="text-xs font-medium max-w-xs text-slate-500 dark:text-slate-400">
      {message}
    </p>
  </div>
);
