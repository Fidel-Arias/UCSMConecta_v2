import React, { useState, useEffect } from 'react';
import { 
  X, 
  CheckCircle2, 
  AlertTriangle, 
  Loader2, 
  User, 
  Mail, 
  Building2, 
  BadgeCheck, 
  Lock,
  Edit3,
  ShieldAlert
} from 'lucide-react';
import { participantsApi } from '../api/participantsApi';
import { schoolsApi } from '../../schools/api/schoolsApi';
import { ParticipantCongressResponse, ParticipantTypeResponse } from '../types/participantTypes';
import { ProfessionalSchool } from '../../schools/types/schoolTypes';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  participantItem: ParticipantCongressResponse | null;
  onSuccess: (msg: string) => void;
}

export const EditParticipantModal: React.FC<Props> = ({
  isOpen,
  onClose,
  participantItem,
  onSuccess,
}) => {
  const [names, setNames] = useState('');
  const [paternalSurname, setPaternalSurname] = useState('');
  const [maternalSurname, setMaternalSurname] = useState('');
  const [documentNumber, setDocumentNumber] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [selectedParticipantTypeCode, setSelectedParticipantTypeCode] = useState('');
  const [selectedSchoolCode, setSelectedSchoolCode] = useState('');
  const [isActive, setIsActive] = useState(true);

  // Catálogos
  const [participantTypes, setParticipantTypes] = useState<ParticipantTypeResponse[]>([]);
  const [schools, setSchools] = useState<ProfessionalSchool[]>([]);

  // Estados UI
  const [isLoadingDetails, setIsLoadingDetails] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen || !participantItem) {
      setErrorMessage(null);
      setPassword('');
      return;
    }

    const loadData = async () => {
      setIsLoadingDetails(true);
      setErrorMessage(null);
      setPassword('');

      try {
        // Cargar catálogos y detalles del participante en paralelo (sin filtrar active para tener todos los tipos)
        const [types, schoolsRes, details] = await Promise.all([
          participantsApi.getParticipantTypes(),
          schoolsApi.getSchools({ size: 100 }),
          participantsApi.getParticipantByCode(participantItem.participant.code).catch(() => null),
        ]);

        let allTypes = types;
        // Si el detalle tiene un tipo que no estuviera en la lista, agregarlo
        if (details?.participantType && !allTypes.some((t) => t.code === details.participantType.code)) {
          allTypes = [...allTypes, { ...details.participantType, isActive: true }];
        }

        setParticipantTypes(allTypes);
        setSchools(schoolsRes.content);

        if (details) {
          setNames(details.person.names || '');
          setPaternalSurname(details.person.paternalSurname || '');
          setMaternalSurname(details.person.maternalSurname || '');
          setDocumentNumber(details.person.documentNumber || '');
          setEmail(details.person.email || '');
          setSelectedParticipantTypeCode(details.participantType.code);
          setSelectedSchoolCode(details.professionalSchool.code);
          setIsActive(details.isActive);
        } else {
          // Fallback con los datos resumidos
          setNames(participantItem.participant.fullName);
          setPaternalSurname('');
          setMaternalSurname('');
          setDocumentNumber(participantItem.participant.documentNumber);
          setEmail(participantItem.participant.email || '');
          setSelectedSchoolCode(participantItem.participant.professionalSchoolCode);
          const matchedType = allTypes.find(
            (t) => t.typeKey === participantItem.participant.participantType || t.description === participantItem.participant.participantType
          );
          if (matchedType) {
            setSelectedParticipantTypeCode(matchedType.code);
          } else if (allTypes.length > 0) {
            setSelectedParticipantTypeCode(allTypes[0].code);
          }
          setIsActive(true);
        }
      } catch (err: any) {
        console.error('Error al cargar datos del participante:', err);
        setErrorMessage('Error al cargar los datos del participante.');
      } finally {
        setIsLoadingDetails(false);
      }
    };

    loadData();
  }, [isOpen, participantItem]);

  if (!isOpen || !participantItem) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);

    if (!names.trim()) {
      setErrorMessage('El nombre es obligatorio.');
      return;
    }
    if (!paternalSurname.trim()) {
      setErrorMessage('El apellido paterno es obligatorio.');
      return;
    }
    if (!documentNumber.trim()) {
      setErrorMessage('El número de documento es obligatorio.');
      return;
    }
    if (!selectedParticipantTypeCode) {
      setErrorMessage('Selecciona un tipo de participante.');
      return;
    }
    if (!selectedSchoolCode) {
      setErrorMessage('Selecciona una escuela profesional.');
      return;
    }

    try {
      setIsSubmitting(true);
      await participantsApi.updateParticipant(participantItem.participant.code, {
        names: names.trim(),
        paternalSurname: paternalSurname.trim(),
        maternalSurname: maternalSurname.trim() || undefined,
        documentNumber: documentNumber.trim(),
        email: email.trim() || undefined,
        password: password.trim() || undefined,
        participantTypeCode: selectedParticipantTypeCode,
        professionalSchoolCode: selectedSchoolCode,
        isActive,
      });

      onSuccess('Información del participante actualizada con éxito.');
      onClose();
    } catch (err: any) {
      console.error('Error al actualizar participante:', err);
      const serverMessage = err.response?.data?.message || err.message;
      setErrorMessage(serverMessage || 'No se pudo actualizar el participante.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-sm animate-fade-in overflow-y-auto">
      <div className="bg-white dark:bg-slate-900 rounded-3xl max-w-xl w-full border border-slate-200 dark:border-slate-800 shadow-2xl overflow-hidden my-8 animate-scale-up">
        {/* Cabecera */}
        <div className="p-6 bg-gradient-to-r from-slate-50 to-slate-100/50 dark:from-slate-800/50 dark:to-slate-800/20 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB] flex items-center justify-center">
              <Edit3 className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-bold text-slate-900 dark:text-white">
                Editar Participante
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Modifica los datos personales y académicos del participante
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Contenido / Formulario */}
        {isLoadingDetails ? (
          <div className="p-12 flex flex-col items-center justify-center gap-3">
            <Loader2 className="w-8 h-8 text-[#3EC4AB] animate-spin" />
            <span className="text-xs text-slate-400 font-medium">Cargando información del participante...</span>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="p-6 space-y-4">
            {/* Alerta de error */}
            {errorMessage && (
              <div className="p-3 bg-red-50 dark:bg-red-950/30 border border-red-200 dark:border-red-900/50 rounded-2xl flex items-start gap-2.5 text-xs text-red-600 dark:text-red-400">
                <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
                <span className="leading-relaxed">{errorMessage}</span>
              </div>
            )}

            {/* Documento y Correo */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                  N° Documento (DNI/CE) *
                </label>
                <input
                  type="text"
                  required
                  value={documentNumber}
                  onChange={(e) => setDocumentNumber(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs font-mono font-bold text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                  Correo Electrónico
                </label>
                <div className="relative">
                  <Mail className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="ejemplo@ucsm.edu.pe"
                    className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>
              </div>
            </div>

            {/* Nombres y Apellidos */}
            <div className="space-y-3">
              <div>
                <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                  Nombres *
                </label>
                <div className="relative">
                  <User className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                  <input
                    type="text"
                    required
                    value={names}
                    onChange={(e) => setNames(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs font-medium text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                    Apellido Paterno *
                  </label>
                  <input
                    type="text"
                    required
                    value={paternalSurname}
                    onChange={(e) => setPaternalSurname(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs font-medium text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>

                <div>
                  <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                    Apellido Materno
                  </label>
                  <input
                    type="text"
                    value={maternalSurname}
                    onChange={(e) => setMaternalSurname(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs font-medium text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  />
                </div>
              </div>
            </div>

            {/* Tipo de Participante y Escuela Profesional */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                  Tipo de Participante *
                </label>
                <div className="relative">
                  <BadgeCheck className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                  <select
                    value={selectedParticipantTypeCode}
                    onChange={(e) => setSelectedParticipantTypeCode(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  >
                    {participantTypes.map((type) => (
                      <option key={type.code} value={type.code}>
                        {type.description} ({type.typeKey})
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                  Escuela Profesional *
                </label>
                <div className="relative">
                  <Building2 className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                  <select
                    value={selectedSchoolCode}
                    onChange={(e) => setSelectedSchoolCode(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  >
                    {schools.map((sch) => (
                      <option key={sch.code} value={sch.code}>
                        [{sch.schoolKey}] {sch.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>

            {/* Nueva Contraseña (Opcional) */}
            <div>
              <label className="block text-[11px] font-bold uppercase text-slate-500 mb-1">
                Nueva Contraseña de Acceso <span className="text-[10px] lowercase text-slate-400">(opcional)</span>
              </label>
              <div className="relative">
                <Lock className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Dejar en blanco para conservar la actual"
                  className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                />
              </div>
              <p className="text-[10px] text-slate-400 mt-1">
                Si escribes una nueva contraseña, actualizará o creará la cuenta para la app móvil / portal.
              </p>
            </div>

            {/* Estado Activo */}
            <div className="pt-2 flex items-center justify-between p-3 rounded-2xl bg-slate-50 dark:bg-slate-800/40 border border-slate-200 dark:border-slate-700/60">
              <div>
                <span className="text-xs font-bold text-slate-800 dark:text-slate-200 block">
                  Estado del Participante
                </span>
                <span className="text-[10px] text-slate-400 block">
                  Habilita o deshabilita al participante en el sistema
                </span>
              </div>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={isActive}
                  onChange={(e) => setIsActive(e.target.checked)}
                  className="sr-only peer"
                />
                <div className="w-9 h-5 bg-slate-200 peer-focus:outline-none rounded-full peer dark:bg-slate-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-slate-300 after:border after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:bg-[#3EC4AB]"></div>
              </label>
            </div>

            {/* Acciones */}
            <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-200 dark:border-slate-800">
              <button
                type="button"
                onClick={onClose}
                disabled={isSubmitting}
                className="px-4 py-2 text-xs font-semibold text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white hover:bg-slate-100 dark:hover:bg-slate-800 rounded-xl transition-colors disabled:opacity-50"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={isSubmitting}
                className="px-5 py-2 text-xs font-bold text-white bg-[#3EC4AB] hover:bg-[#3EC4AB]/90 rounded-xl transition-all shadow-md shadow-[#3EC4AB]/20 flex items-center gap-2 disabled:opacity-50"
              >
                {isSubmitting ? (
                  <>
                    <Loader2 className="w-3.5 h-3.5 animate-spin" />
                    <span>Guardando cambios...</span>
                  </>
                ) : (
                  <>
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Guardar Cambios</span>
                  </>
                )}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};
