import React, { useState, useEffect, useCallback } from 'react';
import { UserCheck, Plus, Search, Loader2, AlertCircle, CheckCircle, Mail, Award, X } from 'lucide-react';
import { sessionsApi } from '../api/sessionsApi';
import { Speaker, AcademicDegree, CreateSpeakerDTO } from '../types/sessionTypes';

export const SpeakerTab: React.FC = () => {
  const [speakers, setSpeakers] = useState<Speaker[]>([]);
  const [academicDegrees, setAcademicDegrees] = useState<AcademicDegree[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  // Form states
  const [names, setNames] = useState('');
  const [paternalSurname, setPaternalSurname] = useState('');
  const [maternalSurname, setMaternalSurname] = useState('');
  const [academicDegreeCode, setAcademicDegreeCode] = useState('');
  const [biography, setBiography] = useState('');

  const fetchSpeakers = useCallback(async () => {
    try {
      setIsLoading(true);
      const data = await sessionsApi.getSpeakers(searchTerm.trim() || undefined);
      setSpeakers(data.content);
    } catch (err) {
      console.error('Error al cargar ponentes:', err);
    } finally {
      setIsLoading(false);
    }
  }, [searchTerm]);

  useEffect(() => {
    fetchSpeakers();
  }, [fetchSpeakers]);

  useEffect(() => {
    sessionsApi.getAcademicDegrees(true)
      .then(res => setAcademicDegrees(res.content))
      .catch(err => console.error('Error al cargar grados académicos:', err));
  }, []);

  const showToast = (msg: string) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(null), 4000);
  };

  const handleCreateSpeaker = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    if (!names.trim() || !paternalSurname.trim()) {
      setErrorMsg('Los nombres y el apellido paterno son obligatorios.');
      return;
    }

    try {
      setIsSubmitting(true);
      await sessionsApi.createSpeaker({
        names: names.trim(),
        paternalSurname: paternalSurname.trim(),
        maternalSurname: maternalSurname.trim() || undefined,
        academicDegreeCode: academicDegreeCode || undefined,
        biography: biography.trim() || undefined,
      });

      showToast(`Ponente "${names} ${paternalSurname}" registrado con éxito.`);
      setIsModalOpen(false);
      setNames('');
      setPaternalSurname('');
      setMaternalSurname('');
      setAcademicDegreeCode('');
      setBiography('');
      fetchSpeakers();
    } catch (err: any) {
      const msg = err.response?.data?.message || 'Error al guardar el ponente.';
      setErrorMsg(msg);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleToggleActive = async (speaker: Speaker) => {
    try {
      await sessionsApi.updateSpeaker(speaker.code, {
        isActive: !speaker.isActive,
      });
      showToast(
        `Ponente "${speaker.fullName || speaker.names}" ${!speaker.isActive ? 'activado' : 'desactivado'} correctamente.`
      );
      fetchSpeakers();
    } catch (err) {
      showToast('No se pudo cambiar el estado del ponente.');
    }
  };

  return (
    <div className="space-y-4">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="fixed bottom-6 right-6 z-50 bg-slate-900 text-white px-4 py-3 rounded-xl shadow-2xl border border-slate-700 text-xs font-medium flex items-center gap-2 animate-bounce">
          <CheckCircle className="w-4 h-4 text-[#3EC4AB]" />
          <span>{toastMsg}</span>
        </div>
      )}

      {/* Header local y acciones */}
      <div className="flex flex-col sm:flex-row items-center justify-between gap-3 p-4 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm">
        <div className="relative w-full sm:w-80">
          <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input
            type="text"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            placeholder="Buscar por nombre o apellidos de ponente..."
            className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
          />
        </div>

        <button
          onClick={() => setIsModalOpen(true)}
          className="w-full sm:w-auto px-4 py-2 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-semibold rounded-xl text-xs shadow-md flex items-center justify-center gap-2 transition-all shrink-0"
        >
          <Plus className="w-4 h-4" />
          <span>Paso 1: Registrar Nuevo Ponente</span>
        </button>
      </div>

      {/* Grid de Ponentes */}
      {isLoading ? (
        <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-12 flex flex-col items-center justify-center min-h-[250px] gap-3">
          <Loader2 className="w-8 h-8 text-[#3EC4AB] animate-spin" />
          <span className="text-xs text-slate-400 font-medium">Cargando catálogo de ponentes...</span>
        </div>
      ) : speakers.length === 0 ? (
        <div className="w-full bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 p-10 flex flex-col items-center justify-center text-center gap-3">
          <UserCheck className="w-10 h-10 text-slate-400" />
          <h4 className="text-sm font-semibold text-slate-800 dark:text-slate-200">
            No hay ponentes registrados
          </h4>
          <p className="text-xs text-slate-400 max-w-sm">
            Registra a los expositores universitarios o internacionales que participarán en las conferencias.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {speakers.map((speaker) => (
            <div
              key={speaker.code}
              className="p-4 bg-white dark:bg-slate-900 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm flex flex-col justify-between space-y-3"
            >
              <div className="flex items-start gap-3">
                <div className="w-10 h-10 rounded-xl bg-teal-50 dark:bg-teal-950 text-[#3EC4AB] flex items-center justify-center font-bold text-sm shrink-0 border border-teal-200/60 dark:border-teal-800/60">
                  {speaker.names[0]}
                  {speaker.paternalSurname[0]}
                </div>
                <div className="min-w-0">
                  <div className="flex items-center gap-1.5 flex-wrap">
                    <h4 className="font-bold text-sm text-slate-900 dark:text-white truncate">
                      {speaker.fullName || `${speaker.names} ${speaker.paternalSurname}`}
                    </h4>
                    {speaker.academicDegree && (
                      <span className="px-2 py-0.5 bg-teal-50 dark:bg-teal-950/60 text-[#3EC4AB] text-[10px] font-bold rounded-md border border-teal-200/50 dark:border-teal-800/50 flex items-center gap-1 shrink-0">
                        <Award className="w-3 h-3" />
                        {speaker.academicDegree.degreeKey}
                      </span>
                    )}
                  </div>
                  {speaker.academicDegree && (
                    <p className="text-[11px] text-teal-600 dark:text-teal-400 font-medium">
                      {speaker.academicDegree.description}
                    </p>
                  )}
                  <p className="text-xs text-slate-500 dark:text-slate-400 line-clamp-2 mt-0.5">
                    {speaker.biography || 'Expositor invitado para congresos académicos.'}
                  </p>
                </div>
              </div>

              <div className="pt-2 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-[11px]">
                {speaker.isActive ? (
                  <span className="inline-flex items-center gap-1 text-emerald-600 dark:text-emerald-400 font-semibold">
                    <CheckCircle className="w-3 h-3" /> Activo
                  </span>
                ) : (
                  <span className="inline-flex items-center gap-1 text-slate-400 font-semibold">
                    Inactivo
                  </span>
                )}

                <button
                  onClick={() => handleToggleActive(speaker)}
                  className={`text-[11px] font-semibold px-2.5 py-1 rounded-lg transition-colors ${
                    speaker.isActive
                      ? 'text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-950/30'
                      : 'text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/30'
                  }`}
                >
                  {speaker.isActive ? 'Desactivar' : 'Activar'}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Modal Alta de Ponente */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-md bg-white dark:bg-slate-900 rounded-2xl shadow-2xl border border-slate-100 dark:border-slate-800 overflow-hidden">
            <div className="flex items-center justify-between px-6 py-4 border-b border-slate-100 dark:border-slate-800 bg-slate-50/50 dark:bg-slate-900/50">
              <div className="flex items-center gap-2.5">
                <UserCheck className="w-5 h-5 text-[#3EC4AB]" />
                <h3 className="font-bold text-slate-900 dark:text-white text-sm">
                  Registrar Ponente / Expositor
                </h3>
              </div>
              <button onClick={() => setIsModalOpen(false)} className="text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateSpeaker} className="p-6 space-y-4">
              {errorMsg && (
                <div className="p-3 rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 text-red-700 text-xs flex items-center gap-2">
                  <AlertCircle className="w-4 h-4 shrink-0 text-red-500" />
                  <span>{errorMsg}</span>
                </div>
              )}

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase">
                  Nombres <span className="text-red-500">*</span>
                </label>
                <input
                  type="text"
                  value={names}
                  onChange={(e) => setNames(e.target.value)}
                  placeholder="Ej. Juan Carlos"
                  required
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1">
                  <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase">
                    Apellido Paterno <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    value={paternalSurname}
                    onChange={(e) => setPaternalSurname(e.target.value)}
                    placeholder="Pérez"
                    required
                    className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>

                <div className="space-y-1">
                  <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase">
                    Apellido Materno
                  </label>
                  <input
                    type="text"
                    value={maternalSurname}
                    onChange={(e) => setMaternalSurname(e.target.value)}
                    placeholder="García"
                    className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>
              </div>

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase">
                  Grado Académico
                </label>
                <select
                  value={academicDegreeCode}
                  onChange={(e) => setAcademicDegreeCode(e.target.value)}
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                >
                  <option value="">-- Sin grado académico especificado --</option>
                  {academicDegrees.map((deg) => (
                    <option key={deg.code} value={deg.code}>
                      {deg.degreeKey} - {deg.description}
                    </option>
                  ))}
                </select>
              </div>

              <div className="space-y-1">
                <label className="text-xs font-semibold text-slate-700 dark:text-slate-300 uppercase">
                  Biografía / Institución
                </label>
                <textarea
                  value={biography}
                  onChange={(e) => setBiography(e.target.value)}
                  placeholder="Doctor en Ciencias de la Computación, Investigador principal..."
                  rows={3}
                  className="w-full px-3.5 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              <div className="pt-3 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
                <button
                  type="button"
                  onClick={() => setIsModalOpen(false)}
                  className="px-4 py-2 text-xs font-medium text-slate-500 hover:bg-slate-100 rounded-xl"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="px-4 py-2 bg-[#3EC4AB] text-slate-950 font-semibold text-xs rounded-xl shadow-md flex items-center gap-1.5"
                >
                  {isSubmitting ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <span>Guardar Ponente</span>}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
