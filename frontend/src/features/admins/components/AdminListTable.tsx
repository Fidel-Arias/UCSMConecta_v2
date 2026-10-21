import React from 'react';
import { Edit2, Shield, Power, Mail, IdCard, Award, ChevronLeft, ChevronRight } from 'lucide-react';
import type { AdminUser } from '../types/adminTypes';

interface AdminListTableProps {
  admins: AdminUser[];
  isLoading: boolean;
  onEdit: (admin: AdminUser) => void;
  onToggleActive: (admin: AdminUser) => void;
  currentPage: number;
  totalPages: number;
  totalElements: number;
  pageSize: number;
  onPageChange: (newPage: number) => void;
}

export const AdminListTable: React.FC<AdminListTableProps> = ({
  admins,
  isLoading,
  onEdit,
  onToggleActive,
  currentPage,
  totalPages,
  totalElements,
  pageSize,
  onPageChange,
}) => {
  if (isLoading) {
    return (
      <div className="p-12 text-center text-slate-400 animate-pulse text-xs uppercase tracking-wider font-semibold">
        Cargando lista de administradores...
      </div>
    );
  }

  if (admins.length === 0) {
    return (
      <div className="p-12 text-center border-2 border-dashed border-slate-200 dark:border-slate-800 rounded-3xl bg-slate-50/50 dark:bg-slate-900/50">
        <Shield className="w-12 h-12 text-slate-300 dark:text-slate-600 mx-auto mb-3" />
        <h3 className="text-sm font-bold text-slate-700 dark:text-slate-200">No se encontraron administradores</h3>
        <p className="text-xs text-slate-400 mt-1 max-w-sm mx-auto">
          No hay administradores registrados que coincidan con la búsqueda o filtro seleccionado.
        </p>
      </div>
    );
  }

  return (
    <div className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800/80 rounded-3xl overflow-hidden shadow-xl shadow-slate-200/50 dark:shadow-none">
      <div className="overflow-x-auto">
        <table className="w-full text-left border-collapse">
          <thead>
            <tr className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-800/40 text-[11px] font-bold text-slate-400 uppercase tracking-wider">
              <th className="py-4 px-6">Administrador</th>
              <th className="py-4 px-6">DNI / Documento</th>
              <th className="py-4 px-6">Congresos Asignados</th>
              <th className="py-4 px-6 text-center">Estado</th>
              <th className="py-4 px-6 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/60 text-xs">
            {admins.map((admin) => {
              const isSuperAdmin = admin.roles.includes('SUPER_ADMIN') || admin.roles.includes('ROLE_SUPER_ADMIN');
              return (
                <tr
                  key={admin.userCode}
                  className="hover:bg-slate-50/80 dark:hover:bg-slate-800/40 transition-colors"
                >
                  {/* Nombres y Correo */}
                  <td className="py-4 px-6">
                    <div className="flex items-center gap-3">
                      <div className="w-9 h-9 rounded-2xl bg-[#3EC4AB]/10 text-[#3EC4AB] flex items-center justify-center font-bold text-xs shrink-0">
                        {admin.names.substring(0, 1)}
                        {admin.paternalSurname.substring(0, 1)}
                      </div>
                      <div>
                        <div className="font-bold text-slate-900 dark:text-white flex items-center gap-2">
                          {admin.fullName}
                          {isSuperAdmin && (
                            <span className="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-amber-500/10 text-amber-500 border border-amber-500/20">
                              SUPER ADMIN
                            </span>
                          )}
                        </div>
                        <div className="text-[11px] text-slate-400 flex items-center gap-1 mt-0.5">
                          <Mail className="w-3 h-3" />
                          {admin.email || 'Sin correo registrado'}
                        </div>
                      </div>
                    </div>
                  </td>

                  {/* DNI */}
                  <td className="py-4 px-6 text-slate-600 dark:text-slate-300 font-medium">
                    <div className="flex items-center gap-1.5">
                      <IdCard className="w-3.5 h-3.5 text-slate-400" />
                      {admin.documentNumber}
                    </div>
                  </td>

                  {/* Congresos Asignados */}
                  <td className="py-4 px-6">
                    {isSuperAdmin ? (
                      <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#3EC4AB] bg-[#3EC4AB]/10 px-2.5 py-1 rounded-xl">
                        <Award className="w-3 h-3" /> Acceso Global a Todos los Congresos
                      </span>
                    ) : admin.assignedCongresses.length > 0 ? (
                      <div className="flex flex-wrap gap-1.5 max-w-sm">
                        {Object.values(
                          admin.assignedCongresses.reduce<
                            Record<string, { code: string; acronym: string; name: string; roles: string[] }>
                          >((acc, c) => {
                            if (!acc[c.code]) {
                              acc[c.code] = { code: c.code, acronym: c.acronym, name: c.name, roles: [] };
                            }
                            const roleLabel = c.roleName || c.roleKey;
                            if (!acc[c.code].roles.includes(roleLabel)) {
                              acc[c.code].roles.push(roleLabel);
                            }
                            return acc;
                          }, {})
                        ).map((item) => (
                          <span
                            key={item.code}
                            className="px-2 py-0.5 rounded-lg text-[10px] font-bold bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 border border-slate-200 dark:border-slate-700 inline-flex items-center gap-1"
                            title={`${item.name} - ${item.roles.join(', ')}`}
                          >
                            <strong className="text-[#3EC4AB]">{item.acronym}</strong>
                            <span className="text-[9px] text-slate-500 dark:text-slate-400 font-medium">
                              ({item.roles.join(', ')})
                            </span>
                          </span>
                        ))}
                      </div>
                    ) : (
                      <span className="text-[11px] text-slate-400 italic">Ningún congreso asignado</span>
                    )}
                  </td>

                  {/* Estado */}
                  <td className="py-4 px-6 text-center">
                    <span
                      className={`inline-flex items-center px-2.5 py-1 rounded-full text-[11px] font-semibold ${
                        admin.isActive
                          ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20'
                          : 'bg-rose-500/10 text-rose-600 dark:text-rose-400 border border-rose-500/20'
                      }`}
                    >
                      {admin.isActive ? 'Activo' : 'Inactivo'}
                    </span>
                  </td>

                  {/* Acciones */}
                  <td className="py-4 px-6 text-right">
                    <div className="flex items-center justify-end gap-1.5">
                      <button
                        onClick={() => onEdit(admin)}
                        title="Editar datos y congresos"
                        className="p-2 rounded-xl text-slate-500 hover:text-[#3EC4AB] hover:bg-[#3EC4AB]/10 transition-colors"
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>

                      <button
                        onClick={() => onToggleActive(admin)}
                        title={admin.isActive ? 'Desactivar cuenta' : 'Activar cuenta'}
                        className={`p-2 rounded-xl transition-colors ${
                          admin.isActive
                            ? 'text-slate-400 hover:text-rose-500 hover:bg-rose-500/10'
                            : 'text-slate-400 hover:text-emerald-500 hover:bg-emerald-500/10'
                        }`}
                      >
                        <Power className="w-4 h-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      {/* Pagination Footer */}
      <div className="px-6 py-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 bg-slate-50/40 dark:bg-slate-900/40">
        <div>
          Mostrando <strong className="text-slate-900 dark:text-white">{admins.length}</strong> de{' '}
          <strong className="text-slate-900 dark:text-white">{totalElements}</strong> administradores
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => onPageChange(currentPage - 1)}
            disabled={currentPage === 0}
            className="p-1.5 rounded-xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-semibold px-2">
            Página {currentPage + 1} de {Math.max(1, totalPages)}
          </span>
          <button
            onClick={() => onPageChange(currentPage + 1)}
            disabled={currentPage + 1 >= totalPages}
            className="p-1.5 rounded-xl border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};
