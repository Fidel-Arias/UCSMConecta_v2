import React from 'react';
import { X, QrCode, Printer, CheckCircle2, Building2, User, Mail, Award, Calendar } from 'lucide-react';
import { ParticipantCongressResponse } from '../types/participantTypes';
import { generateQRMatrix } from '../../../shared/utils/qrGenerator';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  data: ParticipantCongressResponse | null;
}

export const CredentialModal: React.FC<Props> = ({ isOpen, onClose, data }) => {
  const [imageError, setImageError] = React.useState(false);

  React.useEffect(() => {
    setImageError(false);
  }, [data?.code]);

  if (!isOpen || !data) return null;

  const { participant, congress, code, status, registeredAt } = data;
  const qrMatrix = generateQRMatrix(code);
  const qrImageUrl = `/api/v2/congresses/${congress.code}/participants/${code}/qr-image`;

  const handlePrint = () => {
    window.print();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-2xl w-full max-w-md overflow-hidden relative group">
        
        {/* Header bar */}
        <div className="px-6 py-4 bg-slate-900 text-white flex items-center justify-between">
          <div className="flex items-center gap-2">
            <QrCode className="w-5 h-5 text-[#3EC4AB]" />
            <span className="text-xs font-bold uppercase tracking-wider text-[#3EC4AB]">
              Credencial Digital UCSM
            </span>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-full hover:bg-slate-800 text-slate-400 hover:text-white transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Tarjeta Visual de Credencial */}
        <div id="credential-print-area" className="p-6 space-y-6">
          {/* Encabezado del Congreso */}
          <div className="text-center space-y-1">
            <div className="inline-block px-3 py-1 rounded-full bg-[#3EC4AB]/10 text-[#3EC4AB] text-[11px] font-extrabold uppercase tracking-widest">
              {congress.acronym}
            </div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white leading-snug">
              {congress.name}
            </h2>
            <p className="text-[11px] text-slate-400 flex items-center justify-center gap-1">
              <Building2 className="w-3 h-3 text-[#3EC4AB]" />
              {congress.professionalSchoolKey} - UCSM
            </p>
          </div>

          {/* QR Code Canvas/SVG */}
          <div className="flex flex-col items-center justify-center p-4 bg-slate-50 dark:bg-slate-800/60 rounded-2xl border border-slate-200/80 dark:border-slate-700/60">
            <div className="w-44 h-44 bg-white p-2 rounded-xl shadow-md border border-slate-200 flex items-center justify-center overflow-hidden">
              {!imageError ? (
                <img
                  src={qrImageUrl}
                  alt="Código QR"
                  className="w-full h-full object-contain"
                  onError={() => setImageError(true)}
                />
              ) : (
                <svg viewBox="0 0 25 25" className="w-full h-full shape-rendering-crisp">
                  {qrMatrix.map((row, rIdx) =>
                    row.map((cell, cIdx) =>
                      cell ? (
                        <rect
                          key={`${rIdx}-${cIdx}`}
                          x={cIdx}
                          y={rIdx}
                          width={1}
                          height={1}
                          fill="#0f172a"
                        />
                      ) : null
                    )
                  )}
                </svg>
              )}
            </div>
            <span className="text-[10px] font-mono text-slate-400 mt-2 tracking-widest">
              ID: {code.substring(0, 18).toUpperCase()}
            </span>
          </div>

          {/* Datos del Participante */}
          <div className="space-y-3 bg-slate-50 dark:bg-slate-800/40 p-4 rounded-2xl border border-slate-100 dark:border-slate-800/80 text-xs">
            <div className="flex items-start gap-2.5">
              <User className="w-4 h-4 text-[#3EC4AB] shrink-0 mt-0.5" />
              <div>
                <span className="text-[10px] font-bold text-slate-400 uppercase">Participante</span>
                <p className="font-bold text-slate-900 dark:text-white text-sm leading-snug">
                  {participant.fullName}
                </p>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 pt-1 border-t border-slate-200/60 dark:border-slate-700/60">
              <div>
                <span className="text-[10px] font-bold text-slate-400 uppercase">Documento DNI/CE</span>
                <p className="font-mono font-semibold text-slate-800 dark:text-slate-200">
                  {participant.documentNumber}
                </p>
              </div>

              <div>
                <span className="text-[10px] font-bold text-slate-400 uppercase">Tipo Rol</span>
                <p className="font-semibold text-[#3EC4AB]">
                  {participant.participantType}
                </p>
              </div>
            </div>

            <div className="pt-1 border-t border-slate-200/60 dark:border-slate-700/60">
              <span className="text-[10px] font-bold text-slate-400 uppercase">Escuela Profesional</span>
              <p className="font-medium text-slate-700 dark:text-slate-300">
                [{participant.professionalSchoolKey}]
              </p>
            </div>
          </div>
        </div>

        {/* Footer con Botón Imprimir */}
        <div className="p-4 bg-slate-50 dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between gap-3">
          <button
            onClick={onClose}
            className="w-1/2 py-2.5 px-4 rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 font-bold text-xs hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            Cerrar
          </button>
          <button
            onClick={handlePrint}
            className="w-1/2 py-2.5 px-4 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold text-xs shadow-md flex items-center justify-center gap-2 transition-all"
          >
            <Printer className="w-4 h-4" />
            <span>Imprimir QR</span>
          </button>
        </div>

      </div>
    </div>
  );
};
