import React, { useState, useEffect } from 'react';
import { X, GraduationCap, Loader2, AlertCircle } from 'lucide-react';
import { ProfessionalSchool, CreateProfessionalSchoolDTO, UpdateProfessionalSchoolDTO } from '../types/schoolTypes';

interface SchoolModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmitCreate: (data: CreateProfessionalSchoolDTO) => Promise<void>;
  onSubmitUpdate: (code: string, data: UpdateProfessionalSchoolDTO) => Promise<void>;
  schoolToEdit: ProfessionalSchool | null;
}

export const SchoolModal: React.FC<SchoolModalProps> = ({
  isOpen,
  onClose,
  onSubmitCreate,
  onSubmitUpdate,
  schoolToEdit,
}) => {
  const [schoolKey, setSchoolKey] = useState('');
  const [name, setName] = useState('');
  const [isActive, setIsActive] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const isEditing = !!schoolToEdit;

  useEffect(() => {
    if (schoolToEdit) {
      setSchoolKey(schoolToEdit.schoolKey);
      setName(schoolToEdit.name);
      setIsActive(schoolToEdit.isActive);
    } else {
      setSchoolKey('');
      setName('');
      setIsActive(true);
    }
    setErrorMsg(null);
  }, [schoolToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    const keyClean = schoolKey.trim().toUpperCase();
    const nameClean = name.trim();

    if (!keyClean || keyClean.length < 2 || keyClean.length > 50) {
      setErrorMsg('La clave debe tener entre 2 y 50 caracteres.');
      return;
    }

    const keyRegex = /^[A-Za-z0-9_-]+$/;
    if (!keyRegex.test(keyClean)) {
      setErrorMsg('La clave solo puede contener letras, números, guiones y guiones bajos (ej. EPIS, EP-MED).');
      return;
    }

    if (!nameClean || nameClean.length < 3 || nameClean.length > 150) {
      setErrorMsg('El nombre debe tener entre 3 y 150 caracteres.');
      return;
    }

    try {
      setIsSubmitting(true);
      if (isEditing && schoolToEdit) {
        await onSubmitUpdate(schoolToEdit.code, {
          schoolKey: keyClean !== schoolToEdit.schoolKey ? keyClean : undefined,
          name: nameClean !== schoolToEdit.name ? nameClean : undefined,
          isActive: isActive !== schoolToEdit.isActive ? isActive : undefined,
        });
      } else {
        await onSubmitCreate({
          schoolKey: keyClean,
          name: nameClean,
        });
      }
      onClose();
    } catch (err: any) {
      const serverMessage = err.response?.data?.message || 'Error al guardar la escuela profesional. Por favor reintente.';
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
              <GraduationCap className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                {isEditing ? 'Editar Escuela Profesional' : 'Nueva Escuela Profesional'}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {isEditing ? 'Modifica los datos de la carrera profesional' : 'Registra una nueva carrera académica'}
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
              Clave / Siglas <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              value={schoolKey}
              onChange={(e) => setSchoolKey(e.target.value.toUpperCase())}
              placeholder="Ej. EPIS, EPMED, EP-ADM"
              required
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm font-mono tracking-wider transition-all"
            />
            <p className="text-[11px] text-slate-400">
              Identificador único (letras mayúsculas, números, guiones).
            </p>
          </div>

          {/* Campo Nombre Completo */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
              Nombre de la Escuela <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ej. Ingeniería de Sistemas"
              required
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm transition-all"
            />
          </div>

          {/* Switch Estado Activo (Sólo en Edición) */}
          {isEditing && (
            <div className="pt-2 flex items-center justify-between p-3 rounded-xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800">
              <div className="flex flex-col">
                <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                  Estado de la Escuela
                </span>
                <span className="text-[11px] text-slate-400">
                  Las escuelas inactivas no aparecerán en nuevos registros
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
                <span>{isEditing ? 'Guardar Cambios' : 'Crear Escuela'}</span>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
