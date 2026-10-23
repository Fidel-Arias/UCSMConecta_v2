import React, { useState, useEffect, useCallback, useMemo } from 'react';
import { 
  MessageSquare, 
  Search, 
  Filter, 
  RefreshCw, 
  AlertTriangle, 
  CheckCircle2, 
  XCircle, 
  ChevronLeft, 
  ChevronRight,
  ShieldAlert,
  Calendar,
  Sparkles,
  Inbox
} from 'lucide-react';
import { commentsApi } from '../api/commentsApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import type { Congress } from '../../congresses/types/congressTypes';
import type { CongressComment } from '../types/commentTypes';
import { CommentCard } from '../components/CommentCard';
import { DeleteCommentModal } from '../components/DeleteCommentModal';
import { checkIsInappropriate } from '../utils/profanityFilter';

export const CommentsPage: React.FC = () => {
  // Congresos
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');
  const [isLoadingCongresses, setIsLoadingCongresses] = useState<boolean>(true);

  // Lista de comentarios y paginación
  const [comments, setComments] = useState<CongressComment[]>([]);
  const [isLoadingComments, setIsLoadingComments] = useState<boolean>(false);
  const [page, setPage] = useState<number>(0);
  const [totalPages, setTotalPages] = useState<number>(0);
  const [totalElements, setTotalElements] = useState<number>(0);

  // Filtros
  const [searchTerm, setSearchTerm] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'DELETED'>('ALL');
  const [onlyInappropriate, setOnlyInappropriate] = useState<boolean>(false);

  // Modal de Eliminación
  const [commentToDelete, setCommentToDelete] = useState<CongressComment | null>(null);
  const [isDeleting, setIsDeleting] = useState<boolean>(false);

  // Toast
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => setToastMessage(null), 4000);
  };

  // 1. Cargar Congresos al montar
  useEffect(() => {
    const loadCongresses = async () => {
      try {
        setIsLoadingCongresses(true);
        const list = await congressesApi.getAllCongresses();
        setCongresses(list);
        if (list.length > 0) {
          // Seleccionar el primer congreso activo o el primero de la lista
          const activeCongress = list.find((c) => c.isActive) || list[0];
          setSelectedCongressCode(activeCongress.code);
        }
      } catch (err) {
        console.error('Error al cargar la lista de congresos:', err);
        showToast('Error al conectar con el servidor para obtener congresos');
      } finally {
        setIsLoadingCongresses(false);
      }
    };

    loadCongresses();
  }, []);

  // 2. Cargar Comentarios del Congreso Seleccionado
  const loadComments = useCallback(async () => {
    if (!selectedCongressCode) return;

    try {
      setIsLoadingComments(true);
      const activeParam =
        statusFilter === 'ACTIVE' ? true : statusFilter === 'DELETED' ? false : undefined;

      const response = await commentsApi.getComments(selectedCongressCode, {
        active: activeParam,
        rootOnly: false,
        page,
        size: 20,
      });

      setComments(response.content || []);
      setTotalPages(response.totalPages || 0);
      setTotalElements(response.totalElements || 0);
    } catch (err) {
      console.error('Error al cargar comentarios:', err);
      showToast('Error al obtener comentarios del congreso');
    } finally {
      setIsLoadingComments(false);
    }
  }, [selectedCongressCode, statusFilter, page]);

  useEffect(() => {
    setPage(0);
  }, [selectedCongressCode, statusFilter]);

  useEffect(() => {
    loadComments();
  }, [loadComments]);

  // 3. Filtros en cliente (búsqueda por texto y bandera de lenguaje obsceno)
  const filteredComments = useMemo(() => {
    return comments.filter((c) => {
      // Filtro de obscenidad
      if (onlyInappropriate && !checkIsInappropriate(c.content)) {
        return false;
      }

      // Filtro de término de búsqueda
      if (searchTerm.trim()) {
        const term = searchTerm.toLowerCase();
        const matchesContent = (c.content || '').toLowerCase().includes(term);
        const matchesAuthor = c.author.fullName.toLowerCase().includes(term);
        return matchesContent || matchesAuthor;
      }

      return true;
    });
  }, [comments, searchTerm, onlyInappropriate]);

  // 4. Métricas / Contadores rápidos del set actual
  const stats = useMemo(() => {
    let active = 0;
    let deleted = 0;
    let inappropriate = 0;

    comments.forEach((c) => {
      if (c.isActive) {
        active++;
        if (checkIsInappropriate(c.content)) {
          inappropriate++;
        }
      } else {
        deleted++;
      }
    });

    return { active, deleted, inappropriate };
  }, [comments]);

  // 5. Moderar / Eliminar Comentario
  const handleConfirmDelete = async () => {
    if (!commentToDelete || !selectedCongressCode) return;

    try {
      setIsDeleting(true);
      await commentsApi.deleteComment(selectedCongressCode, commentToDelete.code);
      showToast('Comentario moderado y eliminado con éxito');
      setCommentToDelete(null);
      await loadComments();
    } catch (err: any) {
      console.error('Error al moderar comentario:', err);
      showToast(err.response?.data?.message || 'Error al eliminar el comentario');
    } finally {
      setIsDeleting(false);
    }
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-300">
      {/* Toast Alert */}
      {toastMessage && (
        <div className="fixed bottom-6 right-6 z-50 flex items-center gap-2 bg-slate-900 text-white px-4 py-3 rounded-2xl shadow-xl border border-slate-700 animate-in slide-in-from-bottom duration-300">
          <AlertTriangle className="w-5 h-5 text-[#3EC4AB]" />
          <span className="text-sm font-medium">{toastMessage}</span>
        </div>
      )}

      {/* Encabezado y Selector de Congreso */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2.5">
            <div className="p-2.5 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB] border border-[#3EC4AB]/20">
              <MessageSquare className="w-6 h-6" />
            </div>
            <div>
              <h1 className="text-2xl font-black text-slate-900 dark:text-white tracking-tight">
                Moderación de Comentarios
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                Supervisa y modera comentarios inapropiados u obscenos de los participantes en cada congreso.
              </p>
            </div>
          </div>
        </div>

        {/* Dropdown de Congreso */}
        <div className="flex items-center gap-3">
          <label className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 shrink-0">
            Congreso:
          </label>
          <div className="relative min-w-[260px] sm:min-w-[320px]">
            <select
              value={selectedCongressCode}
              onChange={(e) => setSelectedCongressCode(e.target.value)}
              disabled={isLoadingCongresses || congresses.length === 0}
              className="w-full appearance-none bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 text-slate-900 dark:text-white text-xs font-semibold rounded-2xl px-4 py-3 pr-10 focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent transition-all outline-none"
            >
              {congresses.length === 0 ? (
                <option value="">No hay congresos disponibles</option>
              ) : (
                congresses.map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.acronym ? `[${c.acronym}] ` : ''}{c.name} {c.isActive ? '• (Activo)' : ''}
                  </option>
                ))
              )}
            </select>
            <Calendar className="w-4 h-4 text-slate-400 absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          </div>
          <button
            onClick={loadComments}
            disabled={isLoadingComments}
            className="p-3 rounded-2xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors shrink-0"
            title="Recargar comentarios"
          >
            <RefreshCw className={`w-4 h-4 ${isLoadingComments ? 'animate-spin text-[#3EC4AB]' : ''}`} />
          </button>
        </div>
      </div>

      {/* KPI Cards de Resumen */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 p-5 rounded-2xl shadow-sm">
          <div className="flex items-center justify-between text-slate-500 dark:text-slate-400">
            <span className="text-xs font-bold uppercase tracking-wider">Total en Página</span>
            <MessageSquare className="w-4 h-4 text-blue-500" />
          </div>
          <p className="text-2xl font-black text-slate-900 dark:text-white mt-2">
            {totalElements}
          </p>
          <span className="text-[11px] text-slate-400">Registrados en este congreso</span>
        </div>

        <div className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 p-5 rounded-2xl shadow-sm">
          <div className="flex items-center justify-between text-slate-500 dark:text-slate-400">
            <span className="text-xs font-bold uppercase tracking-wider">Comentarios Activos</span>
            <CheckCircle2 className="w-4 h-4 text-emerald-500" />
          </div>
          <p className="text-2xl font-black text-emerald-600 dark:text-emerald-400 mt-2">
            {stats.active}
          </p>
          <span className="text-[11px] text-slate-400">Visibles para el público</span>
        </div>

        <div className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 p-5 rounded-2xl shadow-sm">
          <div className="flex items-center justify-between text-slate-500 dark:text-slate-400">
            <span className="text-xs font-bold uppercase tracking-wider">Moderados / Borrados</span>
            <XCircle className="w-4 h-4 text-rose-500" />
          </div>
          <p className="text-2xl font-black text-rose-500 mt-2">
            {stats.deleted}
          </p>
          <span className="text-[11px] text-slate-400">Ocultados por administradores</span>
        </div>

        <div className="bg-white dark:bg-slate-900 border border-amber-500/20 dark:border-amber-500/30 p-5 rounded-2xl shadow-sm bg-gradient-to-br from-amber-500/5 to-transparent">
          <div className="flex items-center justify-between text-amber-600 dark:text-amber-400">
            <span className="text-xs font-bold uppercase tracking-wider">Sospecha de Obscenidad</span>
            <ShieldAlert className="w-4 h-4 text-amber-500" />
          </div>
          <p className="text-2xl font-black text-amber-600 dark:text-amber-400 mt-2">
            {stats.inappropriate}
          </p>
          <span className="text-[11px] text-slate-400">Requieren revisión inmediata</span>
        </div>
      </div>

      {/* Barra de Filtros y Búsqueda */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 bg-white dark:bg-slate-900 p-4 rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-sm">
        {/* Buscador */}
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            placeholder="Buscar por contenido o nombre del autor..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 text-slate-900 dark:text-white text-xs rounded-xl pl-9 pr-4 py-2.5 focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none transition-all placeholder:text-slate-400"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {/* Selector de Estado */}
          <div className="flex items-center gap-1 bg-slate-100 dark:bg-slate-800/80 p-1 rounded-xl">
            <button
              onClick={() => setStatusFilter('ALL')}
              className={`px-3 py-1.5 text-xs font-semibold rounded-lg transition-all ${
                statusFilter === 'ALL'
                  ? 'bg-white dark:bg-slate-700 text-slate-900 dark:text-white shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Todos
            </button>
            <button
              onClick={() => setStatusFilter('ACTIVE')}
              className={`px-3 py-1.5 text-xs font-semibold rounded-lg transition-all ${
                statusFilter === 'ACTIVE'
                  ? 'bg-white dark:bg-slate-700 text-emerald-600 dark:text-emerald-400 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Activos
            </button>
            <button
              onClick={() => setStatusFilter('DELETED')}
              className={`px-3 py-1.5 text-xs font-semibold rounded-lg transition-all ${
                statusFilter === 'DELETED'
                  ? 'bg-white dark:bg-slate-700 text-rose-500 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
              }`}
            >
              Borrados
            </button>
          </div>

          {/* Botón Filtro Obscenos */}
          <button
            onClick={() => setOnlyInappropriate(!onlyInappropriate)}
            className={`inline-flex items-center gap-1.5 px-3 py-2 text-xs font-bold rounded-xl border transition-all ${
              onlyInappropriate
                ? 'bg-amber-500 text-slate-950 border-amber-500 shadow-md shadow-amber-500/20'
                : 'bg-slate-50 dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:border-amber-400'
            }`}
          >
            <AlertTriangle className={`w-3.5 h-3.5 ${onlyInappropriate ? 'text-slate-950' : 'text-amber-500'}`} />
            <span>Filtrar Inapropiados</span>
          </button>
        </div>
      </div>

      {/* Lista de Comentarios */}
      {isLoadingComments ? (
        <div className="flex flex-col items-center justify-center p-16 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 gap-3">
          <RefreshCw className="w-8 h-8 text-[#3EC4AB] animate-spin" />
          <span className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
            Cargando comentarios del congreso...
          </span>
        </div>
      ) : filteredComments.length === 0 ? (
        <div className="flex flex-col items-center justify-center p-16 bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 text-center">
          <div className="w-16 h-16 rounded-2xl bg-slate-100 dark:bg-slate-800/80 flex items-center justify-center text-slate-400 mb-4">
            <Inbox className="w-8 h-8" />
          </div>
          <h3 className="text-base font-bold text-slate-900 dark:text-white">
            No se encontraron comentarios
          </h3>
          <p className="text-xs text-slate-400 max-w-sm mt-1">
            {onlyInappropriate
              ? 'No hay comentarios con indicios de lenguaje obsceno con los filtros seleccionados.'
              : 'Aún no hay comentarios registrados en este congreso o no coinciden con los criterios de búsqueda.'}
          </p>
        </div>
      ) : (
        <div className="space-y-3.5">
          {filteredComments.map((comment) => (
            <CommentCard
              key={comment.code}
              comment={comment}
              onDelete={(c) => setCommentToDelete(c)}
            />
          ))}
        </div>
      )}

      {/* Paginación */}
      {totalPages > 1 && (
        <div className="flex items-center justify-between bg-white dark:bg-slate-900 px-6 py-4 rounded-2xl border border-slate-200/80 dark:border-slate-800">
          <span className="text-xs text-slate-500 dark:text-slate-400">
            Página <strong className="text-slate-900 dark:text-white">{page + 1}</strong> de{' '}
            <strong className="text-slate-900 dark:text-white">{totalPages}</strong> ({totalElements} comentarios)
          </span>

          <div className="flex items-center gap-2">
            <button
              onClick={() => setPage((prev) => Math.max(0, prev - 1))}
              disabled={page === 0 || isLoadingComments}
              className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-semibold rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 transition-colors"
            >
              <ChevronLeft className="w-4 h-4" />
              <span>Anterior</span>
            </button>
            <button
              onClick={() => setPage((prev) => Math.min(totalPages - 1, prev + 1))}
              disabled={page >= totalPages - 1 || isLoadingComments}
              className="inline-flex items-center gap-1 px-3 py-1.5 text-xs font-semibold rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 transition-colors"
            >
              <span>Siguiente</span>
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* Modal de Confirmación de Borrado */}
      <DeleteCommentModal
        isOpen={Boolean(commentToDelete)}
        comment={commentToDelete}
        isDeleting={isDeleting}
        onClose={() => setCommentToDelete(null)}
        onConfirm={handleConfirmDelete}
      />
    </div>
  );
};
