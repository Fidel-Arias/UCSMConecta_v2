import React, { useState, useEffect } from 'react';
import { X, Award, Loader2, AlertCircle } from 'lucide-react';
import type { 
  AcademicDegree, 
  CreateAcademicDegreeDTO, 
  UpdateAcademicDegreeDTO 
} from '../types/academicDegreeTypes';

interface AcademicDegreeModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmitCreate: (data: CreateAcademicDegreeDTO) => Promise<void>;
  onSubmitUpdate: (code: string, data: UpdateAcademicDegreeDTO) => Promise<void>;
  degreeToEdit: AcademicDegree | null;
}

export const AcademicDegreeModal: React.FC<AcademicDegreeModalProps> = ({
  isOpen,
  onClose,
  onSubmitCreate,
  onSubmitUpdate,
  degreeToEdit,
}) => {
  const [degreeKey, setDegreeKey] = useState('');
  const [description, setDescription] = useState('');
  const [isActive, setIsActive] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const isEditing = !!degreeToEdit;

  useEffect(() => {
    if (degreeToEdit) {
      setDegreeKey(degreeToEdit.degreeKey);
      setDescription(degreeToEdit.description);
      setIsActive(degreeToEdit.isActive);
    } else {
      setDegreeKey('');
      setDescription('');
      setIsActive(true);
    }
    setErrorMsg(null);
  }, [degreeToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    const keyClean = degreeKey.trim().toUpperCase();
    const descClean = description.trim();

    if (!keyClean || keyClean.length < 2 || keyClean.length > 30) {
      setErrorMsg('La clave debe tener entre 2 y 30 caracteres.');
      return;
    }

    const keyRegex = /^[A-Za-z0-9_-]+$/;
    if (!keyRegex.test(keyClean)) {
      setErrorMsg('La clave solo puede contener letras, números, guiones y guiones bajos (ej. BACHILLER, MAESTRIA, DR).');
      return;
    }

    if (!descClean || descClean.length < 2 || descClean.length > 100) {
      setErrorMsg('La descripción debe tener entre 2 y 100 caracteres.');
      return;
    }

    try {
      setIsSubmitting(true);
      if (isEditing && degreeToEdit) {
        await onSubmitUpdate(degreeToEdit.code, {
          degreeKey: keyClean !== degreeToEdit.degreeKey ? keyClean : undefined,
          description: descClean !== degreeToEdit.description ? descClean : undefined,
          isActive: isActive !== degreeToEdit.isActive ? isActive : undefined,
        });
      } else {
        await onSubmitCreate({
          degreeKey: keyClean,
          description: descClean,
        });
      }
      onClose();
    } catch (err: any) {
      const serverMessage = err.response?.data?.message || 'Error al guardar el grado académico. Por favor reintente.';
      setErrorMsg(serverMessage);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
      <div 
        className="relative w-full max-w-lg bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Modal Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-900/50">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Award className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                {isEditing ? 'Editar Grado Académico' : 'Nuevo Grado Académico'}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {isEditing ? 'Modifica los datos del grado académico' : 'Registra un nuevo grado o título académico'}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Modal Form */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {errorMsg && (
            <div className="p-3.5 rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-red-700 dark:text-red-300 text-xs flex items-start gap-2.5">
              <AlertCircle className="w-4 h-4 text-red-500 shrink-0 mt-0.5" />
              <span>{errorMsg}</span>
            </div>
          )}

          {/* Campo Clave / Identificador */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
              Clave del Grado <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              value={degreeKey}
              onChange={(e) => setDegreeKey(e.target.value.toUpperCase())}
              placeholder="Ej. BACHILLER, MAESTRIA, DOCTORADO"
              required
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm font-mono tracking-wider transition-all"
            />
            <p className="text-[11px] text-slate-400">
              Identificador único de 2 a 30 caracteres (letras mayúsculas, números, guiones).
            </p>
          </div>

          {/* Campo Descripción */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
              Descripción del Grado <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Ej. Grado de Bachiller Universitario, Título Profesional"
              required
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm transition-all"
            />
          </div>

          {/* Switch Estado Activo (Sólo en Edición) */}
          {isEditing && (
            <div className="pt-2 flex items-center justify-between p-3 rounded-xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800">
              <div className="flex flex-col">
                <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                  Estado del Grado Académico
                </span>
                <span className="text-[11px] text-slate-400">
                  Los grados inactivos no aparecerán en nuevos registros
                </span>
              </div>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={isActive}
                  onChange={(e) => setIsActive(e.target.checked)}
                  className="sr-only peer"
                />
                <div className="w-11 h-6 bg-slate-300 peer-focus:outline-none rounded-full peer dark:bg-slate-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-slate-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all dark:after:border-slate-600 peer-checked:bg-[#3EC4AB]" />
              </label>
            </div>
          )}

          {/* Modal Actions */}
          <div className="pt-4 flex items-center justify-end gap-3 border-t border-slate-100 dark:border-slate-800">
            <button
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
              className="px-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 text-xs font-medium hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-5 py-2.5 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold text-xs shadow-md shadow-[#3EC4AB]/20 flex items-center gap-2 transition-all disabled:opacity-70"
            >
              {isSubmitting ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Guardando...</span>
                </>
              ) : (
                <span>{isEditing ? 'Guardar Cambios' : 'Crear Grado'}</span>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
