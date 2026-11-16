import React, { useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import { 
  Sparkles, 
  Lock, 
  User, 
  Mail,
  IdCard,
  Eye, 
  EyeOff, 
  Loader2, 
  AlertCircle,
  ShieldCheck,
  GraduationCap
} from 'lucide-react';

import appLogo from '../../ic_app.png';
import { ChangePasswordForm } from './ChangePasswordForm';
import { detectLoginType, validateIdentifier, MAX_IDENTIFIER_LENGTH } from '../../lib/loginIdentifier';

export const LoginForm: React.FC = () => {
  const { login } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [view, setView] = useState<'login' | 'change-password'>('login');
  const [notice, setNotice] = useState<string | null>(null);
  // La contraseña era la inicial (el DNI): el cambio es obligatorio y se guarda lo escrito para no pedirlo de nuevo
  const [changeRequired, setChangeRequired] = useState(false);
  const identifierType = detectLoginType(username);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isLoading) return; // Idempotencia: no permitir doble click
    const identifierError = validateIdentifier(username);
    if (identifierError) {
      setErrorMessage(identifierError);
      return;
    }
    if (!password) {
      setErrorMessage('Ingresa tu contraseña.');
      return;
    }

    setIsLoading(true);
    setErrorMessage(null);
    setNotice(null);

    try {
      await login(username.trim(), password);
    } catch (err: any) {
      if (err?.code === 'PASSWORD_CHANGE_REQUIRED') {
        setChangeRequired(true);
        setView('change-password');
        return;
      }
      const msg = err.message || 'Credenciales inválidas. Verifica tu correo o DNI y tu contraseña.';
      setErrorMessage(msg);
    } finally {
      setIsLoading(false);
    }
  };

  if (view === 'change-password') {
    return (
      <ChangePasswordForm
        initialUsername={username}
        initialCurrentPassword={changeRequired ? password : ''}
        required={changeRequired}
        onBack={() => setView('login')}
        onChanged={() => {
          setChangeRequired(false);
          setPassword('');
          setErrorMessage(null);
          setNotice('Contraseña actualizada. Inicia sesión con tu nueva contraseña.');
          setView('login');
        }}
      />
    );
  }

  return (
    <div className="w-full max-w-md mx-auto p-4 sm:p-6 flex flex-col justify-center min-h-[85vh]">
      <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 p-6 sm:p-8 shadow-xl shadow-slate-200/40 dark:shadow-none space-y-6 relative overflow-hidden">
        
        {/* Glow decoration */}
        <div 
          aria-hidden="true" 
          className="pointer-events-none absolute -right-12 -top-12 w-48 h-48 rounded-full bg-gradient-to-br from-[#3EC4AB]/30 to-[#92F0EA]/10 blur-3xl opacity-70" 
        />

        {/* Brand Header */}
        <div className="text-center space-y-2 relative z-10 flex flex-col items-center">
          <div className="w-20 h-20 rounded-2xl overflow-hidden shadow-xl shadow-emerald-500/20 mb-2 border border-black/5 dark:border-white/10">
            <img src={appLogo} alt="UCSM Conecta" className="w-full h-full object-cover" />
          </div>
          <h1 className="text-2xl sm:text-3xl font-black text-slate-900 dark:text-white tracking-tight">
            UCSM<span className="text-[#3EC4AB]">Conecta</span>
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 font-medium">
            Acceso al Portal Web del Participante
          </p>
        </div>

        {/* Aviso: contraseña actualizada */}
        {notice && (
          <div role="status" className="p-3.5 rounded-2xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-900/60 flex items-start gap-3 text-xs text-emerald-700 dark:text-emerald-300 animate-in fade-in">
            <ShieldCheck className="w-4 h-4 shrink-0 mt-0.5 text-emerald-500" />
            <div className="flex-1 font-medium">{notice}</div>
          </div>
        )}

        {/* Error message */}
        {errorMessage && (
          <div className="p-3.5 rounded-2xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 flex items-start gap-3 text-xs text-rose-700 dark:text-rose-300 animate-in fade-in">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-rose-500" />
            <div className="flex-1 font-medium">{errorMessage}</div>
          </div>
        )}

        {/* Form */}
        <form onSubmit={handleSubmit} className="space-y-4 relative z-10">
          
          {/* Correo o DNI: un solo campo, el tipo se detecta al escribir */}
          <div className="space-y-1.5">
            <label htmlFor="login-identifier" className="text-xs font-bold text-slate-700 dark:text-slate-300">
              Correo o DNI
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                {!username.trim() ? <User className="w-4 h-4" /> : identifierType === 'email' ? <Mail className="w-4 h-4 text-[#28ad94]" /> : <IdCard className="w-4 h-4 text-[#28ad94]" />}
              </div>
              <input
                id="login-identifier"
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Correo institucional o DNI"
                autoComplete="username"
                autoCapitalize="none"
                autoCorrect="off"
                spellCheck={false}
                enterKeyHint="next"
                maxLength={MAX_IDENTIFIER_LENGTH}
                aria-describedby="login-identifier-help"
                disabled={isLoading}
                className="w-full pl-10 pr-4 py-3 bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 rounded-2xl text-xs sm:text-sm font-semibold text-slate-900 dark:text-white placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent transition-all"
              />
            </div>
            <p id="login-identifier-help" className="text-[11px] text-slate-400 font-medium" aria-live="polite">
              {!username.trim()
                ? 'Ej. nombre@ucsm.edu.pe o 72345678'
                : identifierType === 'email'
                  ? 'Ingresarás con tu correo.'
                  : 'Ingresarás con tu DNI.'}
            </p>
          </div>

          {/* Password */}
          <div className="space-y-1.5">
            <div className="flex items-center justify-between">
              <label htmlFor="login-password" className="text-xs font-bold text-slate-700 dark:text-slate-300">
                Contraseña
              </label>
              <span className="text-[11px] text-slate-400 font-medium">
                Inicialmente tu DNI
              </span>
            </div>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <Lock className="w-4 h-4" />
              </div>
              <input
                id="login-password"
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                maxLength={256}
                autoComplete="current-password"
                disabled={isLoading}
                className="w-full pl-10 pr-11 py-3 bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 rounded-2xl text-xs sm:text-sm font-semibold text-slate-900 dark:text-white placeholder:text-slate-400 outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent transition-all"
              />
              <button
                type="button"
                aria-label={showPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                aria-pressed={showPassword}
                onClick={() => setShowPassword(!showPassword)}
                className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          {/* Enlace para cambiar la contraseña (voluntario: quien use su DNI sigue entrando) */}
          <p className="text-[11px] text-slate-500 dark:text-slate-400 font-medium">
            ¿Tu contraseña es tu DNI?{' '}
            <button
              type="button"
              onClick={() => setView('change-password')}
              className="font-bold text-[#28ad94] hover:underline cursor-pointer"
            >
              Cámbiala aquí
            </button>
          </p>

          {/* Submit Button */}
          <button
            type="submit"
            disabled={isLoading}
            className="w-full mt-2 py-3.5 px-4 rounded-2xl bg-gradient-to-r from-[#3EC4AB] to-[#28ad94] hover:from-[#37b59e] hover:to-[#229780] active:scale-[0.98] text-white font-bold text-sm shadow-md shadow-[#3EC4AB]/30 transition-all flex items-center justify-center gap-2 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
          >
            {isLoading ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                <span>Iniciando sesión...</span>
              </>
            ) : (
              <>
                <span>Ingresar al Portal</span>
                <ShieldCheck className="w-4 h-4" />
              </>
            )}
          </button>
        </form>

        {/* Footer info */}
        <div className="pt-2 border-t border-slate-100 dark:border-slate-800/80 text-center">
          <p className="text-[11px] text-slate-400 flex items-center justify-center gap-1 font-medium">
            <GraduationCap className="w-3.5 h-3.5 text-[#3EC4AB]" />
            Universidad Católica de Santa María
          </p>
        </div>

      </div>
    </div>
  );
};
