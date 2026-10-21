import React, { useState } from 'react';
import { 
  QrCode, 
  Maximize2, 
  Download, 
  Loader2, 
  AlertCircle, 
  X, 
  ShieldCheck,
  CheckCircle2,
  Sparkles
} from 'lucide-react';
import type { MeProfileResponse, MeCongressResponse } from '../../types/portalTypes';

interface QrCredentialCardProps {
  qrBlobUrl: string | null;
  isLoadingQr: boolean;
  qrError: boolean;
  profile: MeProfileResponse;
  activeCongress: MeCongressResponse | null;
  onRetryQr: () => void;
}

export const QrCredentialCard: React.FC<QrCredentialCardProps> = ({
  qrBlobUrl,
  isLoadingQr,
  qrError,
  profile,
  activeCongress,
  onRetryQr,
}) => {
  const [showZoomModal, setShowZoomModal] = useState(false);

  const handleDownloadQr = () => {
    if (!qrBlobUrl) return;
    const link = document.createElement('a');
    link.href = qrBlobUrl;
    link.download = `QR_UCSMConecta_${profile.person.documentNumber}.png`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-6 sm:p-7 shadow-xs space-y-6">
      
      {/* Header */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <div className="p-2.5 rounded-2xl bg-[#3EC4AB]/15 text-[#3EC4AB]">
            <QrCode className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-base sm:text-lg font-black text-slate-900 dark:text-white tracking-tight flex items-center gap-2">
              Credencial Digital QR
              <span className="inline-flex items-center gap-1 text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                <ShieldCheck className="w-3 h-3" /> Válido
              </span>
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Presenta este código en los puntos de control de asistencia y refrigerio
            </p>
          </div>
        </div>

        {qrBlobUrl && (
          <button
            onClick={handleDownloadQr}
            className="p-2.5 text-slate-500 hover:text-[#3EC4AB] hover:bg-slate-100 dark:hover:bg-slate-800 rounded-2xl transition-colors cursor-pointer"
            title="Descargar QR"
          >
            <Download className="w-5 h-5" />
          </button>
        )}
      </div>

      {/* QR Container */}
      <div className="flex flex-col items-center justify-center">
        <div className="relative group p-4 sm:p-5 rounded-3xl bg-white border-2 border-dashed border-[#3EC4AB]/30 shadow-sm flex items-center justify-center min-w-[220px] min-h-[220px]">
          {isLoadingQr && (
            <div className="flex flex-col items-center gap-2 text-slate-400">
              <Loader2 className="w-8 h-8 animate-spin text-[#3EC4AB]" />
              <span className="text-xs font-semibold">Cargando credencial QR...</span>
            </div>
          )}

          {qrError && !isLoadingQr && (
            <div className="flex flex-col items-center gap-2 text-center p-4 max-w-[200px]">
              <AlertCircle className="w-8 h-8 text-rose-500" />
              <span className="text-xs font-semibold text-rose-600 dark:text-rose-400">
                No se pudo cargar la credencial
              </span>
              <button
                onClick={onRetryQr}
                className="mt-1 px-3 py-1.5 text-xs font-bold bg-slate-100 dark:bg-slate-800 hover:bg-slate-200 text-slate-700 dark:text-slate-300 rounded-xl transition-all cursor-pointer"
              >
                Reintentar
              </button>
            </div>
          )}

          {qrBlobUrl && !isLoadingQr && !qrError && (
            <>
              <img
                src={qrBlobUrl}
                alt={`Código QR de ${profile.person.fullName}`}
                className="w-48 h-48 sm:w-56 sm:h-56 object-contain rounded-xl cursor-pointer transition-transform group-hover:scale-105"
                onClick={() => setShowZoomModal(true)}
              />
              <button
                onClick={() => setShowZoomModal(true)}
                className="absolute inset-0 bg-slate-900/40 backdrop-blur-[2px] opacity-0 group-hover:opacity-100 transition-opacity rounded-3xl flex flex-col items-center justify-center text-white font-bold text-xs gap-1.5 cursor-pointer"
              >
                <Maximize2 className="w-6 h-6" />
                <span>Tocar para pantalla completa</span>
              </button>
            </>
          )}
        </div>

        {/* Security badge and hint */}
        <div className="mt-4 flex flex-col items-center text-center gap-1">
          <p className="text-xs font-medium text-slate-600 dark:text-slate-300 flex items-center gap-1.5">
            <CheckCircle2 className="w-3.5 h-3.5 text-[#3EC4AB]" />
            Asociado al DNI: <span className="font-bold text-slate-900 dark:text-white">{profile.person.documentNumber}</span>
          </p>
          <span className="text-[11px] text-slate-400">
            {activeCongress ? activeCongress.congress.name : 'Congreso Activo'}
          </span>
        </div>
      </div>

      {/* Tap to zoom modal for fast gate scan */}
      {showZoomModal && qrBlobUrl && (
        <div 
          className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setShowZoomModal(false)}
        >
          <div 
            className="bg-white dark:bg-slate-900 rounded-3xl p-6 sm:p-8 max-w-sm w-full mx-auto flex flex-col items-center gap-5 shadow-2xl border border-slate-200 dark:border-slate-800"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-full flex items-center justify-between">
              <span className="text-xs font-bold text-slate-500 uppercase tracking-wider flex items-center gap-1">
                <Sparkles className="w-3.5 h-3.5 text-[#3EC4AB]" />
                Modo Escaneo de Acceso
              </span>
              <button
                onClick={() => setShowZoomModal(false)}
                className="p-1 rounded-full text-slate-400 hover:text-slate-700 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-4 bg-white rounded-2xl shadow-inner border-4 border-[#3EC4AB]">
              <img
                src={qrBlobUrl}
                alt="QR Maximizada"
                className="w-64 h-64 sm:w-72 sm:h-72 object-contain"
              />
            </div>

            <div className="text-center space-y-1">
              <p className="text-sm font-black text-slate-900 dark:text-white">
                {profile.person.fullName}
              </p>
              <p className="text-xs text-slate-500 font-medium">
                {profile.participantType.name} • DNI {profile.person.documentNumber}
              </p>
            </div>

            <div className="w-full grid grid-cols-2 gap-2 pt-2">
              <button
                onClick={handleDownloadQr}
                className="w-full py-2.5 px-3 rounded-xl bg-slate-100 hover:bg-slate-200 dark:bg-slate-800 dark:hover:bg-slate-700 text-xs font-bold text-slate-700 dark:text-slate-200 transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
              >
                <Download className="w-4 h-4" />
                Descargar
              </button>
              <button
                onClick={() => setShowZoomModal(false)}
                className="w-full py-2.5 px-3 rounded-xl bg-[#3EC4AB] hover:bg-[#3EC4AB]/90 text-white text-xs font-bold shadow-md shadow-[#3EC4AB]/30 transition-all cursor-pointer"
              >
                Cerrar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
