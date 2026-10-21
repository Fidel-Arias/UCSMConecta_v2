import React, { useState, useEffect } from 'react';
import { X, Calendar, Building2, Loader2, AlertCircle, Award, Coffee } from 'lucide-react';
import { Congress, CreateCongressDTO, UpdateCongressDTO } from '../types/congressTypes';
import { schoolsApi } from '../../schools/api/schoolsApi';
import { ProfessionalSchool } from '../../schools/types/schoolTypes';

interface CongressModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmitCreate: (data: CreateCongressDTO) => Promise<void>;
  onSubmitUpdate: (code: string, data: UpdateCongressDTO) => Promise<void>;
  congressToEdit: Congress | null;
}

export const CongressModal: React.FC<CongressModalProps> = ({
  isOpen,
  onClose,
  onSubmitCreate,
  onSubmitUpdate,
  congressToEdit,
}) => {
  const [acronym, setAcronym] = useState('');
  const [name, setName] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [minAttendanceRequired, setMinAttendanceRequired] = useState<number>(3);
  const [maxRefreshmentsAllowed, setMaxRefreshmentsAllowed] = useState<number>(5);
  const [dailyRefreshmentLimit, setDailyRefreshmentLimit] = useState<number>(1);
  const [professionalSchoolCode, setProfessionalSchoolCode] = useState('');
  const [isActive, setIsActive] = useState(true);

  const [schools, setSchools] = useState<ProfessionalSchool[]>([]);
  const [isLoadingSchools, setIsLoadingSchools] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const isEditing = !!congressToEdit;

  useEffect(() => {
    if (isOpen) {
      // Cargar lista de escuelas profesionales activas para el selector
      const loadSchools = async () => {
        try {
          setIsLoadingSchools(true);
          const data = await schoolsApi.getSchools({ size: 100, active: true });
          setSchools(data.content);
        } catch (err) {
          console.error('Error al cargar escuelas profesionales:', err);
        } finally {
          setIsLoadingSchools(false);
        }
      };
      loadSchools();
    }
  }, [isOpen]);

  useEffect(() => {
    if (congressToEdit) {
      setAcronym(congressToEdit.acronym);
      setName(congressToEdit.name);
      setStartDate(congressToEdit.startDate);
      setEndDate(congressToEdit.endDate);
      setMinAttendanceRequired(congressToEdit.minAttendanceRequired);
      setMaxRefreshmentsAllowed(congressToEdit.maxRefreshmentsAllowed);
      setDailyRefreshmentLimit(congressToEdit.dailyRefreshmentLimit);
      setProfessionalSchoolCode(congressToEdit.professionalSchool.code);
      setIsActive(congressToEdit.isActive);
    } else {
      setAcronym('');
      setName('');
      setStartDate(new Date().toISOString().split('T')[0]);
      setEndDate(new Date().toISOString().split('T')[0]);
      setMinAttendanceRequired(3);
      setMaxRefreshmentsAllowed(5);
      setDailyRefreshmentLimit(1);
      setProfessionalSchoolCode('');
      setIsActive(true);
    }
    setErrorMsg(null);
  }, [congressToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    const acrClean = acronym.trim().toUpperCase();
    const nameClean = name.trim();

    if (!acrClean || acrClean.length < 2 || acrClean.length > 50) {
      setErrorMsg('Las siglas deben tener entre 2 y 50 caracteres (ej. CONIS2026).');
      return;
    }

    if (!nameClean || nameClean.length < 3 || nameClean.length > 200) {
      setErrorMsg('El nombre debe tener entre 3 y 200 caracteres.');
      return;
    }

    if (!startDate || !endDate) {
      setErrorMsg('Debes seleccionar las fechas de inicio y fin del congreso.');
      return;
    }

    if (new Date(startDate) > new Date(endDate)) {
      setErrorMsg('La fecha de inicio no puede ser posterior a la fecha de fin.');
      return;
    }

    if (!professionalSchoolCode) {
      setErrorMsg('Por favor, selecciona una Escuela Profesional.');
      return;
    }

    try {
      setIsSubmitting(true);
      if (isEditing && congressToEdit) {
        await onSubmitUpdate(congressToEdit.code, {
          acronym: acrClean !== congressToEdit.acronym ? acrClean : undefined,
          name: nameClean !== congressToEdit.name ? nameClean : undefined,
          startDate: startDate !== congressToEdit.startDate ? startDate : undefined,
          endDate: endDate !== congressToEdit.endDate ? endDate : undefined,
          minAttendanceRequired: minAttendanceRequired !== congressToEdit.minAttendanceRequired ? minAttendanceRequired : undefined,
          maxRefreshmentsAllowed: maxRefreshmentsAllowed !== congressToEdit.maxRefreshmentsAllowed ? maxRefreshmentsAllowed : undefined,
          dailyRefreshmentLimit: dailyRefreshmentLimit !== congressToEdit.dailyRefreshmentLimit ? dailyRefreshmentLimit : undefined,
          professionalSchoolCode: professionalSchoolCode !== congressToEdit.professionalSchool.code ? professionalSchoolCode : undefined,
          isActive: isActive !== congressToEdit.isActive ? isActive : undefined,
        });
      } else {
        await onSubmitCreate({
          acronym: acrClean,
          name: nameClean,
          startDate,
          endDate,
          minAttendanceRequired,
          maxRefreshmentsAllowed,
          dailyRefreshmentLimit,
          professionalSchoolCode,
        });
      }
      onClose();
    } catch (err: any) {
      const serverMessage = err.response?.data?.message || 'Error al guardar el congreso. Por favor verifica los campos.';
      setErrorMsg(serverMessage);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in overflow-y-auto">
      <div 
        className="relative w-full max-w-2xl bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden my-8"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Modal Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-900/50">
          <div className="flex items-center gap-3">
            <div className="p-2 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Calendar className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-slate-900 dark:text-white text-base">
                {isEditing ? 'Editar Congreso' : 'Nuevo Congreso Académico'}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {isEditing ? 'Modifica los parámetros y fechas del congreso' : 'Registra un evento congresal en la UCSM'}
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

        {/* Formulario */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4 max-h-[80vh] overflow-y-auto">
          {errorMsg && (
            <div className="p-3.5 rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-red-700 dark:text-red-300 text-xs flex items-start gap-2.5">
              <AlertCircle className="w-4 h-4 text-red-500 shrink-0 mt-0.5" />
              <span>{errorMsg}</span>
            </div>
          )}

          {/* Siglas y Nombre del Congreso */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Siglas <span className="text-red-500">*</span>
              </label>
              <input
                type="text"
                value={acronym}
                onChange={(e) => setAcronym(e.target.value.toUpperCase())}
                placeholder="CONIS2026"
                required
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] text-sm font-mono tracking-wider"
              />
            </div>

            <div className="sm:col-span-2 space-y-1.5">
              <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Nombre del Congreso <span className="text-red-500">*</span>
              </label>
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Congreso Internacional de Sistemas"
                required
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] text-sm"
              />
            </div>
          </div>

          {/* Escuela Profesional Organizadora */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider flex items-center justify-between">
              <span>Escuela Profesional Organizadora <span className="text-red-500">*</span></span>
              {isLoadingSchools && <Loader2 className="w-3 h-3 animate-spin text-[#3EC4AB]" />}
            </label>
            <div className="relative">
              <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
              <select
                value={professionalSchoolCode}
                onChange={(e) => setProfessionalSchoolCode(e.target.value)}
                required
                className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-sm focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              >
                <option value="">-- Seleccionar Escuela Profesional --</option>
                {schools.map((school) => (
                  <option key={school.code} value={school.code}>
                    [{school.schoolKey}] {school.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Rango de Fechas */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Fecha Inicio <span className="text-red-500">*</span>
              </label>
              <input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                required
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-sm focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              />
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Fecha Fin <span className="text-red-500">*</span>
              </label>
              <input
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                required
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-sm focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
              />
            </div>
          </div>

          {/* Parámetros de Certificación y Refrigerios */}
          <div className="p-4 rounded-xl bg-slate-50 dark:bg-slate-800/40 border border-slate-100 dark:border-slate-800 space-y-3">
            <h4 className="text-xs font-bold text-slate-800 dark:text-slate-200 uppercase tracking-wider flex items-center gap-2">
              <Award className="w-4 h-4 text-[#3EC4AB]" />
              Reglas de Certificación y Refrigerios
            </h4>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div className="space-y-1">
                <label className="text-[11px] font-medium text-slate-600 dark:text-slate-400">
                  Asistencia Mínima (Sesiones)
                </label>
                <input
                  type="number"
                  min="0"
                  max="1000"
                  value={minAttendanceRequired}
                  onChange={(e) => setMinAttendanceRequired(Number(e.target.value))}
                  required
                  className="w-full px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold"
                />
              </div>

              <div className="space-y-1">
                <label className="text-[11px] font-medium text-slate-600 dark:text-slate-400">
                  Total Refrigerios Máximos
                </label>
                <input
                  type="number"
                  min="0"
                  max="100"
                  value={maxRefreshmentsAllowed}
                  onChange={(e) => setMaxRefreshmentsAllowed(Number(e.target.value))}
                  required
                  className="w-full px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold"
                />
              </div>

              <div className="space-y-1">
                <label className="text-[11px] font-medium text-slate-600 dark:text-slate-400">
                  Límite Diario Refrigerios
                </label>
                <input
                  type="number"
                  min="0"
                  max="20"
                  value={dailyRefreshmentLimit}
                  onChange={(e) => setDailyRefreshmentLimit(Number(e.target.value))}
                  required
                  className="w-full px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold"
                />
              </div>
            </div>
          </div>

          {/* Switch Activo en Edición */}
          {isEditing && (
            <div className="flex items-center justify-between p-3 rounded-xl bg-slate-50 dark:bg-slate-800/50 border border-slate-100 dark:border-slate-800">
              <span className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                Estado del Congreso (Activo / Inactivo)
              </span>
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
                <span>{isEditing ? 'Guardar Cambios' : 'Crear Congreso'}</span>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
