import React, { useState, useEffect, useCallback } from 'react';
import { 
  UserPlus, 
  Search, 
  QrCode, 
  Building2, 
  RefreshCw, 
  CheckCircle2, 
  FileSpreadsheet,
  Users,
  AlertCircle,
  XCircle,
  ChevronLeft,
  ChevronRight,
  Filter,
  Pencil,
  Download,
  Loader2
} from 'lucide-react';
import { participantsApi } from '../api/participantsApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import { Congress } from '../../congresses/types/congressTypes';
import { ParticipantCongressResponse, ParticipantCongressStatus } from '../types/participantTypes';
import { ParticipantStatusBadge } from '../components/ParticipantStatusBadge';
import { RegisterParticipantModal } from '../components/RegisterParticipantModal';
import { EditParticipantModal } from '../components/EditParticipantModal';
import { CredentialModal } from '../components/CredentialModal';
import { useNavigate } from 'react-router-dom';

export const ParticipantsPage: React.FC = () => {
  const navigate = useNavigate();

  // Congresos
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');

  // Lista y Paginación
  const [participants, setParticipants] = useState<ParticipantCongressResponse[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [page, setPage] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(0);
  const [totalElements, setTotalElements] = useState<number>(0);

  // Filtros
  const [searchTerm, setSearchTerm] = useState<string>('');
  const [selectedStatus, setSelectedStatus] = useState<ParticipantCongressStatus | ''>('');
  const [isDownloadingQr, setIsDownloadingQr] = useState<boolean>(false);

  // Modales & Toast
  const [isRegisterModalOpen, setIsRegisterModalOpen] = useState(false);
  const [editingParticipant, setEditingParticipant] = useState<ParticipantCongressResponse | null>(null);
  const [credentialData, setCredentialData] = useState<ParticipantCongressResponse | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  const handleDownloadQrs = async () => {
    if (!selectedCongressCode) return;
    setIsDownloadingQr(true);
    try {
      const blob = await participantsApi.downloadQrZip(selectedCongressCode, selectedStatus || undefined);
      const acronym = congresses.find((c) => c.code === selectedCongressCode)?.acronym ?? 'congreso';
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `codigos-qr-${acronym}.zip`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
      showToast('Se descargó el ZIP con los códigos QR.');
    } catch {
      showToast('No se pudieron descargar los códigos QR. Intenta de nuevo.');
    } finally {
      setIsDownloadingQr(false);
    }
  };

  // 1. Cargar Congresos al montar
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

  // 2. Cargar Participantes del Congreso Seleccionado
  const fetchParticipants = useCallback(async () => {
    if (!selectedCongressCode) return;

    try {
      setIsLoading(true);
      const res = await participantsApi.getCongressParticipants(selectedCongressCode, {
        search: searchTerm.trim() || undefined,
        status: selectedStatus || undefined,
        page,
        size: 15,
      });

      setParticipants(res.content);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (err: any) {
      console.error('Error al obtener participantes del congreso:', err);
      showToast('Error al conectar con el servidor para obtener los participantes.');
    } fontally: {
      setIsLoading(false);
    }
  }, [selectedCongressCode, searchTerm, selectedStatus, page]);

  useEffect(() => {
    fetchParticipants();
  }, [fetchParticipants]);

  // Manejar cambio de estado de inscripción
  const handleUpdateStatus = async (registrationCode: string, newStatus: ParticipantCongressStatus) => {
    try {
      await participantsApi.updateParticipantStatus(selectedCongressCode, registrationCode, newStatus);
      showToast(`Estado del participante actualizado a "${newStatus}".`);
      fetchParticipants();
    } catch (err: any) {
      showToast('No se pudo actualizar el estado del participante.');
    }
  };

  const selectedCongress = congresses.find((c) => c.code === selectedCongressCode);

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Toast Notification */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle2 className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Header & Selector de Congreso */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <Users className="w-4 h-4" />
            <span>Padrón de Participantes UCSM</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Participantes Inscritos
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Búsqueda, gestión de estados de inscripción y emisión de credenciales QR.
          </p>
        </div>

        {/* Acciones e Selector de Congreso */}
        <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
          <div className="relative min-w-[240px]">
            <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <select
              value={selectedCongressCode}
              onChange={(e) => {
                setSelectedCongressCode(e.target.value);
                setPage(0);
              }}
              className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-bold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {congresses.map((c) => (
                <option key={c.code} value={c.code}>
                  [{c.acronym}] {c.name}
                </option>
              ))}
            </select>
          </div>

          <button 
            onClick={() => navigate('/participants/import')}
            className="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 text-white font-semibold text-xs rounded-xl shadow-sm transition-all flex items-center justify-center gap-2"
          >
            <FileSpreadsheet className="w-4 h-4 text-[#3EC4AB]" />
            <span>Importar Excel</span>
          </button>

          <button
            onClick={handleDownloadQrs}
            disabled={!selectedCongressCode || isDownloadingQr}
            title="Descarga un ZIP con el código QR de cada participante, con su nombre. Respeta el filtro de estado."
            className="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 text-white font-semibold text-xs rounded-xl shadow-sm transition-all flex items-center justify-center gap-2 disabled:opacity-50"
          >
            {isDownloadingQr ? (
              <Loader2 className="w-4 h-4 animate-spin text-[#3EC4AB]" />
            ) : (
              <Download className="w-4 h-4 text-[#3EC4AB]" />
            )}
            <span>{isDownloadingQr ? 'Preparando...' : 'Descargar QRs'}</span>
          </button>

          <button
            onClick={() => setIsRegisterModalOpen(true)}
            disabled={!selectedCongressCode}
            className="px-4 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold text-xs rounded-xl shadow-md flex items-center justify-center gap-2 transition-all disabled:opacity-50"
          >
            <UserPlus className="w-4 h-4" />
            <span>Registrar Individual</span>
          </button>
        </div>
      </div>

      {/* Tarjetas resumen */}
      <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Total Inscritos</span>
            <div className="text-2xl font-bold text-slate-900 dark:text-white mt-1">
              {totalElements}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
            <Users className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Registrados Activos</span>
            <div className="text-2xl font-bold text-emerald-600 dark:text-emerald-400 mt-1">
              {participants.filter(p => p.status === 'REGISTERED' || p.status === 'COMPLETED').length}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400">
            <CheckCircle2 className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Observados</span>
            <div className="text-2xl font-bold text-amber-600 dark:text-amber-400 mt-1">
              {participants.filter(p => p.status === 'OBSERVED').length}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-amber-50 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400">
            <AlertCircle className="w-5 h-5" />
          </div>
        </div>

        <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex items-center justify-between shadow-sm">
          <div>
            <span className="text-xs text-slate-400 font-medium">Cancelados / Suspendidos</span>
            <div className="text-2xl font-bold text-rose-500 mt-1">
              {participants.filter(p => p.status === 'CANCELLED' || p.status === 'SUSPENDED').length}
            </div>
          </div>
          <div className="p-3 rounded-xl bg-rose-50 dark:bg-rose-950/40 text-rose-500">
            <XCircle className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Barra de Filtros y Búsqueda */}
      <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-100 dark:border-slate-800 flex flex-col md:flex-row items-center justify-between gap-3 shadow-sm">
        {/* Input Búsqueda */}
        <div className="relative w-full md:w-96">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input 
            type="text" 
            value={searchTerm}
            onChange={(e) => {
              setSearchTerm(e.target.value);
              setPage(0);
            }}
            placeholder="Buscar por DNI, nombres, apellidos o correo..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        {/* Filtro Estado */}
        <div className="flex items-center gap-3 w-full md:w-auto">
          <div className="relative w-full sm:w-48">
            <Filter className="absolute left-3.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
            <select
              value={selectedStatus}
              onChange={(e) => {
                setSelectedStatus(e.target.value as ParticipantCongressStatus | '');
                setPage(0);
              }}
              className="w-full pl-9 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              <option value="">-- Todos los Estados --</option>
              <option value="REGISTERED">Inscrito / Registrado</option>
              <option value="OBSERVED">Observado</option>
              <option value="SUSPENDED">Suspendido</option>
              <option value="CANCELLED">Cancelado</option>
              <option value="COMPLETED">Completado</option>
            </select>
          </div>

          <button
            onClick={fetchParticipants}
            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-800 dark:hover:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors shrink-0"
            title="Recargar datos"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Tabla de Participantes */}
      <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 overflow-hidden shadow-sm">
        {isLoading ? (
          <div className="p-12 flex flex-col items-center justify-center min-h-[250px] gap-3">
            <div className="w-10 h-10 border-4 border-[#3EC4AB]/20 border-t-[#3EC4AB] rounded-full animate-spin" />
            <span className="text-xs text-slate-400 font-medium">Cargando participantes...</span>
          </div>
        ) : participants.length === 0 ? (
          <div className="p-12 text-center space-y-3">
            <div className="w-12 h-12 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400 flex items-center justify-center mx-auto">
              <Users className="w-6 h-6" />
            </div>
            <h4 className="text-sm font-semibold text-slate-800 dark:text-slate-200">
              No se encontraron participantes
            </h4>
            <p className="text-xs text-slate-400 max-w-sm mx-auto">
              No hay registros de participantes que coincidan con la búsqueda o filtro aplicado.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 dark:bg-slate-800/50 border-b border-slate-200 dark:border-slate-800 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="p-4">DNI / Doc</th>
                  <th className="p-4">Participante</th>
                  <th className="p-4">Correo</th>
                  <th className="p-4">Escuela Profesional</th>
                  <th className="p-4">Tipo</th>
                  <th className="p-4">Estado Inscripción</th>
                  <th className="p-4 text-right">Credencial / QR</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800 text-xs">
                {participants.map((pc) => (
                  <tr key={pc.code} className="hover:bg-slate-50/50 dark:hover:bg-slate-800/30 transition-colors">
                    <td className="p-4 font-mono font-bold text-slate-900 dark:text-white">
                      {pc.participant.documentNumber}
                    </td>
                    <td className="p-4">
                      <span className="font-bold text-slate-900 dark:text-white block">
                        {pc.participant.fullName}
                      </span>
                    </td>
                    <td className="p-4 text-slate-600 dark:text-slate-400 font-mono text-[11px]">
                      {pc.participant.email || '—'}
                    </td>
                    <td className="p-4 text-slate-600 dark:text-slate-400 font-medium">
                      [{pc.participant.professionalSchoolKey}]
                    </td>
                    <td className="p-4">
                      <span className="px-2 py-0.5 rounded-md bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 font-extrabold text-[10px]">
                        {pc.participant.participantType}
                      </span>
                    </td>
                    <td className="p-4">
                      <div className="flex items-center gap-2">
                        <ParticipantStatusBadge status={pc.status} />
                        <select
                          value={pc.status}
                          onChange={(e) => handleUpdateStatus(pc.code, e.target.value as ParticipantCongressStatus)}
                          className="bg-transparent text-[11px] text-slate-500 border border-slate-200 dark:border-slate-700 rounded-lg p-1 focus:outline-none focus:ring-1 focus:ring-[#3EC4AB]"
                        >
                          <option value="REGISTERED">Inscrito</option>
                          <option value="OBSERVED">Observado</option>
                          <option value="SUSPENDED">Suspendido</option>
                          <option value="CANCELLED">Cancelado</option>
                          <option value="COMPLETED">Completado</option>
                        </select>
                      </div>
                    </td>
                    <td className="p-4 text-right">
                      <div className="flex items-center justify-end gap-2">
                        <button
                          onClick={() => setEditingParticipant(pc)}
                          className="px-2.5 py-1.5 bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-slate-700 dark:text-slate-200 text-xs font-semibold rounded-xl transition-all flex items-center gap-1.5"
                          title="Editar información del participante"
                        >
                          <Pencil className="w-3.5 h-3.5" />
                          <span>Editar</span>
                        </button>
                        <button
                          onClick={() => setCredentialData(pc)}
                          className="px-3 py-1.5 bg-[#3EC4AB]/10 hover:bg-[#3EC4AB]/20 text-[#3EC4AB] text-xs font-bold rounded-xl transition-all flex items-center gap-1.5"
                        >
                          <QrCode className="w-3.5 h-3.5" />
                          <span>Ver Credencial</span>
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Paginador */}
        {totalPages > 1 && (
          <div className="px-6 py-4 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
            <span>
              Página <strong className="text-slate-800 dark:text-slate-200">{page + 1}</strong> de{' '}
              <strong className="text-slate-800 dark:text-slate-200">{totalPages}</strong> ({totalElements} participantes)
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

      {/* Modal de Inscripción Individual */}
      <RegisterParticipantModal
        isOpen={isRegisterModalOpen}
        onClose={() => setIsRegisterModalOpen(false)}
        congressCode={selectedCongressCode}
        congressName={selectedCongress?.name || ''}
        onSuccess={(msg) => {
          showToast(msg);
          fetchParticipants();
        }}
      />

      {/* Modal de Edición de Participante */}
      <EditParticipantModal
        isOpen={!!editingParticipant}
        onClose={() => setEditingParticipant(null)}
        participantItem={editingParticipant}
        onSuccess={(msg) => {
          showToast(msg);
          fetchParticipants();
        }}
      />

      {/* Modal Visualizador de Credencial / QR */}
      <CredentialModal
        isOpen={!!credentialData}
        onClose={() => setCredentialData(null)}
        data={credentialData}
      />
    </div>
  );
};
