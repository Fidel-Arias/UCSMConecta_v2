import React, { useState, useEffect } from 'react';
import { X, Search, UserPlus, CheckCircle2, AlertTriangle, Loader2, User, Mail, Building2, BadgeCheck, Lock } from 'lucide-react';
import { participantsApi } from '../api/participantsApi';
import { schoolsApi } from '../../schools/api/schoolsApi';
import { ParticipantTypeResponse } from '../types/participantTypes';
import { ProfessionalSchool } from '../../schools/types/schoolTypes';

interface Props {
  isOpen: boolean;
  onClose: () => void;
  congressCode: string;
  congressName: string;
  onSuccess: (msg: string) => void;
}

export const RegisterParticipantModal: React.FC<Props> = ({
  isOpen,
  onClose,
  congressCode,
  congressName,
  onSuccess,
}) => {
  const [documentNumber, setDocumentNumber] = useState('');
  const [names, setNames] = useState('');
  const [paternalSurname, setPaternalSurname] = useState('');
  const [maternalSurname, setMaternalSurname] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [selectedParticipantTypeCode, setSelectedParticipantTypeCode] = useState('');
  const [selectedSchoolCode, setSelectedSchoolCode] = useState('');

  // Estados de catálogo y búsqueda
  const [participantTypes, setParticipantTypes] = useState<ParticipantTypeResponse[]>([]);
  const [schools, setSchools] = useState<ProfessionalSchool[]>([]);

  // Búsqueda y autocompletado
  const [isSearching, setIsSearching] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [existingPersonCode, setExistingPersonCode] = useState<string | null>(null);
  const [existingParticipantCode, setExistingParticipantCode] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [infoMessage, setInfoMessage] = useState<string | null>(null);

  useEffect(() => {
    if (isOpen) {
      // Cargar catálogos
      const loadCatalogs = async () => {
        try {
          const [types, schoolsRes] = await Promise.all([
            participantsApi.getParticipantTypes(),
            schoolsApi.getSchools({ size: 100 }),
          ]);
          setParticipantTypes(types);
          if (types.length > 0) setSelectedParticipantTypeCode(types[0].code);

          setSchools(schoolsRes.content);
          if (schoolsRes.content.length > 0) setSelectedSchoolCode(schoolsRes.content[0].code);
        } catch (err) {
          console.error('Error cargando catálogos:', err);
        }
      };
      loadCatalogs();
    } else {
      // Reset form
      setDocumentNumber('');
      setNames('');
      setPaternalSurname('');
      setMaternalSurname('');
      setEmail('');
      setPassword('');
      setExistingPersonCode(null);
      setExistingParticipantCode(null);
      setErrorMessage(null);
      setInfoMessage(null);
    }
  }, [isOpen]);

  const handleSearchDocument = async () => {
    if (!documentNumber || documentNumber.trim().length < 6) {
      setErrorMessage('Ingresa un número de documento válido (mínimo 6 caracteres).');
      return;
    }

    setIsSearching(true);
    setErrorMessage(null);
    setInfoMessage(null);

    try {
      // 1. Intentar buscar participante global existente
      const participant = await participantsApi.getParticipantByDocument(documentNumber);
      if (participant) {
        setExistingParticipantCode(participant.code);
        setExistingPersonCode(participant.person.code);
        setNames(participant.person.names);
        setPaternalSurname(participant.person.paternalSurname);
        setMaternalSurname(participant.person.maternalSurname || '');
        setEmail(participant.person.email || '');
        if (participant.participantType?.code) setSelectedParticipantTypeCode(participant.participantType.code);
        if (participant.professionalSchool?.code) setSelectedSchoolCode(participant.professionalSchool.code);
        setInfoMessage('✓ Participante encontrado en el sistema. Puedes proceder a inscribirlo al congreso.');
        setIsSearching(false);
        return;
      }

      // 2. Si no es participante, buscar persona existente
      const person = await participantsApi.getPersonByDocument(documentNumber);
      if (person) {
        setExistingPersonCode(person.code);
        setNames(person.names);
        setPaternalSurname(person.paternalSurname);
        setMaternalSurname(person.maternalSurname || '');
        setEmail(person.email || '');
        setInfoMessage('✓ Persona encontrada en base de datos. Selecciona su tipo y escuela para registrarlo.');
        setIsSearching(false);
        return;
      }

      // 3. No existe
      setExistingPersonCode(null);
      setExistingParticipantCode(null);
      setInfoMessage('Ficha nueva: La persona no existe en el sistema. Se creará su cuenta de acceso móvil con su DNI.');
    } catch (err: any) {
      setErrorMessage('Error al realizar la búsqueda de documento.');
    } finally {
      setIsSearching(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);

    if (!documentNumber.trim()) {
      setErrorMessage('El número de documento es obligatorio.');
      return;
    }

    if (!existingParticipantCode && (!names.trim() || !paternalSurname.trim())) {
      setErrorMessage('Los nombres y el apellido paterno son obligatorios para nuevos registros.');
      return;
    }

    if (!selectedParticipantTypeCode || !selectedSchoolCode) {
      setErrorMessage('Debes seleccionar el tipo de participante y la escuela profesional.');
      return;
    }

    setIsSubmitting(true);

    try {
      let finalParticipantCode = existingParticipantCode;

      // Paso A: Crear Persona si no existe (crea UserAccount con contraseña)
      let targetPersonCode = existingPersonCode;
      if (!targetPersonCode) {
        const newPerson = await participantsApi.createPerson({
          documentNumber: documentNumber.trim(),
          names: names.trim(),
          paternalSurname: paternalSurname.trim(),
          maternalSurname: maternalSurname.trim() || undefined,
          email: email.trim() || undefined,
          password: password.trim() || undefined,
        });
        targetPersonCode = newPerson.code;
      }

      // Paso B: Crear Participante global si no existe
      if (!finalParticipantCode) {
        const newParticipant = await participantsApi.createParticipant({
          personCode: targetPersonCode,
          participantTypeCode: selectedParticipantTypeCode,
          professionalSchoolCode: selectedSchoolCode,
        });
        finalParticipantCode = newParticipant.code;
      }

      // Paso C: Inscribir al Congreso
      await participantsApi.registerParticipantToCongress(congressCode, finalParticipantCode);

      onSuccess(`Participante inscrito exitosamente. Cuenta de app móvil activada (Clave inicial: ${password.trim() || documentNumber.trim()}).`);
      onClose();
    } catch (err: any) {
      console.error('Error al registrar e inscribir:', err);
      const apiMsg = err.response?.data?.message || 'Error al completar la inscripción del participante.';
      setErrorMessage(apiMsg);
    } finally {
      setIsSubmitting(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-2xl w-full max-w-lg overflow-hidden">
        {/* Header Modal */}
        <div className="px-6 py-4 bg-slate-900 text-white flex items-center justify-between border-b border-slate-800">
          <div className="flex items-center gap-2">
            <UserPlus className="w-5 h-5 text-[#3EC4AB]" />
            <h3 className="font-bold text-sm text-white">Inscripción Individual de Participante</h3>
          </div>
          <button
            onClick={onClose}
            className="p-1 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4 text-xs">
          {/* Alertas */}
          {infoMessage && (
            <div className="p-3 rounded-xl bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 flex items-center gap-2 font-medium">
              <BadgeCheck className="w-4 h-4 shrink-0 text-blue-500" />
              <span>{infoMessage}</span>
            </div>
          )}

          {errorMessage && (
            <div className="p-3 rounded-xl bg-rose-50 dark:bg-rose-950/40 text-rose-700 dark:text-rose-300 flex items-center gap-2 font-medium">
              <AlertTriangle className="w-4 h-4 shrink-0 text-rose-500" />
              <span>{errorMessage}</span>
            </div>
          )}

          {/* Campo Búsqueda DNI/CE */}
          <div className="space-y-1">
            <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
              Número de Documento (DNI / CE) *
            </label>
            <div className="flex gap-2">
              <div className="relative flex-1">
                <input
                  type="text"
                  value={documentNumber}
                  onChange={(e) => setDocumentNumber(e.target.value)}
                  placeholder="Ingrese N.° DNI..."
                  className="w-full pl-3 pr-3 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 font-mono font-bold text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
                  maxLength={15}
                />
              </div>
              <button
                type="button"
                onClick={handleSearchDocument}
                disabled={isSearching}
                className="px-4 py-2.5 bg-slate-800 hover:bg-slate-700 text-white font-bold rounded-xl flex items-center gap-1.5 shrink-0 transition-colors"
              >
                {isSearching ? <Loader2 className="w-4 h-4 animate-spin" /> : <Search className="w-4 h-4" />}
                <span>Buscar</span>
              </button>
            </div>
          </div>

          {/* Nombres y Apellidos */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1 sm:col-span-2">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Nombres *
              </label>
              <input
                type="text"
                value={names}
                onChange={(e) => setNames(e.target.value)}
                disabled={!!existingParticipantCode || !!existingPersonCode}
                placeholder="Ej. Fidel Alonso"
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              />
            </div>

            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Apellido Paterno *
              </label>
              <input
                type="text"
                value={paternalSurname}
                onChange={(e) => setPaternalSurname(e.target.value)}
                disabled={!!existingParticipantCode || !!existingPersonCode}
                placeholder="Ej. Arias"
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              />
            </div>

            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Apellido Materno
              </label>
              <input
                type="text"
                value={maternalSurname}
                onChange={(e) => setMaternalSurname(e.target.value)}
                disabled={!!existingParticipantCode || !!existingPersonCode}
                placeholder="Ej. Ramos"
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              />
            </div>
          </div>

          {/* Email y Contraseña App Móvil */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Correo Electrónico
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                disabled={!!existingParticipantCode || !!existingPersonCode}
                placeholder="ejemplo@ucsm.edu.pe"
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              />
            </div>

            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider flex items-center justify-between">
                <span>Clave App Móvil</span>
                <span className="text-[9px] text-slate-400 font-normal">Vacío = DNI</span>
              </label>
              <div className="relative">
                <Lock className="absolute left-3 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-slate-400" />
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  disabled={!!existingParticipantCode || !!existingPersonCode}
                  placeholder="Por defecto: DNI"
                  className="w-full pl-8 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
                />
              </div>
            </div>
          </div>

          {/* Clasificación: Tipo de Participante y Escuela */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-slate-100 dark:border-slate-800">
            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Tipo de Participante *
              </label>
              <select
                value={selectedParticipantTypeCode}
                onChange={(e) => setSelectedParticipantTypeCode(e.target.value)}
                disabled={!!existingParticipantCode}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              >
                {participantTypes.map((t) => (
                  <option key={t.code} value={t.code}>
                    {t.typeKey} - {t.description}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1">
              <label className="font-bold text-slate-700 dark:text-slate-300 uppercase tracking-wider">
                Escuela Profesional *
              </label>
              <select
                value={selectedSchoolCode}
                onChange={(e) => setSelectedSchoolCode(e.target.value)}
                disabled={!!existingParticipantCode}
                className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] disabled:opacity-75"
              >
                {schools.map((s) => (
                  <option key={s.code} value={s.code}>
                    [{s.schoolKey}] {s.name}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Botones Acciones */}
          <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex items-center justify-end gap-3">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2.5 rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 font-bold hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-5 py-2.5 bg-[#3EC4AB] hover:bg-[#34b099] text-slate-950 font-bold rounded-xl shadow-md flex items-center gap-2 disabled:opacity-50 transition-all"
            >
              {isSubmitting ? <Loader2 className="w-4 h-4 animate-spin" /> : <UserPlus className="w-4 h-4" />}
              <span>Inscribir al Congreso</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
