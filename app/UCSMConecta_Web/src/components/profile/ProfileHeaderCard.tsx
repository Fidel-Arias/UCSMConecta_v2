import React from 'react';
import { 
  User, 
  GraduationCap, 
  BadgeCheck, 
  Calendar, 
  ChevronDown, 
  Sparkles,
  IdCard,
  Mail
} from 'lucide-react';
import type { MeProfileResponse, MeCongressResponse } from '../../types/portalTypes';

interface ProfileHeaderCardProps {
  profile: MeProfileResponse;
  congresses: MeCongressResponse[];
  activeCongress: MeCongressResponse | null;
  onSelectCongress: (congress: MeCongressResponse) => void;
}

export const ProfileHeaderCard: React.FC<ProfileHeaderCardProps> = ({
  profile,
  congresses,
  activeCongress,
  onSelectCongress,
}) => {
  const getInitials = (name: string): string => {
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2 && parts[0] && parts[1]) {
      return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
    }
    return (name[0] || 'U').toUpperCase();
  };

  const initials = getInitials(profile.person.fullName || profile.person.names);

  return (
    <div className="relative overflow-hidden rounded-3xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 sm:p-7">
      {/* Decorative gradient blur background */}
      <div 
        aria-hidden="true" 
        className="pointer-events-none absolute -right-16 -top-16 w-56 h-56 rounded-full bg-gradient-to-br from-[#3EC4AB]/25 to-[#92F0EA]/10 blur-3xl opacity-80" 
      />

      <div className="relative z-10 flex flex-col gap-5">
        
        {/* Top: Avatar, Names, Type Badge */}
        <div className="flex flex-col sm:flex-row sm:items-center gap-4">
          <div className="relative shrink-0">
            <div className="w-16 h-16 sm:w-20 sm:h-20 rounded-2xl bg-gradient-to-tr from-[#3EC4AB] to-[#25a089] text-white flex items-center justify-center font-black text-xl sm:text-2xl shadow-md shadow-[#3EC4AB]/20 ring-4 ring-[#92F0EA]/30">
              {initials}
            </div>
            <span className="absolute -bottom-1 -right-1 p-1 bg-white dark:bg-slate-900 rounded-full shadow-xs">
              <BadgeCheck className="w-5 h-5 text-[#3EC4AB] fill-[#3EC4AB]/20" />
            </span>
          </div>

          <div className="flex-1 min-w-0">
            <div className="flex flex-wrap items-center gap-2 mb-1">
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold uppercase tracking-wider bg-[#3EC4AB]/15 text-[#1a7a6b] dark:text-[#3EC4AB] border border-[#3EC4AB]/20">
                <Sparkles className="w-3 h-3" />
                {profile.participantType.name || 'Participante'}
              </span>
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-medium text-slate-500 dark:text-slate-400 bg-slate-100 dark:bg-slate-800">
                <IdCard className="w-3.5 h-3.5" />
                DNI {profile.person.documentNumber}
              </span>
            </div>

            <h1 className="text-xl sm:text-2xl font-black text-slate-900 dark:text-white tracking-tight truncate">
              {profile.person.fullName}
            </h1>

            <div className="flex flex-wrap items-center gap-y-1 gap-x-3 text-xs text-slate-500 dark:text-slate-400 mt-1">
              <div className="flex items-center gap-1.5 font-medium">
                <GraduationCap className="w-4 h-4 text-[#3EC4AB] shrink-0" />
                <span className="truncate">{profile.professionalSchool.name}</span>
              </div>
              {profile.person.email && (
                <div className="flex items-center gap-1.5 font-medium">
                  <Mail className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                  <span className="truncate">{profile.person.email}</span>
                </div>
              )}
            </div>
          </div>
        </div>

        {/* Divider */}
        <div className="h-px bg-slate-100 dark:bg-slate-800/80" />

        {/* Congress Selector & Active Status */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2 text-xs font-bold text-slate-500 dark:text-slate-400">
            <Calendar className="w-4 h-4 text-[#3EC4AB]" />
            <span>Congreso Seleccionado:</span>
          </div>

          {congresses.length > 1 ? (
            <div className="relative inline-block w-full sm:w-auto">
              <select
                value={activeCongress?.congress.code || ''}
                onChange={(e) => {
                  const found = congresses.find((c) => c.congress.code === e.target.value);
                  if (found) onSelectCongress(found);
                }}
                className="w-full sm:w-auto appearance-none bg-slate-100/90 dark:bg-slate-800 text-slate-800 dark:text-slate-200 text-xs font-semibold rounded-xl pl-3 pr-8 py-2 border border-slate-200 dark:border-slate-700 outline-none focus:ring-2 focus:ring-[#3EC4AB] transition-all cursor-pointer"
              >
                {congresses.map((c) => (
                  <option key={c.congress.code} value={c.congress.code}>
                    {c.congress.acronym ? `[${c.congress.acronym}] ` : ''}{c.congress.name}
                  </option>
                ))}
              </select>
              <ChevronDown className="w-4 h-4 text-slate-400 absolute right-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            </div>
          ) : activeCongress ? (
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold text-slate-800 dark:text-slate-200 bg-slate-100 dark:bg-slate-800 px-3 py-1.5 rounded-xl border border-slate-200/60 dark:border-slate-700">
                {activeCongress.congress.acronym ? `[${activeCongress.congress.acronym}] ` : ''}
                {activeCongress.congress.name}
              </span>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                Inscrito
              </span>
            </div>
          ) : (
            <span className="text-xs text-slate-400 italic">Sin congreso asignado</span>
          )}
        </div>

      </div>
    </div>
  );
};
