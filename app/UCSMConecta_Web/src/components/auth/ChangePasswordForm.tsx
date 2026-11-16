import React, { useState } from 'react';
import { portalApi } from '../../api/portalApi';
import {
  AlertCircle,
  ArrowLeft,
  Eye,
  EyeOff,
  KeyRound,
  Loader2,
  Lock,
  ShieldCheck,
  User,
} from 'lucide-react';

import appLogo from '../../ic_app.png';
import { MAX_IDENTIFIER_LENGTH, validateIdentifier } from '../../lib/loginIdentifier';

interface Props {
  /** Lo que el usuario ya escribió en el login, para no pedírselo otra vez. */
  initialUsername: string;
  /** Contraseña que la persona acaba de escribir en el login (era la inicial): se precarga como "actual". */
  initialCurrentPassword?: string;
  /** Cambio obligatorio: se muestra el aviso y no se ofrece volver al login. */
  required?: boolean;
  onBack: () => void;
  /** Se llama al cambiar la contraseña; el login muestra el aviso y pide entrar con la nueva. */
  onChanged: () => void;
}

const inputClass =
  'w-full pl-10 pr-11 py-3 bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 rounded-2xl text-xs sm:text-sm font-semibold text-slate-900 dark:text-white placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent transition-all';

/** Reglas de la contraseña nueva (el servidor las vuelve a comprobar): 8 caracteres, que no sea el DNI ni el correo. */
export const validateNewPassword = (
  username: string,
  current: string,
  next: string,
  confirm: string
): string | null => {
  if (!next) return 'Escribe la contraseña nueva.';
  if (next.length < 8) return 'La contraseña nueva debe tener al menos 8 caracteres.';
  if (next.trim().toLowerCase() === username.trim().toLowerCase()) return 'La contraseña nueva no puede ser tu DNI ni tu correo.';
  if (next === current) return 'La contraseña nueva debe ser distinta de la actual.';
  if (next !== confirm) return 'Las contraseñas no coinciden.';
  return null;
};

