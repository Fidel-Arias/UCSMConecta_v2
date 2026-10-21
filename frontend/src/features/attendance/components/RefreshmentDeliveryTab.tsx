import React, { useState, useEffect, useRef } from 'react';
import { Coffee, CheckCircle2, AlertCircle, Search, Camera, Info } from 'lucide-react';
import type { DataResponseCollaborator, ParticipantLookup } from '../types/attendanceTypes';
import { attendanceApi } from '../api/attendanceApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import type { Congress } from '../../congresses/types/congressTypes';
import { CameraQrScannerModal } from './CameraQrScannerModal';

export const RefreshmentDeliveryTab: React.FC = () => {
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState('');
  const [selectedCongress, setSelectedCongress] = useState<Congress | null>(null);

  const [documentInput, setDocumentInput] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isCameraOpen, setIsCameraOpen] = useState(false);

  const [lastResult, setLastResult] = useState<{
    success: boolean;
    message: string;
    participant?: ParticipantLookup | null;
    timestamp: string;
  } | null>(null);

  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    loadCongresses();
  }, []);

  useEffect(() => {
    if (selectedCongressCode) {
      const found = congresses.find((c) => c.code === selectedCongressCode) || null;
      setSelectedCongress(found);
    }
  }, [selectedCongressCode, congresses]);

  const loadCongresses = async () => {
    try {
      const list = await congressesApi.getAllCongresses();
      const activeList = list.filter((c) => c.isActive);
      setCongresses(activeList);
      if (activeList.length > 0) {
        setSelectedCongressCode(activeList[0].code);
        setSelectedCongress(activeList[0]);
      }
    } catch (e) {
      console.error('Error cargando congresos:', e);
    }
  };

  const handleDeliverRefreshment = async (inputVal?: string) => {
    const rawValue = (inputVal || documentInput).trim();
    if (!rawValue) return;

    setIsSubmitting(true);
    try {
      const participantInfo = await attendanceApi.lookupParticipantByDocument(rawValue);

      const res: DataResponseCollaborator = await attendanceApi.registrarRefrigerio({
        documentoParticipante: rawValue,
        congresoCod: selectedCongressCode || undefined,
      });

      const nowStr = new Date().toLocaleTimeString();

      if (res.error) {
        setLastResult({
          success: false,
          message: res.error,
          participant: participantInfo,
          timestamp: nowStr,
        });
      } else {
        setLastResult({
          success: true,
          message: res.success || `Refrigerio entregado exitosamente a DNI: ${rawValue}`,
          participant: participantInfo,
          timestamp: nowStr,
        });
        setDocumentInput('');
      }
    } catch (err: any) {
      console.error('Error al entregar refrigerio:', err);
      const msg = err.response?.data?.message || err.message || 'Error interno al registrar el refrigerio.';
      setLastResult({
        success: false,
        message: msg,
        timestamp: new Date().toLocaleTimeString(),
      });
    } finally {
      setIsSubmitting(false);
      if (inputRef.current) {
        inputRef.current.focus();
      }
    }
  };

  const handleFormSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    handleDeliverRefreshment();
  };

  const handleCameraScan = (code: string) => {
    setDocumentInput(code);
    handleDeliverRefreshment(code);
  };

  return (
    <div className="space-y-6">
      {/* Top Banner & Config */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="p-3 rounded-2xl bg-amber-500/10 text-amber-500">
            <Coffee className="w-6 h-6" />
          </div>
          <div>
            <h3 className="font-extrabold text-base text-slate-900 dark:text-white">
              Entrega y Control de Refrigerios
            </h3>
            <p className="text-xs text-slate-500">
              Valida las cuotas diarias y totales por congreso antes de entregar los vales.
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <label className="text-xs font-semibold text-slate-700 dark:text-slate-300">Congreso:</label>
          <select
            value={selectedCongressCode}
            onChange={(e) => setSelectedCongressCode(e.target.value)}
            className="px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-bold outline-none focus:ring-2 focus:ring-amber-500"
          >
            {congresses.map((c) => (
              <option key={c.code} value={c.code}>
                [{c.acronym}] {c.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Rules Notice */}
      {selectedCongress && (
        <div className="p-4 rounded-2xl bg-amber-500/10 border border-amber-500/20 text-amber-900 dark:text-amber-300 flex items-center justify-between text-xs gap-3">
          <div className="flex items-center gap-2">
            <Info className="w-4 h-4 text-amber-500 shrink-0" />
            <span>
              Límite Diario Permitido:{' '}
              <strong className="font-black">{selectedCongress.dailyRefreshmentLimit}</strong> | Máximo Total por
              Participante: <strong className="font-black">{selectedCongress.maxRefreshmentsAllowed}</strong>
            </span>
          </div>
        </div>
      )}

      {/* Delivery Input Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-4">
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm space-y-4">
            <div className="flex items-center justify-between">
              <h4 className="text-xs font-extrabold text-slate-400 uppercase tracking-wider">
                Lectura de Credencial o DNI
              </h4>

              <button
                type="button"
                onClick={() => setIsCameraOpen(true)}
                className="flex items-center gap-2 px-3 py-1.5 bg-slate-100 dark:bg-slate-800 hover:bg-amber-500/10 hover:text-amber-500 text-slate-700 dark:text-slate-300 rounded-2xl text-xs font-bold transition-all border border-slate-200 dark:border-slate-700"
              >
                <Camera className="w-4 h-4 text-amber-500" />
                <span>Usar Cámara</span>
              </button>
            </div>

            <form onSubmit={handleFormSubmit} className="space-y-3">
              <div className="relative">
                <Search className="w-5 h-5 absolute left-4 top-3.5 text-slate-400" />
                <input
                  ref={inputRef}
                  type="text"
                  value={documentInput}
                  onChange={(e) => setDocumentInput(e.target.value)}
                  placeholder="Escanea el QR o ingresa el DNI..."
                  className="w-full pl-12 pr-4 py-3.5 rounded-2xl border-2 border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/80 text-slate-900 dark:text-white font-mono text-base font-bold outline-none focus:border-amber-500 focus:ring-4 focus:ring-amber-500/10 transition-all"
                />
              </div>

              <button
                type="submit"
                disabled={isSubmitting || !documentInput.trim()}
                className="w-full py-3 bg-amber-500 text-slate-950 font-black text-sm rounded-2xl hover:bg-amber-500/90 transition-all shadow-lg shadow-amber-500/20 disabled:opacity-50 flex items-center justify-center gap-2"
              >
                <Coffee className="w-4 h-4" />
                <span>{isSubmitting ? 'Verificando...' : 'Entregar Refrigerio'}</span>
              </button>
            </form>
          </div>

          {/* Last Result Card */}
          {lastResult && (
            <div
              className={`p-6 rounded-3xl border shadow-xl animate-fade-in ${
                lastResult.success
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-900 dark:text-emerald-300'
                  : 'bg-rose-500/10 border-rose-500/30 text-rose-900 dark:text-rose-300'
              }`}
            >
              <div className="flex items-start gap-4">
                <div
                  className={`p-3 rounded-2xl shrink-0 ${
                    lastResult.success ? 'bg-emerald-500 text-slate-950' : 'bg-rose-500 text-white'
                  }`}
                >
                  {lastResult.success ? (
                    <CheckCircle2 className="w-6 h-6" />
                  ) : (
                    <AlertCircle className="w-6 h-6" />
                  )}
                </div>

                <div className="flex-1 space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-black uppercase tracking-wider">
                      {lastResult.success ? 'Entrega de Refrigerio Concedida' : 'Entrega Denegada / Error'}
                    </span>
                    <span className="text-[11px] opacity-75 font-mono">{lastResult.timestamp}</span>
                  </div>

                  <p className="text-sm font-extrabold">{lastResult.message}</p>

                  {lastResult.participant && (
                    <div className="pt-3 mt-3 border-t border-current/10 grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                      <div>
                        <span className="opacity-60 block text-[10px] uppercase font-bold">Participante</span>
                        <span className="font-bold">{lastResult.participant.fullName}</span>
                      </div>

                      <div>
                        <span className="opacity-60 block text-[10px] uppercase font-bold">Documento / DNI</span>
                        <span className="font-mono font-bold">{lastResult.participant.documentNumber}</span>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Camera Modal */}
      <CameraQrScannerModal
        isOpen={isCameraOpen}
        onClose={() => setIsCameraOpen(false)}
        onScan={handleCameraScan}
      />
    </div>
  );
};
