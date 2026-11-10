import React, { useEffect, useRef, useState } from 'react';
import jsQR from 'jsqr';
import { AlertCircle, RefreshCw } from 'lucide-react';

interface QrCameraScannerProps {
  /** Con `false` la cámara se apaga. */
  active: boolean;
  /** Se llama una vez con el texto del primer QR leído. */
  onDetect: (text: string) => void;
}

const SCAN_INTERVAL_MS = 150;
const MAX_WIDTH = 640;

/** Cámara que lee códigos QR (la lectura la hace jsQR sobre un cuadro del video cada 150 ms). */
export const QrCameraScanner: React.FC<QrCameraScannerProps> = ({ active, onDetect }) => {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const onDetectRef = useRef(onDetect);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    onDetectRef.current = onDetect;
  }, [onDetect]);

  useEffect(() => {
    if (!active) return;

    let stream: MediaStream | null = null;
    let timer: ReturnType<typeof setInterval> | null = null;
    let cancelled = false;

    const stop = () => {
      if (timer) clearInterval(timer);
      stream?.getTracks().forEach((t) => t.stop());
    };

    const scanFrame = () => {
      const video = videoRef.current;
      const canvas = canvasRef.current;
      if (!video || !canvas || video.readyState < 2 || video.videoWidth === 0) return;

      const scale = Math.min(1, MAX_WIDTH / video.videoWidth);
      canvas.width = Math.round(video.videoWidth * scale);
      canvas.height = Math.round(video.videoHeight * scale);
      const ctx = canvas.getContext('2d', { willReadFrequently: true });
      if (!ctx) return;
      ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
      const frame = ctx.getImageData(0, 0, canvas.width, canvas.height);
      const code = jsQR(frame.data, frame.width, frame.height, { inversionAttempts: 'dontInvert' });
      if (code?.data) {
        stop();
        onDetectRef.current(code.data);
      }
    };

    const start = async () => {
      setError(null);
      if (!navigator.mediaDevices?.getUserMedia) {
        setError('Este navegador no permite usar la cámara. Abre el panel con HTTPS en un navegador actualizado.');
        return;
      }
      try {
        stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } },
        });
        if (cancelled) {
          stop();
          return;
        }
        const video = videoRef.current;
        if (video) {
          video.srcObject = stream;
          await video.play();
        }
        timer = setInterval(scanFrame, SCAN_INTERVAL_MS);
      } catch (err) {
        setError(
          err instanceof DOMException && err.name === 'NotAllowedError'
            ? 'Permiso de cámara denegado. Permite el acceso a la cámara en el navegador.'
            : 'No se pudo iniciar la cámara.'
        );
      }
    };

    start();
    return () => {
      cancelled = true;
      stop();
    };
  }, [active, attempt]);

  return (
    <div className="relative bg-slate-950 rounded-2xl overflow-hidden aspect-video flex items-center justify-center border border-slate-800 shadow-inner">
      <video ref={videoRef} playsInline muted className="w-full h-full object-cover" />
      <canvas ref={canvasRef} className="hidden" />

      {active && !error && (
        <div className="absolute inset-0 pointer-events-none flex items-center justify-center" aria-hidden="true">
          <div className="w-48 h-48 border-2 border-[#3EC4AB] rounded-2xl relative">
            <div className="absolute top-0 left-0 w-4 h-4 border-t-4 border-l-4 border-[#3EC4AB] -mt-1 -ml-1" />
            <div className="absolute top-0 right-0 w-4 h-4 border-t-4 border-r-4 border-[#3EC4AB] -mt-1 -mr-1" />
            <div className="absolute bottom-0 left-0 w-4 h-4 border-b-4 border-l-4 border-[#3EC4AB] -mb-1 -ml-1" />
            <div className="absolute bottom-0 right-0 w-4 h-4 border-b-4 border-r-4 border-[#3EC4AB] -mb-1 -mr-1" />
          </div>
        </div>
      )}

      {!active && (
        <div className="absolute inset-0 bg-slate-900/80 flex items-center justify-center text-xs font-semibold text-slate-300">
          Cámara en pausa
        </div>
      )}

      {error && (
        <div role="alert" className="absolute inset-0 bg-slate-900/90 flex flex-col items-center justify-center p-6 text-center">
          <AlertCircle className="w-10 h-10 text-rose-500 mb-2" />
          <p className="text-xs font-semibold text-rose-400 max-w-xs">{error}</p>
          <button
            type="button"
            onClick={() => setAttempt((n) => n + 1)}
            className="mt-3 px-3 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-bold text-white flex items-center gap-1.5"
          >
            <RefreshCw className="w-3.5 h-3.5" /> Reintentar cámara
          </button>
        </div>
      )}
    </div>
  );
};
