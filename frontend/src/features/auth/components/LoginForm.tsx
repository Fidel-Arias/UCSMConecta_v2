import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, Loader2, AlertCircle } from 'lucide-react';
import { useAuthStore } from '../../../store/useAuthStore';
import { authApi } from '../api/authApi';

export const LoginForm: React.FC = () => {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [remember, setRemember] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMessage(null);

    if (!email.trim() || !email.includes('@')) {
      setErrorMessage('Por favor, ingresa un correo electrónico válido.');
      return;
    }

    if (!password.trim() || password.length < 6) {
      setErrorMessage('La contraseña debe tener al menos 6 caracteres.');
      return;
    }

    try {
      setIsLoading(true);
      const { token, user } = await authApi.login({
        username: email.trim(),
        password,
        remember,
      });

      setAuth(token, user, remember);
      navigate('/dashboard', { replace: true });
    } catch (err: any) {
      const msg = err.response?.data?.message || 'Credenciales inválidas. Por favor, verifica tu correo y contraseña.';
      setErrorMessage(msg);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen w-full flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-4">
      <div className="w-full max-w-5xl bg-white dark:bg-slate-900 rounded-2xl shadow-2xl overflow-hidden grid grid-cols-1 md:grid-cols-2 border border-slate-100 dark:border-slate-800">
        
        {/* Lado Izquierdo: Arte e Imagen Institucional UCSM */}
        <div className="relative hidden md:flex flex-col justify-between p-8 bg-gradient-to-br from-emerald-600 via-[#3EC4AB] to-teal-800 text-white overflow-hidden">
          <div className="absolute inset-0 bg-black/20 backdrop-blur-[1px] z-0" />
          
          <div className="relative z-10 space-y-2">
            <span className="inline-block px-3 py-1 bg-white/20 backdrop-blur-md rounded-full text-xs font-semibold tracking-wide uppercase">
              UCSM Conecta v2
            </span>
            <h2 className="text-3xl font-bold tracking-tight">Plataforma de Congresos Académicos</h2>
          </div>

          <div className="relative z-10 flex flex-col items-center justify-center my-8">
            <div className="w-48 h-48 rounded-2xl overflow-hidden shadow-2xl border-4 border-white/30 transform hover:scale-105 transition-transform duration-300">
              <img 
                src="https://www.ucsm.edu.pe/wp-content/uploads/2021/05/logo-ucsm.png" 
                alt="UCSM Campus"
                className="w-full h-full object-cover bg-white p-2"
                onError={(e) => {
                  (e.target as HTMLElement).style.display = 'none';
                }}
              />
            </div>
            <p className="mt-4 text-sm text-teal-50 font-medium text-center">
              Universidad Católica de Santa María
            </p>
          </div>

          <div className="relative z-10 text-xs text-teal-100 text-center border-t border-white/20 pt-4">
            © {new Date().getFullYear()} UCSM. Todos los derechos reservados.
          </div>
        </div>

        {/* Lado Derecho: Formulario de Login */}
        <div className="p-8 sm:p-12 flex flex-col justify-center">
          <div className="mb-8">
            <div className="w-12 h-12 rounded-xl bg-[#3EC4AB]/10 text-[#3EC4AB] flex items-center justify-center font-bold text-xl mb-4">
              UCSM
            </div>
            <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
              ¡Hola, Bienvenido a la UCSM!
            </h1>
            <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
              Ingresa tu correo institucional y contraseña para acceder.
            </p>
          </div>

          {errorMessage && (
            <div className="mb-6 p-4 rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-red-700 dark:text-red-300 text-sm flex items-start gap-3 animate-shake">
              <AlertCircle className="w-5 h-5 text-red-500 shrink-0 mt-0.5" />
              <span>{errorMessage}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-5">
            {/* Campo Usuario / Correo */}
            <div className="space-y-1.5">
              <label className="text-xs font-semibold uppercase tracking-wider text-slate-600 dark:text-slate-300">
                Correo Electrónico
              </label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="usuario@ucsm.edu.pe"
                  required
                  className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm transition-all"
                />
              </div>
            </div>

            {/* Campo Contraseña */}
            <div className="space-y-1.5">
              <label className="text-xs font-semibold uppercase tracking-wider text-slate-600 dark:text-slate-300">
                Contraseña
              </label>
              <div className="relative">
                <Lock className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  required
                  className="w-full pl-10 pr-11 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#3EC4AB] focus:border-transparent text-sm transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
            </div>

            {/* Checkbox Recuérdame */}
            <div className="flex items-center justify-between text-sm pt-1">
              <label className="flex items-center gap-2 cursor-pointer select-none text-slate-600 dark:text-slate-300">
                <input
                  type="checkbox"
                  checked={remember}
                  onChange={(e) => setRemember(e.target.checked)}
                  className="rounded border-slate-300 text-[#3EC4AB] focus:ring-[#3EC4AB] w-4 h-4 cursor-pointer"
                />
                <span>Recordarme</span>
              </label>
            </div>

            {/* Botón Iniciar Sesión */}
            <button
              type="submit"
              disabled={isLoading}
              className="w-full py-3 px-4 bg-[#3EC4AB] hover:bg-[#34b099] text-white font-semibold rounded-xl shadow-lg shadow-[#3EC4AB]/25 hover:shadow-xl hover:shadow-[#3EC4AB]/35 transition-all duration-200 flex items-center justify-center gap-2 disabled:opacity-70 disabled:cursor-not-allowed text-sm mt-2"
            >
              {isLoading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" />
                  <span>Iniciando sesión...</span>
                </>
              ) : (
                <span>¡Vamos allá! &rarr;</span>
              )}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
