import React, { useCallback, useState } from 'react';
import { AlertTriangle, Loader2, ScanQrCode, ShieldCheck, UserCheck, UserX } from 'lucide-react';
import { qrIdentifyApi } from '../api/qrIdentifyApi';
import { QrCameraScanner } from '../components/QrCameraScanner';

type Result =
  | { kind: 'idle' }
  | { kind: 'loading' }
  | { kind: 'found'; fullName: string }
  | { kind: 'notFound' }
  | { kind: 'error' };

export const QrIdentifyPage: React.FC = () => {
  const [result, setResult] = useState<Result>({ kind: 'idle' });

  const handleDetect = useCallback(async (text: string) => {
    setResult({ kind: 'loading' });
    try {
      const found = await qrIdentifyApi.identify(text);
      setResult(found ? { kind: 'found', fullName: found.fullName } : { kind: 'notFound' });
    } catch {
      setResult({ kind: 'error' });
    }
  }, []);

  const scanning = result.kind === 'idle';

  return (
    <div className="space-y-6 animate-fade-in pb-12">
      <div className="bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm">
        <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
          <ShieldCheck className="w-4 h-4" />
          <span>Super Administrador y administradores de congreso</span>
        </div>
        <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">Identificar QR</h1>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 max-w-2xl">
          Escanea un código QR para saber a quién pertenece. Solo se muestra el nombre, y solo de participantes de tus congresos.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
        <section
          aria-label="Cámara"
          className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-5 space-y-3"
        >
          <QrCameraScanner active={scanning} onDetect={handleDetect} />
          <p className="text-xs text-slate-500 dark:text-slate-400 text-center">
            {scanning ? 'Apunta la cámara al código QR de la credencial.' : 'Código leído.'}
          </p>
        </section>

        <section
          aria-live="polite"
          aria-label="Resultado"
          className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm p-8 min-h-[280px] flex flex-col items-center justify-center text-center gap-4"
        >
          {result.kind === 'idle' && (
            <>
              <div className="p-4 rounded-2xl bg-slate-100 dark:bg-slate-800 text-slate-400">
                <ScanQrCode className="w-8 h-8" />
              </div>
              <p className="text-sm text-slate-500 dark:text-slate-400">Esperando un código QR…</p>
            </>
          )}

          {result.kind === 'loading' && (
            <>
              <Loader2 className="w-8 h-8 animate-spin text-[#3EC4AB]" />
              <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">Buscando…</p>
            </>
          )}

          {result.kind === 'found' && (
            <>
              <div className="p-4 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 text-emerald-600 dark:text-emerald-400">
                <UserCheck className="w-8 h-8" />
              </div>
              <p className="text-2xl font-bold text-slate-900 dark:text-white leading-snug break-words">
                {result.fullName}
              </p>
            </>
          )}

          {result.kind === 'notFound' && (
            <>
              <div className="p-4 rounded-2xl bg-amber-50 dark:bg-amber-950/40 text-amber-600 dark:text-amber-400">
                <UserX className="w-8 h-8" />
              </div>
              <p className="text-sm font-semibold text-slate-700 dark:text-slate-200">
                Este código QR no pertenece a ningún participante de tus congresos.
              </p>
            </>
          )}

          {result.kind === 'error' && (
            <>
              <div className="p-4 rounded-2xl bg-rose-50 dark:bg-rose-950/40 text-rose-600 dark:text-rose-400">
                <AlertTriangle className="w-8 h-8" />
              </div>
              <p className="text-sm font-semibold text-slate-700 dark:text-slate-200">
                No se pudo consultar el código. Intenta de nuevo.
              </p>
            </>
          )}

          {result.kind !== 'idle' && result.kind !== 'loading' && (
            <button
              type="button"
              onClick={() => setResult({ kind: 'idle' })}
              className="mt-2 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold text-xs shadow-md shadow-[#3EC4AB]/20 transition-colors"
            >
              <ScanQrCode className="w-4 h-4" />
              Escanear otro
            </button>
          )}
        </section>
      </div>
    </div>
  );
};
