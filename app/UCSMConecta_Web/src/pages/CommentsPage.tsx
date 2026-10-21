import React, { useState, useEffect, useCallback, useRef } from 'react';
import { portalApi } from '../api/portalApi';
import { useAuth } from '../context/AuthContext';
import type { MeCongressResponse, MeComment } from '../types/portalTypes';
import { CommentCard } from '../components/comments/CommentCard';
import { CommentInputBox } from '../components/comments/CommentInputBox';
import { 
  MessageSquare, 
  RefreshCw, 
  Loader2, 
  AlertCircle, 
  CheckCircle2, 
  X, 
  Sparkles,
  Inbox
} from 'lucide-react';

export const CommentsPage: React.FC = () => {
  const { user } = useAuth();
  const [congresses, setCongresses] = useState<MeCongressResponse[]>([]);
  const [activeCongress, setActiveCongress] = useState<MeCongressResponse | null>(null);

  const [comments, setComments] = useState<MeComment[]>([]);
  const [replyingTo, setReplyingTo] = useState<MeComment | null>(null);

  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isRefreshing, setIsRefreshing] = useState<boolean>(false);
  const [isSending, setIsSending] = useState<boolean>(false);
  const [notification, setNotification] = useState<{ type: 'success' | 'error'; message: string } | null>(null);

  const bottomMarkerRef = useRef<HTMLDivElement>(null);
  const initialLoadRef = useRef<boolean>(true);

  const showNotification = (type: 'success' | 'error', message: string) => {
    setNotification({ type, message });
    setTimeout(() => setNotification(null), 4000);
  };

  // Cargar comentarios
  const loadComments = useCallback(async (congressCode: string, silent = false) => {
    if (!silent) setIsRefreshing(true);
    try {
      const data = await portalApi.getComments(congressCode);
      // Filtrar solo los activos
      const activeComments = data.filter((c) => c.isActive !== false);
      setComments(activeComments);
    } catch (err: any) {
      if (!silent) {
        showNotification('error', err.message || 'Error al actualizar comentarios');
      }
    } finally {
      if (!silent) setIsRefreshing(false);
    }
  }, []);

  // Inicialización
  useEffect(() => {
    const init = async () => {
      setIsLoading(true);
      try {
        const congressList = await portalApi.getMyCongresses();
        setCongresses(congressList);

        const active = congressList.find((c) => c.congress.isActive) || congressList[0] || null;
        setActiveCongress(active);

        if (active) {
          await loadComments(active.congress.code);
        }
      } catch (err: any) {
        showNotification('error', err.message || 'Error al conectar con el congreso');
      } finally {
        setIsLoading(false);
      }
    };

    init();
  }, [loadComments]);

  // Sondeo / Polling automático cada 10 segundos para comentarios en vivo
  useEffect(() => {
    if (!activeCongress) return;
    const interval = setInterval(() => {
      loadComments(activeCongress.congress.code, true);
    }, 10000);

    return () => clearInterval(interval);
  }, [activeCongress, loadComments]);

  // Scroll suave al final al recibir nuevos comentarios o enviar
  useEffect(() => {
    if (comments.length > 0 && initialLoadRef.current) {
      initialLoadRef.current = false;
      bottomMarkerRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [comments]);

  // Enviar comentario
  const handleSendComment = async (content: string, parentCommentCode?: string | null) => {
    if (!activeCongress) return;
    setIsSending(true);
    try {
      await portalApi.postComment(activeCongress.congress.code, content, parentCommentCode);
      showNotification('success', '¡Comentario publicado!');
      await loadComments(activeCongress.congress.code, true);
      setTimeout(() => {
        bottomMarkerRef.current?.scrollIntoView({ behavior: 'smooth' });
      }, 200);
    } catch (err: any) {
      showNotification('error', err.message || 'No se pudo enviar el comentario');
    } finally {
      setIsSending(false);
    }
  };

  // Eliminar comentario
  const handleDeleteComment = async (commentCode: string) => {
    if (!activeCongress) return;
    try {
      await portalApi.deleteComment(activeCongress.congress.code, commentCode);
      showNotification('success', 'Comentario eliminado.');
      setComments((prev) => prev.filter((c) => c.code !== commentCode));
    } catch (err: any) {
      showNotification('error', err.message || 'Error al eliminar comentario.');
    }
  };

  if (isLoading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center gap-3">
        <Loader2 className="w-10 h-10 animate-spin text-[#3EC4AB]" />
        <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">
          Cargando comentarios en vivo...
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-4 pb-28 animate-in fade-in duration-300">
      
      {/* ─── Notificación Toast Flotante ─── */}
      {notification && (
        <div
          className={`fixed top-20 left-1/2 -translate-x-1/2 z-50 max-w-sm w-[90%] p-3.5 rounded-2xl shadow-xl border flex items-center justify-between gap-3 text-xs font-bold animate-in fade-in slide-in-from-top-4 ${
            notification.type === 'success'
              ? 'bg-emerald-600 text-white border-emerald-700'
              : 'bg-rose-600 text-white border-rose-700'
          }`}
        >
          <div className="flex items-center gap-2">
            {notification.type === 'success' ? (
              <CheckCircle2 className="w-4 h-4 shrink-0" />
            ) : (
              <AlertCircle className="w-4 h-4 shrink-0" />
            )}
            <span>{notification.message}</span>
          </div>
          <button
            onClick={() => setNotification(null)}
            className="p-1 hover:bg-white/20 rounded-lg cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* ─── Encabezado ─── */}
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-lg sm:text-xl font-black text-slate-900 dark:text-white tracking-tight flex items-center gap-2">
            <MessageSquare className="w-5 h-5 text-[#3EC4AB]" />
            Comentarios en Vivo
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {activeCongress ? activeCongress.congress.name : 'Muro de comentarios'}
          </p>
        </div>

        <button
          onClick={() => activeCongress && loadComments(activeCongress.congress.code)}
          disabled={isRefreshing}
          className="flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300 hover:text-[#3EC4AB] bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 px-3 py-1.5 rounded-xl transition-all shadow-2xs cursor-pointer disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isRefreshing ? 'animate-spin text-[#3EC4AB]' : ''}`} />
          <span>Actualizar</span>
        </button>
      </div>

      {/* ─── Lista de Comentarios ─── */}
      {comments.length === 0 ? (
        <div className="py-20 text-center space-y-3 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 p-8 shadow-xs">
          <div className="p-4 rounded-3xl bg-slate-100 dark:bg-slate-800 text-slate-400 inline-flex">
            <Inbox className="w-8 h-8" />
          </div>
          <div className="space-y-1">
            <h3 className="text-sm font-bold text-slate-800 dark:text-white">
              Aún no hay comentarios
            </h3>
            <p className="text-xs text-slate-400 max-w-xs mx-auto">
              ¡Sé el primero en compartir una pregunta o comentario sobre el congreso!
            </p>
          </div>
        </div>
      ) : (
        <div className="space-y-3">
          {comments.map((comment) => (
            <CommentCard
              key={comment.code}
              comment={comment}
              currentUserFullName={user?.fullName}
              onReply={(c) => setReplyingTo(c)}
              onDelete={handleDeleteComment}
            />
          ))}
          <div ref={bottomMarkerRef} />
        </div>
      )}

      {/* ─── Barra de Input Fija en la Parte Inferior ─── */}
      <div className="fixed bottom-16 md:bottom-6 left-0 right-0 z-30 px-4 sm:px-6 pointer-events-none">
        <div className="max-w-2xl mx-auto pointer-events-auto">
          <CommentInputBox
            replyingTo={replyingTo}
            onCancelReply={() => setReplyingTo(null)}
            onSend={handleSendComment}
            isLoading={isSending}
          />
        </div>
      </div>

    </div>
  );
};
