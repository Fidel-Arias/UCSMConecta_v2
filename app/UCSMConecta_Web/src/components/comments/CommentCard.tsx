import React, { useState } from 'react';
import { 
  User, 
  Trash2, 
  Reply, 
  Clock, 
  CornerDownRight, 
  Loader2,
  Check,
  X
} from 'lucide-react';
import type { MeComment } from '../../types/portalTypes';

interface CommentCardProps {
  comment: MeComment;
  currentUserFullName?: string;
  onReply?: (parentComment: MeComment) => void;
  onDelete?: (commentCode: string) => Promise<void>;
  isReply?: boolean;
}

export const CommentCard: React.FC<CommentCardProps> = ({
  comment,
  currentUserFullName,
  onReply,
  onDelete,
  isReply = false,
}) => {
  const [isDeleting, setIsDeleting] = useState<boolean>(false);
  const [showConfirmDelete, setShowConfirmDelete] = useState<boolean>(false);

  const getInitials = (name: string): string => {
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2 && parts[0] && parts[1]) {
      return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
    }
    return (name[0] || 'U').toUpperCase();
  };

  const formatDateTime = (isoString: string): string => {
    try {
      const date = new Date(isoString);
      return date.toLocaleDateString('es-PE', {
        day: '2-digit',
        month: 'short',
        hour: '2-digit',
        minute: '2-digit',
        hour12: true,
      });
    } catch (_) {
      return isoString;
    }
  };

  const isOwner = currentUserFullName
    ? comment.author.fullName.trim().toLowerCase() === currentUserFullName.trim().toLowerCase()
    : false;

  const handleDelete = async () => {
    if (!onDelete) return;
    setIsDeleting(true);
    try {
      await onDelete(comment.code);
    } finally {
      setIsDeleting(false);
      setShowConfirmDelete(false);
    }
  };

  return (
    <div
      className={`rounded-2xl transition-all ${
        isReply
          ? 'bg-slate-50 dark:bg-slate-800/40 p-3.5 border-l-2 border-[#3EC4AB]/50 pl-4'
          : 'bg-white dark:bg-slate-900 p-4 sm:p-5 border border-slate-200/80 dark:border-slate-800 shadow-xs'
      }`}
    >
      <div className="flex items-start justify-between gap-3">
        {/* User Avatar + Author Name + Date */}
        <div className="flex items-center gap-3">
          <div className="w-9 h-9 rounded-2xl bg-gradient-to-tr from-[#3EC4AB] to-[#20a790] text-white flex items-center justify-center font-bold text-xs shadow-xs shrink-0">
            {getInitials(comment.author.fullName)}
          </div>

          <div>
            <div className="flex items-center gap-1.5 flex-wrap">
              <span className="text-xs sm:text-sm font-bold text-slate-900 dark:text-white">
                {comment.author.fullName}
              </span>
              {isOwner && (
                <span className="text-[10px] font-black uppercase px-1.5 py-0.2 rounded-md bg-[#3EC4AB]/15 text-[#177f70] dark:text-[#3EC4AB]">
                  Tú
                </span>
              )}
            </div>

            <div className="flex items-center gap-1 text-[11px] text-slate-400 mt-0.5">
              <Clock className="w-3 h-3" />
              <span>{formatDateTime(comment.createdAt)}</span>
            </div>
          </div>
        </div>

        {/* Acciones (Responder / Eliminar) */}
        <div className="flex items-center gap-1">
          {onReply && !isReply && (
            <button
              onClick={() => onReply(comment)}
              className="p-1.5 text-slate-400 hover:text-[#3EC4AB] hover:bg-slate-100 dark:hover:bg-slate-800 rounded-xl transition-colors cursor-pointer"
              title="Responder a este comentario"
            >
              <Reply className="w-4 h-4" />
            </button>
          )}

          {isOwner && onDelete && (
            <div>
              {!showConfirmDelete ? (
                <button
                  onClick={() => setShowConfirmDelete(true)}
                  className="p-1.5 text-slate-400 hover:text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/30 rounded-xl transition-colors cursor-pointer"
                  title="Eliminar mi comentario"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              ) : (
                <div className="flex items-center gap-1 bg-rose-50 dark:bg-rose-950/40 p-1 rounded-xl border border-rose-200 dark:border-rose-900">
                  <button
                    onClick={handleDelete}
                    disabled={isDeleting}
                    className="p-1 text-rose-600 hover:bg-rose-100 dark:hover:bg-rose-900/60 rounded-lg cursor-pointer"
                    title="Confirmar eliminación"
                  >
                    {isDeleting ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Check className="w-3.5 h-3.5" />}
                  </button>
                  <button
                    onClick={() => setShowConfirmDelete(false)}
                    className="p-1 text-slate-400 hover:bg-slate-200 dark:hover:bg-slate-700 rounded-lg cursor-pointer"
                    title="Cancelar"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Contenido del comentario */}
      <div className="mt-3 text-xs sm:text-sm text-slate-700 dark:text-slate-200 leading-relaxed break-words whitespace-pre-wrap">
        {comment.content || <span className="italic text-slate-400">(Mensaje eliminado)</span>}
      </div>

      {/* Respuestas / Hilo anidado */}
      {comment.replies && comment.replies.length > 0 && (
        <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 space-y-2.5">
          <div className="flex items-center gap-1.5 text-[11px] font-bold text-slate-400">
            <CornerDownRight className="w-3.5 h-3.5 text-[#3EC4AB]" />
            <span>{comment.replies.length} {comment.replies.length === 1 ? 'respuesta' : 'respuestas'}</span>
          </div>

          <div className="space-y-2 pl-2">
            {comment.replies
              .filter((r) => r.isActive)
              .map((reply) => (
                <CommentCard
                  key={reply.code}
                  comment={reply}
                  currentUserFullName={currentUserFullName}
                  onDelete={onDelete}
                  isReply={true}
                />
              ))}
          </div>
        </div>
      )}
    </div>
  );
};