export const ChangePasswordForm: React.FC<Props> = ({ initialUsername, initialCurrentPassword = '', required = false, onBack, onChanged }) => {
  const [username, setUsername] = useState(initialUsername);
  const [currentPassword, setCurrentPassword] = useState(initialCurrentPassword);
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPasswords, setShowPasswords] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading) return;
    const identifierError = validateIdentifier(username);
    if (identifierError) {
      setErrorMessage(identifierError);
      return;
    }
    if (!currentPassword) {
      setErrorMessage('Escribe tu contraseña actual.');
      return;
    }
    const problem = validateNewPassword(username, currentPassword, newPassword, confirmPassword);
    if (problem) {
      setErrorMessage(problem);
      return;
    }

    setIsLoading(true);
    setErrorMessage(null);
    try {
      await portalApi.changePassword({ username, currentPassword, newPassword, confirmPassword });
      onChanged();
    } catch (err: any) {
      setErrorMessage(err?.message || 'No se pudo cambiar la contraseña. Inténtalo de nuevo.');
    } finally {
      setIsLoading(false);
    }
  };

  const passwordField = (
    label: string,
    value: string,
    set: (v: string) => void,
    autoComplete: string,
    withToggle: boolean
  ) => (
    <div className="space-y-1.5">
      <label className="text-xs font-bold text-slate-700 dark:text-slate-300">{label}</label>
      <div className="relative">
        <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
          <Lock className="w-4 h-4" />
        </div>
        <input
          type={showPasswords ? 'text' : 'password'}
          value={value}
          onChange={(e) => set(e.target.value)}
          placeholder="••••••••"
          autoComplete={autoComplete}
          disabled={isLoading}
          className={inputClass}
        />
        {withToggle && (
          <button
            type="button"
            aria-label={showPasswords ? 'Ocultar contraseñas' : 'Mostrar contraseñas'}
            onClick={() => setShowPasswords(!showPasswords)}
            className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
          >
            {showPasswords ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        )}
      </div>
    </div>
  );

  return (
    <div className="w-full max-w-md mx-auto p-4 sm:p-6 flex flex-col justify-center min-h-[85vh]">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 p-6 sm:p-8 shadow-xl shadow-slate-200/40 dark:shadow-none space-y-6 relative overflow-hidden">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -right-12 -top-12 w-48 h-48 rounded-full bg-gradient-to-br from-[#3EC4AB]/30 to-[#92F0EA]/10 blur-3xl opacity-70"
        />

        <div className="text-center space-y-2 relative z-10 flex flex-col items-center">
          <div className="w-16 h-16 rounded-2xl overflow-hidden shadow-xl shadow-emerald-500/20 mb-1 border border-black/5 dark:border-white/10">
            <img src={appLogo} alt="UCSM Conecta" className="w-full h-full object-cover" />
          </div>
          <h1 className="text-xl sm:text-2xl font-black text-slate-900 dark:text-white tracking-tight flex items-center gap-2">
            <KeyRound className="w-5 h-5 text-[#3EC4AB]" />
            Cambia tu contraseña
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 font-medium">
            Si todavía usas tu DNI como contraseña, elige una nueva. Mínimo 8 caracteres; no puede ser tu DNI ni tu correo.
          </p>
        </div>

        {required && (
          <div role="status" className="p-3.5 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-900/60 flex items-start gap-3 text-xs text-amber-800 dark:text-amber-300">
            <KeyRound className="w-4 h-4 shrink-0 mt-0.5 text-amber-500" />
            <div className="flex-1 font-medium">Por seguridad, debes cambiar tu contraseña inicial (tu DNI) antes de continuar. Es solo la primera vez.</div>
          </div>
        )}

        {errorMessage && (
          <div role="alert" className="p-3.5 rounded-2xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 flex items-start gap-3 text-xs text-rose-700 dark:text-rose-300 animate-in fade-in">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-rose-500" />
            <div className="flex-1 font-medium">{errorMessage}</div>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4 relative z-10">
          <div className="space-y-1.5">
            <label htmlFor="change-identifier" className="text-xs font-bold text-slate-700 dark:text-slate-300">Correo o DNI</label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <User className="w-4 h-4" />
              </div>
              <input
                id="change-identifier"
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Correo institucional o DNI"
                autoComplete="username"
                autoCapitalize="none"
                autoCorrect="off"
                spellCheck={false}
                maxLength={MAX_IDENTIFIER_LENGTH}
                disabled={isLoading}
                className={inputClass.replace('pr-11', 'pr-4')}
              />
            </div>
          </div>

          {passwordField('Contraseña actual', currentPassword, setCurrentPassword, 'current-password', true)}
          {passwordField('Contraseña nueva', newPassword, setNewPassword, 'new-password', false)}
          {passwordField('Repite la contraseña nueva', confirmPassword, setConfirmPassword, 'new-password', false)}

          <button
            type="submit"
            disabled={isLoading}
            className="w-full mt-2 py-3.5 px-4 rounded-2xl bg-gradient-to-r from-[#3EC4AB] to-[#28ad94] hover:from-[#37b59e] hover:to-[#229780] active:scale-[0.98] text-white font-bold text-sm shadow-md shadow-[#3EC4AB]/30 transition-all flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
          >
            {isLoading ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                <span>Guardando...</span>
              </>
            ) : (
              <>
                <span>Guardar contraseña</span>
                <ShieldCheck className="w-4 h-4" />
              </>
            )}
          </button>
        </form>

        {!required && (
          <div className="pt-2 border-t border-slate-100 dark:border-slate-800/80 text-center">
            <button
              type="button"
              onClick={onBack}
              className="text-[11px] font-bold text-slate-500 hover:text-[#28ad94] inline-flex items-center gap-1 cursor-pointer"
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              Volver al inicio de sesión
            </button>
          </div>
        )}
      </div>
    </div>
  );
};
