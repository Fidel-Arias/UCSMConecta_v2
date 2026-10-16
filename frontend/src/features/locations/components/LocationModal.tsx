import React, { useState, useEffect } from 'react';
import { X, MapPin, Building2, Users, FileText, CheckCircle2, AlertCircle } from 'lucide-react';
import type { LocationResponse, CreateLocationRequest, UpdateLocationRequest } from '../types/locationTypes';

interface LocationModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmitCreate: (dto: CreateLocationRequest) => Promise<void>;
  onSubmitUpdate: (code: string, dto: UpdateLocationRequest) => Promise<void>;
  locationToEdit?: LocationResponse | null;
}

export const LocationModal: React.FC<LocationModalProps> = ({
  isOpen,
  onClose,
  onSubmitCreate,
  onSubmitUpdate,
  locationToEdit,
}) => {
  const isEdit = Boolean(locationToEdit);

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [capacity, setCapacity] = useState<number | ''>('');
  const [isActive, setIsActive] = useState(true);

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (locationToEdit) {
      setName(locationToEdit.name || '');
      setDescription(locationToEdit.description || '');
      setCapacity(locationToEdit.capacity ?? '');
      setIsActive(locationToEdit.isActive);
    } else {
      setName('');
      setDescription('');
      setCapacity('');
      setIsActive(true);
    }
    setError(null);
  }, [locationToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    const trimmedName = name.trim();
    if (!trimmedName || trimmedName.length < 2) {
      setError('El nombre de la ubicación debe tener al menos 2 caracteres.');
      return;
    }

    const parsedCapacity = capacity !== '' ? Number(capacity) : undefined;
    if (parsedCapacity !== undefined && (isNaN(parsedCapacity) || parsedCapacity < 1)) {
      setError('La capacidad debe ser un número entero mayor a cero.');
      return;
    }

    try {
      setIsSubmitting(true);
      if (isEdit && locationToEdit) {
        const updateDto: UpdateLocationRequest = {
          name: trimmedName,
          description: description.trim() || undefined,
          capacity: parsedCapacity,
          isActive,
        };
        await onSubmitUpdate(locationToEdit.code, updateDto);
      } else {
        const createDto: CreateLocationRequest = {
          name: trimmedName,
          description: description.trim() || undefined,
          capacity: parsedCapacity,
        };
        await onSubmitCreate(createDto);
      }
      onClose();
    } catch (err: any) {
      const msg = err?.response?.data?.message || err?.message || 'Error al procesar la solicitud.';
      setError(msg);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-2xl w-full max-w-md overflow-hidden relative group">
        
        {/* Encabezado */}
        <div className="px-6 py-4 bg-slate-900 text-white flex items-center justify-between border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-[#3EC4AB]/20 text-[#3EC4AB] flex items-center justify-center">
              <MapPin className="w-4 h-4" />
            </div>
            <div>
              <h2 className="text-sm font-bold tracking-tight">
                {isEdit ? 'Editar Ubicación' : 'Nueva Ubicación'}
              </h2>
              <p className="text-[10px] text-slate-400">
                {isEdit ? 'Modifica los datos del aula o auditorio' : 'Registra un aula o recinto para ponencias'}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-full hover:bg-slate-800 text-slate-400 hover:text-white transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Formulario */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="p-3 bg-red-500/10 border border-red-500/20 rounded-xl text-red-500 text-xs flex items-center gap-2 animate-shake">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {/* Nombre */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
              <Building2 className="w-3.5 h-3.5 text-[#3EC4AB]" />
              <span>Nombre de la Ubicación / Aula *</span>
            </label>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ej. Auditorio Miguel Grau, Aula 302..."
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            />
          </div>

          {/* Capacidad Máxima */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
              <Users className="w-3.5 h-3.5 text-[#3EC4AB]" />
              <span>Capacidad de Aforo (N° Participantes)</span>
            </label>
            <input
              type="number"
              min="1"
              value={capacity}
              onChange={(e) => setCapacity(e.target.value === '' ? '' : Number(e.target.value))}
              placeholder="Ej. 150 (opcional)"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            />
            <p className="text-[10px] text-slate-400">
              Permite validar el límite máximo de estudiantes registrados en tiempo real.
            </p>
          </div>

          {/* Descripción / Referencia */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 flex items-center gap-1.5">
              <FileText className="w-3.5 h-3.5 text-[#3EC4AB]" />
              <span>Descripción / Referencia de Pabellón</span>
            </label>
            <textarea
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Ej. Pabellón B - 3er Piso. Campus Central UCSM."
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] resize-none"
            />
          </div>

          {/* Toggle Estado (Solo en Edición) */}
          {isEdit && (
            <div className="pt-2 border-t border-slate-200 dark:border-slate-800 flex items-center justify-between">
              <div>
                <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                  Estado de Disponibilidad
                </span>
                <p className="text-[10px] text-slate-400">
                  {isActive ? 'Ubicación disponible para eventos' : 'Ubicación desactivada temporalmente'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setIsActive(!isActive)}
                className={`w-11 h-6 flex items-center rounded-full p-1 transition-colors ${
                  isActive ? 'bg-[#3EC4AB]' : 'bg-slate-300 dark:bg-slate-700'
                }`}
              >
                <div
                  className={`bg-white w-4 h-4 rounded-full shadow-md transform transition-transform ${
                    isActive ? 'translate-x-5' : 'translate-x-0'
                  }`}
                />
              </button>
            </div>
          )}

          {/* Botones */}
          <div className="pt-4 flex items-center justify-end gap-2.5 border-t border-slate-100 dark:border-slate-800">
            <button
              type="button"
              onClick={onClose}
              className="py-2.5 px-4 rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 font-semibold text-xs hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="py-2.5 px-5 rounded-xl bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold text-xs shadow-lg shadow-[#3EC4AB]/20 flex items-center gap-2 transition-all disabled:opacity-50"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>{isSubmitting ? 'Guardando...' : isEdit ? 'Guardar Cambios' : 'Crear Ubicación'}</span>
            </button>
          </div>
        </form>

      </div>
    </div>
  );
};
