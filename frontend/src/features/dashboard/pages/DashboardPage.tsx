import React, { useState, useEffect } from 'react';
import { 
  Calendar, 
  Users, 
  CheckCircle2, 
  TrendingUp, 
  Presentation, 
  Building2, 
  ShieldCheck, 
  MapPin, 
  FileSpreadsheet, 
  ArrowRight, 
  RefreshCw, 
  Clock, 
  UserCheck, 
  Award,
  Sparkles
} from 'lucide-react';
import { useAuthStore } from '../../../store/useAuthStore';
import { congressesApi } from '../../congresses/api/congressesApi';
import { sessionsApi } from '../../sessions/api/sessionsApi';
import { participantsApi } from '../../participants/api/participantsApi';
import { auditApi } from '../../audit/api/auditApi';
import { Congress } from '../../congresses/types/congressTypes';
import { AuditLogResponse } from '../../audit/types/auditTypes';
import { useNavigate } from 'react-router-dom';

export const DashboardPage: React.FC = () => {
  const navigate = useNavigate();
  const { user } = useAuthStore();

  const [isLoading, setIsLoading] = useState(true);
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');
  
  // Real Metrics
  const [activeCongressCount, setActiveCongressCount] = useState<number>(0);
  const [totalParticipants, setTotalParticipants] = useState<number>(0);
  const [activeLocationsCount, setActiveLocationsCount] = useState<number>(0);
  const [totalSessionsCount, setTotalSessionsCount] = useState<number>(0);

  // Recent Audit Stream
  const [recentLogs, setRecentLogs] = useState<AuditLogResponse[]>([]);

  useEffect(() => {
    loadDashboardData();
  }, []);

  useEffect(() => {
    if (selectedCongressCode) {
      loadCongressSpecificStats(selectedCongressCode);
    }
  }, [selectedCongressCode]);

  const loadDashboardData = async () => {
    try {
      setIsLoading(true);

      // 1. Obtener Congresos
      const congressList = await congressesApi.getAllCongresses();
      const activeCongresses = congressList.filter((c) => c.isActive !== false);
      setCongresses(congressList);
      setActiveCongressCount(activeCongresses.length);

      const defaultCode = activeCongresses.length > 0 ? activeCongresses[0].code : congressList[0]?.code || '';
      setSelectedCongressCode(defaultCode);

      // 2. Obtener Ubicaciones / Aulas
      const locationsRes = await sessionsApi.getLocations(true);
      setActiveLocationsCount(locationsRes.content.length);

      // 3. Obtener Actividad Reciente de Auditoría
      try {
        const auditRes = await auditApi.getAuditLogs({ size: 5 });
        setRecentLogs(auditRes.content);
      } catch (e) {
        console.error('Error cargando auditoría en dashboard:', e);
      }

    } catch (e) {
      console.error('Error cargando datos del dashboard:', e);
    } finally {
      setIsLoading(false);
    }
  };

  const loadCongressSpecificStats = async (congressCode: string) => {
    try {
      const [participantsRes, sessionsRes] = await Promise.all([
        participantsApi.getCongressParticipants(congressCode, { size: 1 }),
        sessionsApi.getPresentationSessions(congressCode),
      ]);

      setTotalParticipants(participantsRes.totalElements);
      setTotalSessionsCount(sessionsRes.totalElements);
    } catch (e) {
      console.error('Error cargando estadísticas específicas del congreso:', e);
    }
  };

  const currentDateFormatted = new Date().toLocaleDateString('es-PE', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });

  const selectedCongress = congresses.find((c) => c.code === selectedCongressCode);

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      {/* Welcome Banner Header */}
      <div className="p-8 rounded-3xl bg-gradient-to-r from-slate-900 via-slate-800 to-slate-900 text-white border border-slate-800 shadow-2xl relative overflow-hidden">
        <div className="absolute right-0 top-0 bottom-0 w-96 bg-[#3EC4AB]/5 rounded-full blur-3xl pointer-events-none" />
        
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-6 relative z-10">
          <div className="space-y-2">
            <div className="flex items-center gap-2 text-xs font-bold text-[#3EC4AB] tracking-wider uppercase">
              <Sparkles className="w-4 h-4" />
              <span>Universidad Católica de Santa María • UCSMConecta v2</span>
            </div>
            <h1 className="text-3xl font-black tracking-tight text-white">
              ¡Bienvenido de nuevo, {user?.fullName || 'Administrador'}!
            </h1>
            <p className="text-xs text-slate-300 max-w-xl leading-relaxed">
              Panel ejecutivo de gestión, control de aforo en tiempo real, inscripciones y trazabilidad de eventos institucionales.
            </p>
          </div>

          <div className="flex flex-col items-end justify-center bg-white/5 p-4 rounded-2xl border border-white/10 shrink-0">
            <span className="text-[11px] font-mono text-slate-400 uppercase font-semibold">Fecha Actual</span>
            <span className="text-sm font-extrabold capitalize text-emerald-400 mt-0.5">{currentDateFormatted}</span>
            <span className="text-[10px] text-slate-400 font-mono mt-1">Zona Horaria: America/Lima (GMT-5)</span>
          </div>
        </div>
      </div>

      {/* Metrics Cards Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Card 1: Congresos */}
        <div className="p-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Congresos Activos</span>
            <div className="p-3 rounded-2xl bg-emerald-500/10 text-emerald-500">
              <Calendar className="w-5 h-5" />
            </div>
          </div>
          <div className="flex items-baseline gap-2">
            <span className="text-3xl font-black text-slate-900 dark:text-white">
              {isLoading ? '...' : activeCongressCount}
            </span>
            <span className="text-xs text-slate-400 font-bold">de {congresses.length} totales</span>
          </div>
          <div className="text-[11px] text-emerald-600 dark:text-emerald-400 font-bold flex items-center gap-1">
            <TrendingUp className="w-3.5 h-3.5" />
            <span>Sistema Multicongreso Habilitado</span>
          </div>
        </div>

        {/* Card 2: Participantes */}
        <div className="p-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Inscritos en Congreso</span>
            <div className="p-3 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Users className="w-5 h-5" />
            </div>
          </div>
          <div className="flex items-baseline gap-2">
            <span className="text-3xl font-black text-slate-900 dark:text-white">
              {isLoading ? '...' : totalParticipants.toLocaleString('es-PE')}
            </span>
            <span className="text-xs text-slate-400 font-bold">participantes</span>
          </div>
          <div className="text-[11px] text-[#3EC4AB] font-bold flex items-center gap-1">
            <UserCheck className="w-3.5 h-3.5" />
            <span>{selectedCongress ? `[${selectedCongress.acronym}]` : 'Seleccionado'}</span>
          </div>
        </div>

        {/* Card 3: Ponencias Programadas */}
        <div className="p-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Ponencias Programadas</span>
            <div className="p-3 rounded-2xl bg-indigo-500/10 text-indigo-500">
              <Presentation className="w-5 h-5" />
            </div>
          </div>
          <div className="flex items-baseline gap-2">
            <span className="text-3xl font-black text-slate-900 dark:text-white">
              {isLoading ? '...' : totalSessionsCount}
            </span>
            <span className="text-xs text-slate-400 font-bold">sesiones</span>
          </div>
          <div className="text-[11px] text-indigo-500 font-bold flex items-center gap-1">
            <Clock className="w-3.5 h-3.5" />
            <span>Por Bloques Horarios</span>
          </div>
        </div>

        {/* Card 4: Aulas Configuradas */}
        <div className="p-5 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">Aulas / Ubicaciones</span>
            <div className="p-3 rounded-2xl bg-blue-500/10 text-blue-500">
              <MapPin className="w-5 h-5" />
            </div>
          </div>
          <div className="flex items-baseline gap-2">
            <span className="text-3xl font-black text-slate-900 dark:text-white">
              {isLoading ? '...' : activeLocationsCount}
            </span>
            <span className="text-xs text-slate-400 font-bold">aulas activas</span>
          </div>
          <div className="text-[11px] text-blue-500 font-bold flex items-center gap-1">
            <CheckCircle2 className="w-3.5 h-3.5" />
            <span>Monitoreo de Aforo Activo</span>
          </div>
        </div>
      </div>

      {/* Main Two-Column Content Section */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column (2 cols): Congresos Destacados & Accesos Rápidos */}
        <div className="lg:col-span-2 space-y-6">
          {/* Card Congresos Activos */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Building2 className="w-5 h-5 text-[#3EC4AB]" />
                <h3 className="font-black text-base text-slate-900 dark:text-white">
                  Congresos Académicos Registrados ({congresses.length})
                </h3>
              </div>

              <button
                onClick={() => navigate('/congresses')}
                className="text-xs font-bold text-[#3EC4AB] hover:underline flex items-center gap-1"
              >
                <span>Ver Todos los Congresos</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>

            {/* List of Congresses */}
            <div className="space-y-3">
              {congresses.map((c) => {
                const sKey = c.professionalSchool?.schoolKey || (c as any).professionalSchoolKey || 'EPIS';
                const isCurrent = c.code === selectedCongressCode;
                return (
                  <div
                    key={c.code}
                    onClick={() => setSelectedCongressCode(c.code)}
                    className={`p-4 rounded-2xl border transition-all cursor-pointer flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                      isCurrent
                        ? 'bg-[#3EC4AB]/5 border-[#3EC4AB]/30 shadow-sm'
                        : 'bg-slate-50/50 dark:bg-slate-800/30 border-slate-100 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <span className="px-2 py-0.5 rounded-md bg-[#3EC4AB]/10 text-[#3EC4AB] font-mono font-black text-[10px]">
                          [{c.acronym}]
                        </span>
                        <span className="font-extrabold text-sm text-slate-900 dark:text-white">
                          {c.name}
                        </span>
                      </div>

                      <div className="flex items-center gap-3 text-xs text-slate-500 font-medium">
                        <span>Escuela: <strong>{sKey}</strong></span>
                        <span>•</span>
                        <span>Del {c.startDate} al {c.endDate}</span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          navigate('/participants');
                        }}
                        className="px-3 py-1.5 bg-slate-200 dark:bg-slate-700 hover:bg-[#3EC4AB]/20 hover:text-[#3EC4AB] text-slate-800 dark:text-slate-200 text-xs font-bold rounded-xl transition-all"
                      >
                        Participantes
                      </button>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          navigate('/attendance');
                        }}
                        className="px-3 py-1.5 bg-[#3EC4AB] text-slate-950 font-extrabold text-xs rounded-xl shadow-sm hover:bg-[#34b099] transition-all"
                      >
                        Asistencia
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Quick Actions Panel */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-sm space-y-4">
            <h3 className="font-black text-sm uppercase tracking-wider text-slate-400">
              Accesos Rápidos de Administración
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <button
                onClick={() => navigate('/participants/import')}
                className="p-4 rounded-2xl bg-slate-50 dark:bg-slate-800/60 hover:bg-[#3EC4AB]/10 text-left transition-all border border-slate-200 dark:border-slate-800 group space-y-2"
              >
                <div className="p-2.5 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB] w-fit">
                  <FileSpreadsheet className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="font-bold text-xs text-slate-900 dark:text-white group-hover:text-[#3EC4AB]">
                    Importación Excel
                  </h4>
                  <p className="text-[11px] text-slate-400 mt-0.5">Carga masiva de participantes .xlsx</p>
                </div>
              </button>

              <button
                onClick={() => navigate('/attendance')}
                className="p-4 rounded-2xl bg-slate-50 dark:bg-slate-800/60 hover:bg-[#3EC4AB]/10 text-left transition-all border border-slate-200 dark:border-slate-800 group space-y-2"
              >
                <div className="p-2.5 rounded-xl bg-emerald-500/10 text-emerald-500 w-fit">
                  <CheckCircle2 className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="font-bold text-xs text-slate-900 dark:text-white group-hover:text-emerald-500">
                    Control Asistencia & QR
                  </h4>
                  <p className="text-[11px] text-slate-400 mt-0.5">Escáner WebRTC y aforo en vivo</p>
                </div>
              </button>

              <button
                onClick={() => navigate('/locations')}
                className="p-4 rounded-2xl bg-slate-50 dark:bg-slate-800/60 hover:bg-[#3EC4AB]/10 text-left transition-all border border-slate-200 dark:border-slate-800 group space-y-2"
              >
                <div className="p-2.5 rounded-xl bg-indigo-500/10 text-indigo-500 w-fit">
                  <MapPin className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="font-bold text-xs text-slate-900 dark:text-white group-hover:text-indigo-500">
                    Gestión de Aulas
                  </h4>
                  <p className="text-[11px] text-slate-400 mt-0.5">Crear, editar y activar ubicaciones</p>
                </div>
              </button>
            </div>
          </div>
        </div>

        {/* Right Column (1 col): Recent Audit Activity Feed */}
        <div className="space-y-6">
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <ShieldCheck className="w-5 h-5 text-[#3EC4AB]" />
                <h3 className="font-black text-sm text-slate-900 dark:text-white">
                  Actividad Reciente del Sistema
                </h3>
              </div>
              <button
                onClick={() => navigate('/audit')}
                className="text-[11px] font-bold text-[#3EC4AB] hover:underline"
              >
                Ver Todo &rarr;
              </button>
            </div>

            {recentLogs.length === 0 ? (
              <div className="py-8 text-center text-xs text-slate-400 italic">
                Sin eventos de auditoría recientes.
              </div>
            ) : (
              <div className="space-y-3">
                {recentLogs.map((log) => (
                  <div
                    key={log.id}
                    onClick={() => navigate('/audit')}
                    className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700 transition-all cursor-pointer space-y-1"
                  >
                    <div className="flex items-center justify-between">
                      <span className="px-2 py-0.5 rounded-md bg-[#3EC4AB]/10 text-[#3EC4AB] text-[10px] font-black uppercase tracking-wider font-mono">
                        {log.action}
                      </span>
                      <span className="text-[10px] text-slate-400 font-mono">
                        {new Date(log.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </span>
                    </div>

                    <p className="text-xs font-bold text-slate-800 dark:text-slate-200 line-clamp-1">
                      {log.userFullName || 'Sistema Autómata'}
                    </p>

                    <p className="text-[11px] text-slate-500 line-clamp-1">
                      Entidad: {log.entityType} {log.entityId ? `#${log.entityId}` : ''}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
