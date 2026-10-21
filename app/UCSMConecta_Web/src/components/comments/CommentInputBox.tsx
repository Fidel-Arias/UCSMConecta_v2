import React, { useState, useRef, useEffect } from 'react';
import { Send, X, CornerDownRight, Loader2, Sparkles } from 'lucide-react';
import type { MeComment } from '../../types/portalTypes';

interface CommentInputBoxProps {
  replyingTo: MeComment | null;
  onCancelReply: () => void;
  onSend: (content: string, parentCommentCode?: string | null) => Promise<void>;
  isLoading?: boolean;
}

export const CommentInputBox: React.FC<CommentInputBoxProps> = ({
  replyingTo,
  onCancelReply,
  onSend,
  isLoading = false,
}) => {
  const [content, setContent] = useState<string>('');
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (replyingTo && inputRef.current) {
      inputRef.current.focus();
    }
  }, [replyingTo]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = content.trim();
    if (!trimmed || isLoading) return;

    await onSend(trimmed, replyingTo ? replyingTo.code : null);
    setContent('');
    onCancelReply();
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSubmit(e);
    }
  };

  return (
    <div className="bg-white/95 dark:bg-slate-900/95 backdrop-blur-md border border-slate-200 dark:border-slate-800 rounded-3xl shadow-lg shadow-slate-200/50 dark:shadow-none p-2 sm:p-3 transition-all">
      
      {/* Indicador de respuesta a hilo */}
      {replyingTo && (
        <div className="flex items-center justify-between px-3 py-1.5 mb-2 bg-[#3EC4AB]/10 text-[#177c6e] dark:text-[#3EC4AB] rounded-2xl text-xs font-semibold animate-in fade-in">
          <div className="flex items-center gap-1.5 truncate">
            <CornerDownRight className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">Respondiendo a: <strong>{replyingTo.author.fullName}</strong></span>
          </div>
          <button
            type="button"
            onClick={onCancelReply}
            className="p-1 hover:bg-[#3EC4AB]/20 rounded-full cursor-pointer ml-2"
          >
            <X className="w-3 h-3" />
          </button>
        </div>
      )}

      {/* Formulario de envío */}
      <form onSubmit={handleSubmit} className="flex items-center gap-2">
        <input
          ref={inputRef}
          type="text"
          value={content}
          onChange={(e) => setContent(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={replyingTo ? 'Escribe una respuesta...' : 'Comparte tu comentario con el congreso...'}
          disabled={isLoading}
          className="flex-1 px-4 py-2.5 bg-slate-50 dark:bg-slate-800/80 border border-slate-200/70 dark:border-slate-700/80 rounded-2xl text-xs sm:text-sm text-slate-800 dark:text-slate-100 placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-[#3EC4AB] transition-all"
        />

        <button
          type="submit"
          disabled={!content.trim() || isLoading}
          className="p-3 rounded-2xl bg-gradient-to-tr from-[#3EC4AB] to-[#20a790] hover:from-[#37b59e] hover:to-[#1a937f] text-white shadow-md shadow-[#3EC4AB]/25 transition-all flex items-center justify-center shrink-0 cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed"
          title="Enviar comentario"
        >
          {isLoading ? (
            <Loader2 className="w-4 h-4 animate-spin" />
          ) : (
            <Send className="w-4 h-4" />
          )}
        </button>
      </form>
    </div>
  );
};
