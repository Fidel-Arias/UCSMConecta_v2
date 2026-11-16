import React, { useState, useEffect, useCallback, useMemo } from 'react';
import {
  Calendar,
  Building2,
  Users,
  CheckCircle2,
  Download,
  Search,
  Coffee,
  Presentation,
  BarChart3,
  FileSpreadsheet,
  TrendingUp,
  RefreshCw,
  Clock,
  Layers,
  ChevronRight,
  UserCheck,
  Star
} from 'lucide-react';
import { congressesApi } from '../../congresses/api/congressesApi';
import { Congress } from '../../congresses/types/congressTypes';
import { reportsApi } from '../api/reportsApi';
import {
  ConferenceDayReportResponse,
  PresentationSessionReportResponse,
  RefreshmentReportResponse,
  VotesReportResponse,
  ParticipantAttendanceReportResponse,
} from '../types/reportTypes';
import { VotesReportPanel } from '../components/VotesReportPanel';
import { ParticipantAttendancePanel } from '../components/ParticipantAttendancePanel';

type ActiveTab = 'day' | 'session' | 'refreshment' | 'votes' | 'participant';

export const ReportsPage: React.FC = () => {
  // Congresos
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');

  // Pestaña Activa
  const [activeTab, setActiveTab] = useState<ActiveTab>('day');

  // Estados de datos
  const [dayReport, setDayReport] = useState<ConferenceDayReportResponse | null>(null);
  const [sessionReport, setSessionReport] = useState<PresentationSessionReportResponse | null>(null);
  const [refreshmentReport, setRefreshmentReport] = useState<RefreshmentReportResponse | null>(null);
  const [votesReport, setVotesReport] = useState<VotesReportResponse | null>(null);
  const [participantReport, setParticipantReport] = useState<ParticipantAttendanceReportResponse | null>(null);
  const [participantStatus, setParticipantStatus] = useState<string>('');

  // Filtros secundarios
  const [selectedDayCode, setSelectedDayCode] = useState<string>('');
  const [selectedSessionCode, setSelectedSessionCode] = useState<string>('');
  const [selectedRefreshmentStatus, setSelectedRefreshmentStatus] = useState<string>('');

  // Búsqueda en texto para la tabla
  const [searchTerm, setSearchTerm] = useState<string>('');

  // Estados de carga
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [isExporting, setIsExporting] = useState<boolean>(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  // 1. Cargar Congresos
  useEffect(() => {
    const loadCongresses = async () => {
      try {
        const data = await congressesApi.getAllCongresses();
        setCongresses(data);
        if (data.length > 0 && !selectedCongressCode) {
          setSelectedCongressCode(data[0].code);
        }
      } catch (err) {
        console.error('Error cargando congresos:', err);
      }
    };
    loadCongresses();
  }, []);

  // 2. Cargar reporte según la pestaña activa
  const fetchReportData = useCallback(async () => {
    if (!selectedCongressCode) return;
    setIsLoading(true);

    try {
      if (activeTab === 'day') {
        const data = await reportsApi.getConferenceDayReport(
          selectedCongressCode,
          selectedDayCode || undefined
        );
        setDayReport(data);
      } else if (activeTab === 'session') {
        const data = await reportsApi.getPresentationSessionReport(
          selectedCongressCode,
          selectedSessionCode || undefined
        );
        setSessionReport(data);
      } else if (activeTab === 'refreshment') {
        const data = await reportsApi.getRefreshmentReport(
          selectedCongressCode,
          selectedRefreshmentStatus || undefined
        );
        setRefreshmentReport(data);
      } else if (activeTab === 'votes') {
        setVotesReport(await reportsApi.getVotesReport(selectedCongressCode));
      } else if (activeTab === 'participant') {
        setParticipantReport(await reportsApi.getParticipantAttendanceReport(selectedCongressCode, participantStatus || undefined));
      }
    } catch (err) {
      console.error('Error al cargar reporte:', err);
      showToast('Error al obtener la información del reporte seleccionado.');
    } finally {
      setIsLoading(false);
    }
  }, [selectedCongressCode, activeTab, selectedDayCode, selectedSessionCode, selectedRefreshmentStatus, participantStatus]);

  useEffect(() => {
    fetchReportData();
  }, [fetchReportData]);

  // Reset filtros al cambiar de congreso
  const handleCongressChange = (code: string) => {
    setSelectedCongressCode(code);
    setSelectedDayCode('');
    setSelectedSessionCode('');
    setSelectedRefreshmentStatus('');
    setParticipantStatus('');
    setSearchTerm('');
  };

  // Exportar Excel
  const handleExportExcel = async () => {
    if (!selectedCongressCode) return;
    setIsExporting(true);
    try {
      if (activeTab === 'day') {
        await reportsApi.downloadConferenceDayExcel(selectedCongressCode, selectedDayCode || undefined);
      } else if (activeTab === 'session') {
        await reportsApi.downloadPresentationSessionExcel(selectedCongressCode, selectedSessionCode || undefined);
      } else if (activeTab === 'refreshment') {
        await reportsApi.downloadRefreshmentExcel(selectedCongressCode, selectedRefreshmentStatus || undefined);
      } else if (activeTab === 'votes') {
        await reportsApi.downloadVotesExcel(selectedCongressCode);
      } else if (activeTab === 'participant') {
        await reportsApi.downloadParticipantAttendanceExcel(selectedCongressCode, participantStatus || undefined);
      }
      showToast('¡Reporte Excel generado y descargado con éxito!');
    } catch (err) {
      console.error('Error al exportar a Excel:', err);
      showToast('Ocurrió un error al generar el archivo Excel.');
    } finally {
      setIsExporting(false);
    }
  };

  // Filtrado en memoria de registros
  const filteredDayAttendances = useMemo(() => {
    if (!dayReport?.attendances) return [];
    if (!searchTerm.trim()) return dayReport.attendances;
    const term = searchTerm.toLowerCase();
    return dayReport.attendances.filter(
      (a) =>
        a.participantDocumentNumber.toLowerCase().includes(term) ||
        a.participantFullName.toLowerCase().includes(term) ||
        a.presentationTitle.toLowerCase().includes(term) ||
        a.professionalSchool.toLowerCase().includes(term)
    );
  }, [dayReport, searchTerm]);

  const filteredSessionAttendances = useMemo(() => {
    if (!sessionReport?.attendances) return [];
    if (!searchTerm.trim()) return sessionReport.attendances;
    const term = searchTerm.toLowerCase();
    return sessionReport.attendances.filter(
      (a) =>
        a.participantDocumentNumber.toLowerCase().includes(term) ||
        a.participantFullName.toLowerCase().includes(term) ||
        a.presentationTitle.toLowerCase().includes(term) ||
        a.professionalSchool.toLowerCase().includes(term)
    );
  }, [sessionReport, searchTerm]);

  const filteredRefreshments = useMemo(() => {
    if (!refreshmentReport?.refreshments) return [];
    if (!searchTerm.trim()) return refreshmentReport.refreshments;
    const term = searchTerm.toLowerCase();
    return refreshmentReport.refreshments.filter(
      (r) =>
        r.participantDocumentNumber.toLowerCase().includes(term) ||
        r.participantFullName.toLowerCase().includes(term) ||
        r.professionalSchool.toLowerCase().includes(term)
    );
  }, [refreshmentReport, searchTerm]);

  const selectedCongress = congresses.find((c) => c.code === selectedCongressCode);

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-2xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle2 className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header Principal */}
      <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 sm:p-8 border border-slate-200 dark:border-slate-800 shadow-sm relative overflow-hidden">
        <div className="absolute top-0 right-0 w-96 h-96 bg-[#3EC4AB]/5 rounded-full blur-3xl pointer-events-none -mr-20 -mt-20" />

        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-6 relative z-10">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#3EC4AB]/10 text-[#3EC4AB] text-xs font-bold tracking-wide uppercase">
              <BarChart3 className="w-3.5 h-3.5" />
              <span>Analíticas y Métricas Oficiales</span>
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 dark:text-white tracking-tight">
              Reportes & Exportación
            </h1>
            <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400 max-w-2xl leading-relaxed">
              Supervisa la asistencia detallada por día de congreso, analiza la ocupación en cada sesión de ponencia y audita la entrega de refrigerios y revisa las votaciones que recibió cada ponencia.
            </p>
          </div>

          {/* Selector de Congreso */}
          <div className="bg-slate-50 dark:bg-slate-800/80 p-3.5 rounded-2xl border border-slate-200 dark:border-slate-700/60 min-w-[280px]">
            <label className="block text-[11px] font-bold uppercase tracking-wider text-slate-400 mb-1.5 flex items-center gap-1.5">
              <Building2 className="w-3.5 h-3.5 text-[#3EC4AB]" />
              <span>Congreso Activo</span>
            </label>
            <select
              value={selectedCongressCode}
              onChange={(e) => handleCongressChange(e.target.value)}
              className="w-full bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 text-slate-800 dark:text-slate-100 text-xs font-semibold rounded-xl px-3 py-2 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {congresses.map((cong) => (
                <option key={cong.code} value={cong.code}>
                  [{cong.acronym}] {cong.name}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Selector de Pestañas */}
      <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 dark:border-slate-800 pb-3">
        <button
          onClick={() => { setActiveTab('day'); setSearchTerm(''); }}
          className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all ${
            activeTab === 'day'
              ? 'bg-[#3EC4AB] text-white shadow-lg shadow-[#3EC4AB]/25'
              : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
          }`}
        >
          <Calendar className="w-4 h-4" />
          <span>1. Asistencia por Día</span>
        </button>

        <button
          onClick={() => { setActiveTab('session'); setSearchTerm(''); }}
          className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all ${
            activeTab === 'session'
              ? 'bg-[#3EC4AB] text-white shadow-lg shadow-[#3EC4AB]/25'
              : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
          }`}
        >
          <Presentation className="w-4 h-4" />
          <span>2. Asistencia por Sesión</span>
        </button>

        <button
          onClick={() => { setActiveTab('refreshment'); setSearchTerm(''); }}
          className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all ${
            activeTab === 'refreshment'
              ? 'bg-[#3EC4AB] text-white shadow-lg shadow-[#3EC4AB]/25'
              : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
          }`}
        >
          <Coffee className="w-4 h-4" />
          <span>3. Refrigerios Registrados</span>
        </button>

        <button
          onClick={() => { setActiveTab('votes'); setSearchTerm(''); }}
          className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all ${
            activeTab === 'votes'
              ? 'bg-[#3EC4AB] text-white shadow-lg shadow-[#3EC4AB]/25'
              : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
          }`}
        >
          <Star className="w-4 h-4" />
          <span>4. Votaciones por Ponencia</span>
        </button>

        <button
          onClick={() => { setActiveTab('participant'); setSearchTerm(''); }}
          className={`flex items-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition-all ${
            activeTab === 'participant'
              ? 'bg-[#3EC4AB] text-white shadow-lg shadow-[#3EC4AB]/25'
              : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 border border-slate-200 dark:border-slate-800'
          }`}
        >
          <Users className="w-4 h-4" />
          <span>5. Asistencias por Participante</span>
        </button>
      </div>

      {/* ===================== TAB 5: ASISTENCIAS POR PARTICIPANTE ===================== */}
      {activeTab === 'participant' && (
        <ParticipantAttendancePanel
          report={participantReport}
          isLoading={isLoading}
          isExporting={isExporting}
          searchTerm={searchTerm}
          onSearchChange={setSearchTerm}
          status={participantStatus}
          onStatusChange={setParticipantStatus}
          onRefresh={fetchReportData}
          onExport={handleExportExcel}
        />
      )}

      {/* ===================== TAB 4: VOTACIONES POR PONENCIA ===================== */}
      {activeTab === 'votes' && (
        <VotesReportPanel
          report={votesReport}
          isLoading={isLoading}
          isExporting={isExporting}
          searchTerm={searchTerm}
          onSearchChange={setSearchTerm}
          onRefresh={fetchReportData}
          onExport={handleExportExcel}
        />
      )}

      {/* ===================== TAB 1: ASISTENCIA POR DÍA ===================== */}
      {activeTab === 'day' && (
        <div className="space-y-6">
          {/* KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm relative overflow-hidden">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Total Asistencias
                  </span>
                  <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                    {dayReport?.totalAttendances ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 flex items-center justify-center">
                  <UserCheck className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Marcaciones con estado PRESENT</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm relative overflow-hidden">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Participantes Únicos
                  </span>
                  <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                    {dayReport?.totalUniqueParticipants ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-blue-50 dark:bg-blue-950/40 text-blue-600 flex items-center justify-center">
                  <Users className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Personas distintas que asistieron</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm relative overflow-hidden">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Días Registrados
                  </span>
                  <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                    {dayReport?.daysSummary.length ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-purple-50 dark:bg-purple-950/40 text-purple-600 flex items-center justify-center">
                  <Calendar className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Jornadas académicas del congreso</p>
            </div>
          </div>

          {/* Resumen por Jornada */}
          {dayReport && dayReport.daysSummary.length > 0 && (
            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm space-y-3">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 flex items-center gap-1.5">
                <Layers className="w-4 h-4 text-[#3EC4AB]" />
                <span>Desglose por Día de Conferencia</span>
              </h4>
              <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-3">
                {dayReport.daysSummary.map((ds) => (
                  <div
                    key={ds.dayCode}
                    onClick={() => setSelectedDayCode(selectedDayCode === ds.dayCode ? '' : ds.dayCode)}
                    className={`p-3.5 rounded-2xl border transition-all cursor-pointer ${
                      selectedDayCode === ds.dayCode
                        ? 'border-[#3EC4AB] bg-[#3EC4AB]/5 shadow-sm'
                        : 'border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700 bg-slate-50/50 dark:bg-slate-800/30'
                    }`}
                  >
                    <div className="flex items-center justify-between text-xs font-bold text-slate-800 dark:text-slate-100 mb-1">
                      <span>{ds.date}</span>
                      <ChevronRight className={`w-3.5 h-3.5 transition-transform ${selectedDayCode === ds.dayCode ? 'rotate-90 text-[#3EC4AB]' : 'text-slate-400'}`} />
                    </div>
                    <div className="flex items-center justify-between text-[11px] text-slate-500 dark:text-slate-400">
                      <span>Asistencias: <strong className="text-slate-800 dark:text-white font-mono">{ds.totalAttendances}</strong></span>
                      <span>Únicos: <strong className="text-slate-800 dark:text-white font-mono">{ds.uniqueParticipants}</strong></span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Barra de Filtros y Acciones */}
          <div className="flex flex-col sm:flex-row items-center justify-between gap-4">
            <div className="flex flex-1 items-center gap-3 w-full sm:w-auto">
              {/* Buscador */}
              <div className="relative flex-1 max-w-md">
                <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Buscar por DNI, nombre, ponencia..."
                  className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              {/* Selector de Día */}
              <select
                value={selectedDayCode}
                onChange={(e) => setSelectedDayCode(e.target.value)}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              >
                <option value="">-- Todos los Días --</option>
                {dayReport?.daysSummary.map((d) => (
                  <option key={d.dayCode} value={d.dayCode}>
                    Día: {d.date}
                  </option>
                ))}
              </select>

              <button
                onClick={fetchReportData}
                className="p-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
                title="Actualizar datos"
              >
                <RefreshCw className="w-4 h-4" />
              </button>
            </div>

            {/* Botón Exportar Excel */}
            <button
              onClick={handleExportExcel}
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

          {/* Tabla de Asistencia por Día */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm">
            {isLoading ? (
              <div className="p-16 flex flex-col items-center justify-center gap-3">
                <div className="w-8 h-8 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
                <span className="text-xs text-slate-400 font-medium">Cargando reporte de asistencia...</span>
              </div>
            ) : filteredDayAttendances.length === 0 ? (
              <div className="p-16 text-center space-y-2">
                <Users className="w-10 h-10 text-slate-400 mx-auto" />
                <h4 className="text-sm font-bold text-slate-800 dark:text-slate-200">
                  No se encontraron marcaciones de asistencia
                </h4>
                <p className="text-xs text-slate-400">
                  {searchTerm ? 'No hay registros que coincidan con la búsqueda.' : 'No hay asistencias registradas para el día o congreso seleccionado.'}
                </p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase text-slate-500">
                      <th className="p-4">DNI / Doc</th>
                      <th className="p-4">Participante</th>
                      <th className="p-4">Tipo</th>
                      <th className="p-4">Escuela</th>
                      <th className="p-4">Ponencia</th>
                      <th className="p-4">Fecha & Bloque</th>
                      <th className="p-4">Hora Marcación</th>
                      <th className="p-4">Estado</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {filteredDayAttendances.map((att) => (
                      <tr key={att.attendanceCode} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                        <td className="p-4 font-mono font-bold text-slate-900 dark:text-white">
                          {att.participantDocumentNumber}
                        </td>
                        <td className="p-4">
                          <span className="font-bold text-slate-900 dark:text-white block">
                            {att.participantFullName}
                          </span>
                          <span className="text-[11px] text-slate-400 block font-mono">
                            {att.participantEmail || '—'}
                          </span>
                        </td>
                        <td className="p-4">
                          <span className="px-2 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 font-extrabold text-[10px]">
                            {att.participantType}
                          </span>
                        </td>
                        <td className="p-4 text-slate-600 dark:text-slate-300 font-medium">
                          {att.professionalSchool}
                        </td>
                        <td className="p-4 text-slate-800 dark:text-slate-200 font-semibold max-w-xs truncate" title={att.presentationTitle}>
                          {att.presentationTitle}
                          <span className="text-[10px] text-slate-400 block">Sala: {att.locationName}</span>
                        </td>
                        <td className="p-4 text-slate-600 dark:text-slate-400">
                          <div className="font-semibold text-slate-900 dark:text-slate-100">{att.conferenceDayDate}</div>
                          <div className="text-[10px] text-slate-400 font-mono">{att.timeBlockFormatted}</div>
                        </td>
                        <td className="p-4 font-mono text-[11px] text-slate-600 dark:text-slate-400">
                          {new Date(att.attendedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
                        </td>
                        <td className="p-4">
                          <span className={`px-2.5 py-1 rounded-full text-[10px] font-black uppercase ${
                            att.status === 'PRESENT'
                              ? 'bg-emerald-50 dark:bg-emerald-950/50 text-emerald-600 dark:text-emerald-400'
                              : 'bg-red-50 dark:bg-red-950/50 text-red-600 dark:text-red-400'
                          }`}>
                            {att.status}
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
      )}

      {/* ===================== TAB 2: ASISTENCIA POR SESIÓN ===================== */}
      {activeTab === 'session' && (
        <div className="space-y-6">
          {/* KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Total Sesiones</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                {sessionReport?.totalSessions ?? 0}
              </h3>
              <p className="text-[10px] text-slate-400 mt-2">Ponencias programadas</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Inscripciones</span>
              <h3 className="text-2xl font-black text-slate-900 dark:text-white mt-1">
                {sessionReport?.totalRegistered ?? 0}
              </h3>
              <p className="text-[10px] text-slate-400 mt-2">Registros de participantes</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Asistencias Efectivas</span>
              <h3 className="text-2xl font-black text-emerald-600 dark:text-emerald-400 mt-1">
                {sessionReport?.totalAttended ?? 0}
              </h3>
              <p className="text-[10px] text-slate-400 mt-2">Marcaciones registradas</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">Tasa Global</span>
              <h3 className="text-2xl font-black text-[#3EC4AB] mt-1">
                {sessionReport && sessionReport.totalRegistered > 0
                  ? `${((sessionReport.totalAttended / sessionReport.totalRegistered) * 100).toFixed(1)}%`
                  : '0%'}
              </h3>
              <p className="text-[10px] text-slate-400 mt-2">Asistentes / Inscritos</p>
            </div>
          </div>

          {/* Resumen Comparativo de Sesiones */}
          {sessionReport && sessionReport.sessionsSummary.length > 0 && (
            <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm p-6 space-y-4">
              <div className="flex items-center justify-between">
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 flex items-center gap-2">
                  <TrendingUp className="w-4 h-4 text-[#3EC4AB]" />
                  <span>Resumen Comparativo de Asistencia por Ponencia</span>
                </h4>
              </div>

              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase text-slate-500">
                      <th className="p-3">Ponencia</th>
                      <th className="p-3">Ubicación / Sala</th>
                      <th className="p-3">Capacidad</th>
                      <th className="p-3">Fecha & Bloque</th>
                      <th className="p-3 text-right">Inscritos</th>
                      <th className="p-3 text-right">Asistentes</th>
                      <th className="p-3 text-right">% Asistencia</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {sessionReport.sessionsSummary.map((s) => (
                      <tr
                        key={s.sessionCode}
                        onClick={() => setSelectedSessionCode(selectedSessionCode === s.sessionCode ? '' : s.sessionCode)}
                        className={`hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors cursor-pointer ${
                          selectedSessionCode === s.sessionCode ? 'bg-[#3EC4AB]/5' : ''
                        }`}
                      >
                        <td className="p-3 font-bold text-slate-900 dark:text-white max-w-sm truncate" title={s.presentationTitle}>
                          {s.presentationTitle}
                        </td>
                        <td className="p-3 text-slate-600 dark:text-slate-300 font-medium">{s.locationName}</td>
                        <td className="p-3 font-mono text-slate-500">{s.locationCapacity ?? '—'}</td>
                        <td className="p-3 text-slate-600 dark:text-slate-400">
                          <span>{s.conferenceDayDate}</span> <span className="font-mono text-[11px]">({s.timeBlockFormatted})</span>
                        </td>
                        <td className="p-3 text-right font-mono font-bold text-slate-700 dark:text-slate-300">
                          {s.registeredCount}
                        </td>
                        <td className="p-3 text-right font-mono font-bold text-emerald-600 dark:text-emerald-400">
                          {s.attendedCount}
                        </td>
                        <td className="p-3 text-right">
                          <span className={`px-2 py-0.5 rounded-lg text-xs font-black ${
                            s.attendanceRatePercent >= 75
                              ? 'bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600'
                              : s.attendanceRatePercent >= 40
                              ? 'bg-amber-50 dark:bg-amber-950/40 text-amber-600'
                              : 'bg-red-50 dark:bg-red-950/40 text-red-600'
                          }`}>
                            {s.attendanceRatePercent.toFixed(1)}%
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Barra de Filtros y Acciones */}
          <div className="flex flex-col sm:flex-row items-center justify-between gap-4">
            <div className="flex flex-1 items-center gap-3 w-full sm:w-auto">
              <div className="relative flex-1 max-w-md">
                <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Buscar asistentes por DNI, nombre..."
                  className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              <select
                value={selectedSessionCode}
                onChange={(e) => setSelectedSessionCode(e.target.value)}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] max-w-xs truncate"
              >
                <option value="">-- Todas las Sesiones --</option>
                {sessionReport?.sessionsSummary.map((s) => (
                  <option key={s.sessionCode} value={s.sessionCode}>
                    {s.presentationTitle} ({s.timeBlockFormatted})
                  </option>
                ))}
              </select>

              <button
                onClick={fetchReportData}
                className="p-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
                title="Actualizar datos"
              >
                <RefreshCw className="w-4 h-4" />
              </button>
            </div>

            <button
              onClick={handleExportExcel}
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

          {/* Tabla de Asistentes a la Sesión */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm">
            {isLoading ? (
              <div className="p-16 flex flex-col items-center justify-center gap-3">
                <div className="w-8 h-8 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
                <span className="text-xs text-slate-400 font-medium">Cargando asistentes de sesiones...</span>
              </div>
            ) : filteredSessionAttendances.length === 0 ? (
              <div className="p-16 text-center space-y-2">
                <Presentation className="w-10 h-10 text-slate-400 mx-auto" />
                <h4 className="text-sm font-bold text-slate-800 dark:text-slate-200">
                  No se encontraron asistentes para la selección
                </h4>
                <p className="text-xs text-slate-400">
                  {searchTerm ? 'No hay registros que coincidan con la búsqueda.' : 'No hay asistencias registradas en esta sesión.'}
                </p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase text-slate-500">
                      <th className="p-4">DNI / Doc</th>
                      <th className="p-4">Participante</th>
                      <th className="p-4">Tipo</th>
                      <th className="p-4">Escuela</th>
                      <th className="p-4">Ponencia Asistida</th>
                      <th className="p-4">Hora Marcación</th>
                      <th className="p-4">Estado</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {filteredSessionAttendances.map((att) => (
                      <tr key={att.attendanceCode} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                        <td className="p-4 font-mono font-bold text-slate-900 dark:text-white">
                          {att.participantDocumentNumber}
                        </td>
                        <td className="p-4">
                          <span className="font-bold text-slate-900 dark:text-white block">
                            {att.participantFullName}
                          </span>
                          <span className="text-[11px] text-slate-400 block font-mono">
                            {att.participantEmail || '—'}
                          </span>
                        </td>
                        <td className="p-4">
                          <span className="px-2 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 font-extrabold text-[10px]">
                            {att.participantType}
                          </span>
                        </td>
                        <td className="p-4 text-slate-600 dark:text-slate-300 font-medium">
                          {att.professionalSchool}
                        </td>
                        <td className="p-4 text-slate-800 dark:text-slate-200 font-semibold max-w-xs truncate" title={att.presentationTitle}>
                          {att.presentationTitle}
                        </td>
                        <td className="p-4 font-mono text-[11px] text-slate-600 dark:text-slate-400">
                          {new Date(att.attendedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
                        </td>
                        <td className="p-4">
                          <span className={`px-2.5 py-1 rounded-full text-[10px] font-black uppercase ${
                            att.status === 'PRESENT'
                              ? 'bg-emerald-50 dark:bg-emerald-950/50 text-emerald-600 dark:text-emerald-400'
                              : 'bg-red-50 dark:bg-red-950/50 text-red-600 dark:text-red-400'
                          }`}>
                            {att.status}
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
      )}

      {/* ===================== TAB 3: REFRIGERIOS REGISTRADOS ===================== */}
      {activeTab === 'refreshment' && (
        <div className="space-y-6">
          {/* KPI Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Refrigerios Entregados
                  </span>
                  <h3 className="text-2xl font-black text-emerald-600 dark:text-emerald-400 mt-1">
                    {refreshmentReport?.totalDelivered ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 flex items-center justify-center">
                  <Coffee className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Estado DELIVERED</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Refrigerios Cancelados
                  </span>
                  <h3 className="text-2xl font-black text-red-600 dark:text-red-400 mt-1">
                    {refreshmentReport?.totalCancelled ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-red-50 dark:bg-red-950/40 text-red-600 flex items-center justify-center">
                  <Coffee className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Estado CANCELLED</p>
            </div>

            <div className="bg-white dark:bg-slate-900 p-5 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-sm">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                    Beneficiarios Únicos
                  </span>
                  <h3 className="text-2xl font-black text-[#3EC4AB] mt-1">
                    {refreshmentReport?.uniqueBeneficiaries ?? 0}
                  </h3>
                </div>
                <div className="w-12 h-12 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB] flex items-center justify-center">
                  <Users className="w-6 h-6" />
                </div>
              </div>
              <p className="text-[10px] text-slate-400 mt-2">Participantes que recibieron refrigerio</p>
            </div>
          </div>

          {/* Barra de Filtros y Acciones */}
          <div className="flex flex-col sm:flex-row items-center justify-between gap-4">
            <div className="flex flex-1 items-center gap-3 w-full sm:w-auto">
              <div className="relative flex-1 max-w-md">
                <Search className="w-4 h-4 absolute left-3.5 top-3 text-slate-400" />
                <input
                  type="text"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Buscar beneficiario por DNI, nombre, escuela..."
                  className="w-full pl-10 pr-4 py-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-xs text-slate-800 dark:text-slate-200 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              <select
                value={selectedRefreshmentStatus}
                onChange={(e) => setSelectedRefreshmentStatus(e.target.value)}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-slate-800 dark:text-slate-200 text-xs font-medium rounded-2xl px-3 py-2.5 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              >
                <option value="">-- Todos los Estados --</option>
                <option value="DELIVERED">Entregados (DELIVERED)</option>
                <option value="CANCELLED">Cancelados (CANCELLED)</option>
              </select>

              <button
                onClick={fetchReportData}
                className="p-2.5 rounded-2xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500 transition-colors"
                title="Actualizar datos"
              >
                <RefreshCw className="w-4 h-4" />
              </button>
            </div>

            <button
              onClick={handleExportExcel}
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

          {/* Tabla de Refrigerios */}
          <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm">
            {isLoading ? (
              <div className="p-16 flex flex-col items-center justify-center gap-3">
                <div className="w-8 h-8 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
                <span className="text-xs text-slate-400 font-medium">Cargando reporte de refrigerios...</span>
              </div>
            ) : filteredRefreshments.length === 0 ? (
              <div className="p-16 text-center space-y-2">
                <Coffee className="w-10 h-10 text-slate-400 mx-auto" />
                <h4 className="text-sm font-bold text-slate-800 dark:text-slate-200">
                  No se encontraron entregas de refrigerio
                </h4>
                <p className="text-xs text-slate-400">
                  {searchTerm ? 'No hay registros que coincidan con la búsqueda.' : 'No hay refrigerios registrados para el filtro aplicado.'}
                </p>
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase text-slate-500">
                      <th className="p-4">DNI / Doc</th>
                      <th className="p-4">Participante</th>
                      <th className="p-4">Tipo</th>
                      <th className="p-4">Escuela Profesional</th>
                      <th className="p-4">Fecha & Hora de Entrega</th>
                      <th className="p-4">Estado</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {filteredRefreshments.map((ref) => (
                      <tr key={ref.refreshmentCode} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                        <td className="p-4 font-mono font-bold text-slate-900 dark:text-white">
                          {ref.participantDocumentNumber}
                        </td>
                        <td className="p-4">
                          <span className="font-bold text-slate-900 dark:text-white block">
                            {ref.participantFullName}
                          </span>
                          <span className="text-[11px] text-slate-400 block font-mono">
                            {ref.participantEmail || '—'}
                          </span>
                        </td>
                        <td className="p-4">
                          <span className="px-2 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 font-extrabold text-[10px]">
                            {ref.participantType}
                          </span>
                        </td>
                        <td className="p-4 text-slate-600 dark:text-slate-300 font-medium">
                          {ref.professionalSchool}
                        </td>
                        <td className="p-4 font-mono text-[11px] text-slate-600 dark:text-slate-400">
                          {new Date(ref.deliveredAt).toLocaleString([], {
                            year: 'numeric',
                            month: '2-digit',
                            day: '2-digit',
                            hour: '2-digit',
                            minute: '2-digit',
                            second: '2-digit'
                          })}
                        </td>
                        <td className="p-4">
                          <span className={`px-2.5 py-1 rounded-full text-[10px] font-black uppercase ${
                            ref.status === 'DELIVERED'
                              ? 'bg-emerald-50 dark:bg-emerald-950/50 text-emerald-600 dark:text-emerald-400'
                              : 'bg-red-50 dark:bg-red-950/50 text-red-600 dark:text-red-400'
                          }`}>
                            {ref.status}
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
      )}
    </div>
  );
};
