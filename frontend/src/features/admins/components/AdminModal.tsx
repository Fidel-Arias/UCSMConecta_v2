import React, { useState, useEffect } from 'react';
import { X, Shield, Lock, Mail, User as UserIcon, CheckSquare, Square, Search } from 'lucide-react';
import type { AdminUser, CreateAdminRequest, UpdateAdminRequest, RoleResponse, CongressRoleAssignmentInput } from '../types/adminTypes';
import { adminApi } from '../api/adminApi';
import { congressesApi } from '../../congresses/api/congressesApi';
import type { Congress } from '../../congresses/types/congressTypes';

interface AdminModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSubmit: (data: CreateAdminRequest | UpdateAdminRequest, userCode?: string) => Promise<void>;
  adminToEdit?: AdminUser | null;
}

export const AdminModal: React.FC<AdminModalProps> = ({
  isOpen,
  onClose,
  onSubmit,
  adminToEdit,
}) => {
  const [names, setNames] = useState('');
  const [paternalSurname, setPaternalSurname] = useState('');
  const [maternalSurname, setMaternalSurname] = useState('');
  const [documentNumber, setDocumentNumber] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [isActive, setIsActive] = useState(true);

  // Congresos & Roles
  const [availableCongresses, setAvailableCongresses] = useState<Congress[]>([]);
  const [availableRoles, setAvailableRoles] = useState<RoleResponse[]>([]);
  const [assignments, setAssignments] = useState<Record<string, string[]>>({}); // congressCode -> roleKeys[]
  const [congressSearch, setCongressSearch] = useState('');
  const [loadingData, setLoadingData] = useState(false);

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (isOpen) {
      loadCatalogs();

      if (adminToEdit) {
        setNames(adminToEdit.names || '');
        setPaternalSurname(adminToEdit.paternalSurname || '');
        setMaternalSurname(adminToEdit.maternalSurname || '');
        setDocumentNumber(adminToEdit.documentNumber || '');
        setEmail(adminToEdit.email || '');
        setPassword('');
        setIsActive(adminToEdit.isActive);

        const initialMap: Record<string, string[]> = {};
        adminToEdit.assignedCongresses.forEach((c) => {
          if (!initialMap[c.code]) {
            initialMap[c.code] = [];
          }
          const rKey = c.roleKey || 'ADMIN';
          if (!initialMap[c.code].includes(rKey)) {
            initialMap[c.code].push(rKey);
          }
        });
        setAssignments(initialMap);
      } else {
        setNames('');
        setPaternalSurname('');
        setMaternalSurname('');
        setDocumentNumber('');
        setEmail('');
        setPassword('');
        setIsActive(true);
        setAssignments({});
      }
      setErrorMsg(null);
      setCongressSearch('');
    }
  }, [isOpen, adminToEdit]);

  const loadCatalogs = async () => {
    try {
      setLoadingData(true);
      const [congressList, roleList] = await Promise.all([
        congressesApi.getAllCongresses(),
        adminApi.getRoles().catch(() => []),
      ]);
      setAvailableCongresses(congressList.filter((c) => c.isActive));

      const congressRoles = roleList.filter((r) => r.scope === 'CONGRESS' || r.roleKey !== 'SUPER_ADMIN');
      setAvailableRoles(congressRoles.length > 0 ? congressRoles : [
        { code: '1', roleKey: 'ADMIN', name: 'Administrador de Congreso', scope: 'CONGRESS' },
        { code: '2', roleKey: 'ORGANIZER', name: 'Organizador', scope: 'CONGRESS' },
        { code: '3', roleKey: 'ATTENDANCE_STAFF', name: 'Control de Asistencia', scope: 'CONGRESS' },
        { code: '4', roleKey: 'REFRESHMENT_STAFF', name: 'Control de Refrigerios', scope: 'CONGRESS' },
      ]);
    } catch (e) {
      console.error('Error cargando catálogos:', e);
    } finally {
      setLoadingData(false);
    }
  };

  if (!isOpen) return null;

  const toggleCongress = (code: string) => {
    setAssignments((prev) => {
      const next = { ...prev };
      if (next[code] && next[code].length > 0) {
        delete next[code];
      } else {
        next[code] = ['ADMIN'];
      }
      return next;
    });
  };

  const toggleRoleInCongress = (congressCode: string, roleKey: string) => {
    setAssignments((prev) => {
      const next = { ...prev };
      const currentRoles = next[congressCode] ? [...next[congressCode]] : [];
      const index = currentRoles.indexOf(roleKey);
      if (index >= 0) {
        currentRoles.splice(index, 1);
      } else {
        currentRoles.push(roleKey);
      }

      if (currentRoles.length === 0) {
        delete next[congressCode];
      } else {
        next[congressCode] = currentRoles;
      }
      return next;
    });
  };

  const toggleAllCongresses = () => {
    const filteredCodes = filteredCongresses.map((c) => c.code);
    const allSelected = filteredCodes.every((c) => (assignments[c.code]?.length ?? 0) > 0);
    setAssignments((prev) => {
      const next = { ...prev };
      if (allSelected) {
        filteredCodes.forEach((c) => delete next[c]);
      } else {
        filteredCodes.forEach((c) => {
          if (!next[c] || next[c].length === 0) {
            next[c] = ['ADMIN'];
          }
        });
      }
      return next;
    });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);

    if (!adminToEdit && (!names.trim() || !paternalSurname.trim() || !documentNumber.trim() || !email.trim())) {
      setErrorMsg('Por favor, completa los campos requeridos (*).');
      return;
    }

    const congressRoles: CongressRoleAssignmentInput[] = [];
    Object.entries(assignments).forEach(([congressCode, roles]) => {
      roles.forEach((roleKey) => {
        congressRoles.push({ congressCode, roleKey });
      });
    });

    setIsSubmitting(true);
    try {
      if (adminToEdit) {
        const updateData: UpdateAdminRequest = {
          names: names.trim(),
          paternalSurname: paternalSurname.trim(),
          maternalSurname: maternalSurname.trim() || undefined,
          email: email.trim(),
          password: password.trim() || undefined,
          isActive,
          congressRoles,
        };
        await onSubmit(updateData, adminToEdit.userCode);
      } else {
        const createData: CreateAdminRequest = {
          names: names.trim(),
          paternalSurname: paternalSurname.trim(),
          maternalSurname: maternalSurname.trim() || undefined,
          documentNumber: documentNumber.trim(),
          email: email.trim(),
          password: password.trim() || undefined,
          congressRoles,
        };
        await onSubmit(createData);
      }
      onClose();
    } catch (err: any) {
      console.error('Error guardando administrador:', err);
      const msg = err.response?.data?.message || err.message || 'Error al procesar la solicitud.';
      setErrorMsg(msg);
    } finally {
      setIsSubmitting(false);
    }
  };

  const filteredCongresses = availableCongresses.filter(
    (c) =>
      c.name.toLowerCase().includes(congressSearch.toLowerCase()) ||
      c.acronym.toLowerCase().includes(congressSearch.toLowerCase())
  );

  const selectedCount = Object.keys(assignments).filter((k) => assignments[k]?.length > 0).length;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/60 backdrop-blur-sm animate-fade-in">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200 dark:border-slate-800 shadow-2xl w-full max-w-2xl max-h-[90vh] flex flex-col overflow-hidden">
        {/* Modal Header */}
        <div className="px-6 py-4 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between bg-slate-50/50 dark:bg-slate-800/30">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB]">
              <Shield className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-bold text-slate-900 dark:text-white">
                {adminToEdit ? 'Editar Administrador' : 'Nuevo Administrador'}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {adminToEdit
                  ? 'Modifica los datos y congresos/roles asignados al usuario.'
                  : 'Crea una cuenta y asígnale congresos y roles específicos.'}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 rounded-xl text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Modal Body */}
        <form onSubmit={handleSubmit} className="p-6 overflow-y-auto space-y-5 flex-1">
          {errorMsg && (
            <div className="p-3.5 rounded-2xl bg-rose-500/10 border border-rose-500/20 text-rose-600 dark:text-rose-400 text-xs font-medium">
              {errorMsg}
            </div>
          )}

          {/* Datos Personales */}
          <div className="space-y-3">
            <h4 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
              Información del Usuario
            </h4>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  Nombres <span className="text-rose-500">*</span>
                </label>
                <div className="relative">
                  <UserIcon className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                  <input
                    type="text"
                    required
                    value={names}
                    onChange={(e) => setNames(e.target.value)}
                    placeholder="Ej. Carlos Alberto"
                    className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  Apellido Paterno <span className="text-rose-500">*</span>
                </label>
                <input
                  type="text"
                  required
                  value={paternalSurname}
                  onChange={(e) => setPaternalSurname(e.target.value)}
                  placeholder="Ej. Gómez"
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  Apellido Materno
                </label>
                <input
                  type="text"
                  value={maternalSurname}
                  onChange={(e) => setMaternalSurname(e.target.value)}
                  placeholder="Ej. Vargas"
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none"
                />
              </div>

              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  N° Documento (DNI) <span className="text-rose-500">*</span>
                </label>
                <input
                  type="text"
                  required
                  disabled={!!adminToEdit}
                  value={documentNumber}
                  onChange={(e) => setDocumentNumber(e.target.value)}
                  placeholder="Ej. 78945612"
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none disabled:opacity-60"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  Correo Electrónico <span className="text-rose-500">*</span>
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="carlos.gomez@ucsm.edu.pe"
                    className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-medium text-slate-700 dark:text-slate-300 block mb-1">
                  Contraseña {adminToEdit ? '(Opcional)' : '(Por defecto: DNI)'}
                </label>
                <div className="relative">
                  <Lock className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                  <input
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder={adminToEdit ? 'Dejar en blanco para no cambiar' : 'Opcional (default: DNI)'}
                    className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent outline-none"
                  />
                </div>
              </div>
            </div>
          </div>

          {/* Asignación de Congresos y Roles */}
          <div className="space-y-3 pt-2">
            <div className="flex items-center justify-between">
              <div>
                <h4 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">
                  Congresos y Roles Asignados ({selectedCount})
                </h4>
                <p className="text-[11px] text-slate-500 dark:text-slate-400">
                  Selecciona los congresos y activa los roles que desempeñará el usuario (puedes marcar múltiples roles por congreso).
                </p>
              </div>

              {filteredCongresses.length > 0 && (
                <button
                  type="button"
                  onClick={toggleAllCongresses}
                  className="text-xs font-semibold text-[#3EC4AB] hover:underline flex items-center gap-1"
                >
                  {filteredCongresses.every((c) => (assignments[c.code]?.length ?? 0) > 0)
                    ? 'Desmarcar todos'
                    : 'Marcar todos'}
                </button>
              )}
            </div>

            {/* Buscador de congresos */}
            <div className="relative">
              <Search className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
              <input
                type="text"
                value={congressSearch}
                onChange={(e) => setCongressSearch(e.target.value)}
                placeholder="Buscar congreso por nombre o sigla..."
                className="w-full pl-8 pr-3 py-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/60 text-slate-900 dark:text-white text-xs outline-none"
              />
            </div>

            {/* Lista desplegable / checklist de congresos con selector de múltiples roles */}
            <div className="border border-slate-200 dark:border-slate-800 rounded-2xl p-2.5 max-h-64 overflow-y-auto space-y-2.5 bg-slate-50/50 dark:bg-slate-950/40">
              {loadingData ? (
                <div className="p-4 text-center text-xs text-slate-400">Cargando congresos activos...</div>
              ) : filteredCongresses.length === 0 ? (
                <div className="p-4 text-center text-xs text-slate-400">No se encontraron congresos activos</div>
              ) : (
                filteredCongresses.map((c) => {
                  const selectedRoles = assignments[c.code] || [];
                  const isSelected = selectedRoles.length > 0;

                  return (
                    <div
                      key={c.code}
                      className={`p-3 rounded-2xl transition-all border ${
                        isSelected
                          ? 'bg-[#3EC4AB]/5 border-[#3EC4AB]/30 text-slate-900 dark:text-white shadow-xs'
                          : 'bg-white/70 dark:bg-slate-900/60 border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700 text-slate-600 dark:text-slate-400'
                      }`}
                    >
                      {/* Cabecera del congreso */}
                      <div className="flex items-center justify-between gap-2">
                        <div
                          onClick={() => toggleCongress(c.code)}
                          className="flex items-center gap-2.5 min-w-0 cursor-pointer flex-1"
                        >
                          {isSelected ? (
                            <CheckSquare className="w-4 h-4 text-[#3EC4AB] shrink-0" />
                          ) : (
                            <Square className="w-4 h-4 text-slate-400 shrink-0" />
                          )}
                          <span className="text-xs font-semibold truncate">
                            <strong className="text-[#3EC4AB] mr-1 text-[11px] uppercase tracking-wider">
                              [{c.acronym}]
                            </strong>
                            {c.name}
                          </span>
                        </div>

                        {isSelected && (
                          <span className="text-[10px] px-2 py-0.5 rounded-full font-bold bg-[#3EC4AB]/15 text-[#3EC4AB] shrink-0">
                            {selectedRoles.length} {selectedRoles.length === 1 ? 'rol' : 'roles'}
                          </span>
                        )}
                      </div>

                      {/* Selector de Múltiples Roles */}
                      {isSelected && (
                        <div className="mt-2.5 pt-2.5 border-t border-slate-200/60 dark:border-slate-800/80 space-y-1.5 pl-6">
                          <label className="text-[10px] text-slate-400 font-semibold uppercase tracking-wider block">
                            Roles asignados en este congreso:
                          </label>
                          <div className="flex flex-wrap gap-1.5">
                            {availableRoles.map((role) => {
                              const isRoleActive = selectedRoles.includes(role.roleKey);
                              return (
                                <button
                                  key={role.roleKey}
                                  type="button"
                                  onClick={() => toggleRoleInCongress(c.code, role.roleKey)}
                                  className={`px-2.5 py-1 rounded-xl text-[11px] font-semibold border transition-all flex items-center gap-1.5 ${
                                    isRoleActive
                                      ? 'bg-[#3EC4AB] text-slate-950 border-[#3EC4AB] shadow-xs'
                                      : 'bg-white dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700 hover:border-slate-300 dark:hover:border-slate-600 hover:bg-slate-50 dark:hover:bg-slate-750'
                                  }`}
                                >
                                  {isRoleActive ? (
                                    <CheckSquare className="w-3.5 h-3.5 shrink-0" />
                                  ) : (
                                    <Square className="w-3.5 h-3.5 shrink-0 opacity-40" />
                                  )}
                                  <span>{role.name}</span>
                                </button>
                              );
                            })}
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })
              )}
            </div>
          </div>

          {/* Estado Activo (solo si edita) */}
          {adminToEdit && (
            <div className="pt-2 flex items-center justify-between border-t border-slate-100 dark:border-slate-800">
              <span className="text-xs font-medium text-slate-700 dark:text-slate-300">
                Estado de la cuenta
              </span>
              <label className="relative inline-flex items-center cursor-pointer">
                <input
                  type="checkbox"
                  checked={isActive}
                  onChange={(e) => setIsActive(e.target.checked)}
                  className="sr-only peer"
                />
                <div className="w-9 h-5 bg-slate-200 peer-focus:outline-none rounded-full peer dark:bg-slate-700 peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-slate-300 after:border after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:bg-[#3EC4AB]"></div>
                <span className="ml-2 text-xs font-semibold text-slate-700 dark:text-slate-300">
                  {isActive ? 'Activo' : 'Inactivo'}
                </span>
              </label>
            </div>
          )}

          {/* Footer Buttons */}
          <div className="flex items-center justify-end gap-2 pt-4 border-t border-slate-100 dark:border-slate-800">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-xs font-semibold text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 rounded-xl transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-5 py-2 text-xs font-bold text-slate-950 bg-[#3EC4AB] hover:bg-[#3EC4AB]/90 rounded-xl transition-all shadow-md shadow-[#3EC4AB]/20 disabled:opacity-50"
            >
              {isSubmitting ? 'Guardando...' : adminToEdit ? 'Guardar Cambios' : 'Crear Administrador'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
