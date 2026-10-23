import React, { useState } from 'react';
import { 
  MessageSquare, 
  Trash2, 
  CornerDownRight, 
  AlertTriangle, 
  CheckCircle2, 
  XCircle,
  Calendar,
  User,
  ChevronDown,
  ChevronUp
} from 'lucide-react';
import type { CongressComment } from '../types/commentTypes';
import { checkIsInappropriate, getMatchedProfanities } from '../utils/profanityFilter';

interface CommentCardProps {
  comment: CongressComment;
  onDelete: (comment: CongressComment) => void;
}

export const CommentCard: React.FC<CommentCardProps> = ({ comment, onDelete }) => {
  const [showReplies, setShowReplies] = useState(false);
  const isInappropriate = checkIsInappropriate(comment.content);
  const matchedWords = getMatchedProfanities(comment.content);

  const getInitials = (name: string) => {
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2 && parts[0] && parts[1]) {
      return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
    }
    return (name[0] || 'U').toUpperCase();
  };

  const formatDate = (dateStr: string) => {
    return new Date(dateStr).toLocaleString('es-PE', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  return (
    <div
      className={`rounded-2xl border transition-all p-5 ${
        !comment.isActive
          ? 'bg-slate-50/50 dark:bg-slate-900/30 border-slate-200 dark:border-slate-800/60 opacity-70'
          : isInappropriate
          ? 'bg-amber-500/5 dark:bg-amber-500/10 border-amber-500/40 shadow-sm'
          : 'bg-white dark:bg-slate-900 border-slate-200/80 dark:border-slate-800 shadow-sm hover:border-slate-300 dark:hover:border-slate-700'
      }`}
    >
      <div className="flex items-start justify-between gap-4">
        {/* Autor y Avatar */}
        <div className="flex items-start gap-3 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-[#3EC4AB] to-[#25a089] text-white flex items-center justify-center font-bold text-sm shrink-0 shadow-sm">
            {getInitials(comment.author.fullName)}
          </div>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <span className="font-bold text-sm text-slate-900 dark:text-white truncate">
                {comment.author.fullName}
              </span>

              {/* Badges de estado */}
              {comment.isActive ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                  <CheckCircle2 className="w-3 h-3" />
                  Activo
                </span>
              ) : (
                <span className="inline-flex items-center gap-1 text-[11px] font-semibold px-2 py-0.5 rounded-full bg-rose-500/10 text-rose-500 border border-rose-500/20">
                  <XCircle className="w-3 h-3" />
                  Eliminado / Moderado
                </span>
              )}

              {/* Alerta de Lenguaje Obsceno */}
              {isInappropriate && comment.isActive && (
                <span className="inline-flex items-center gap-1 text-[11px] font-bold px-2 py-0.5 rounded-full bg-amber-500/15 text-amber-700 dark:text-amber-400 border border-amber-500/30">
                  <AlertTriangle className="w-3 h-3 text-amber-500" />
                  Posible contenido obsceno ({matchedWords.join(', ')})
                </span>
              )}
            </div>

            <div className="flex items-center gap-3 text-xs text-slate-400 mt-0.5">
              <span className="flex items-center gap-1">
                <Calendar className="w-3.5 h-3.5" />
                {formatDate(comment.createdAt)}
              </span>
              {comment.editedAt && (
                <span className="italic">(Editado: {formatDate(comment.editedAt)})</span>
              )}
            </div>
          </div>
        </div>

        {/* Acciones */}
        <div>
          {comment.isActive ? (
            <button
              onClick={() => onDelete(comment)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded-xl text-rose-600 dark:text-rose-400 bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/20 transition-all shadow-sm"
              title="Borrar o moderar este comentario"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>Moderar</span>
            </button>
          ) : (
            <span className="text-xs text-slate-400 italic">Moderado</span>
          )}
        </div>
      </div>

      {/* Contenido del comentario */}
      <div className="mt-3 pl-13">
        {comment.isActive ? (
          <p className="text-sm text-slate-700 dark:text-slate-300 leading-relaxed whitespace-pre-wrap">
            {comment.content}
          </p>
        ) : (
          <p className="text-sm italic text-slate-400">
            [Este comentario fue moderado y eliminado por infringir las normas de convivencia]
          </p>
        )}
      </div>

      {/* Hilo de Respuestas (si existen) */}
      {comment.replies && comment.replies.length > 0 && (
        <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800/80">
          <button
            onClick={() => setShowReplies(!showReplies)}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#3EC4AB] hover:text-[#25a089] transition-colors"
          >
            <CornerDownRight className="w-3.5 h-3.5" />
            <span>
              {showReplies
                ? `Ocultar ${comment.replies.length} respuestas`
                : `Ver ${comment.replies.length} ${comment.replies.length === 1 ? 'respuesta' : 'respuestas'}`}
            </span>
            {showReplies ? <ChevronUp className="w-3 h-3" /> : <ChevronDown className="w-3 h-3" />}
          </button>

          {showReplies && (
            <div className="mt-3 pl-4 sm:pl-6 space-y-3 border-l-2 border-slate-200 dark:border-slate-800">
              {comment.replies.map((reply) => (
                <CommentCard key={reply.code} comment={reply} onDelete={onDelete} />
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
