import React, { useState, useEffect } from 'react';
import { Presentation as PresentationIcon, UserCheck, Calendar, Building2, ArrowRight } from 'lucide-react';
import { congressesApi } from '../../congresses/api/congressesApi';
import { Congress } from '../../congresses/types/congressTypes';
import { SpeakerTab } from '../components/SpeakerTab';
import { ConferenceDayTab } from '../components/ConferenceDayTab';
import { PresentationTab } from '../components/PresentationTab';

export const SessionsPage: React.FC = () => {
  const [congresses, setCongresses] = useState<Congress[]>([]);
  const [selectedCongressCode, setSelectedCongressCode] = useState<string>('');
  const [activeTab, setActiveTab] = useState<'speakers' | 'days' | 'presentations'>('speakers');

  useEffect(() => {
    const loadCongresses = async () => {
      try {
        const data = await congressesApi.getAllCongresses();
        setCongresses(data);
        if (data.length > 0 && !selectedCongressCode) {
          setSelectedCongressCode(data[0].code);
        }
      } catch (err) {
        console.error('Error cargando congresos:', err);
      }
    };
    loadCongresses();
  }, []);

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header y Selector de Congreso */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-white dark:bg-slate-900 p-6 rounded-2xl border border-slate-100 dark:border-slate-800 shadow-sm">
        <div>
          <div className="flex items-center gap-2 text-xs font-semibold text-[#3EC4AB] tracking-wider uppercase mb-1">
            <PresentationIcon className="w-4 h-4" />
            <span>Programa Académico</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white tracking-tight">
            Ponencias, Expositores y Agenda
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Gestiona los ponentes internacionales/locales, configura bloques horarios y programa las ponencias.
          </p>
        </div>

        {/* Selector del Congreso activo */}
        <div className="flex flex-col space-y-1 min-w-[260px]">
          <label className="text-[11px] font-bold text-slate-600 dark:text-slate-400 uppercase tracking-wider">
            Congreso Seleccionado
          </label>
          <div className="relative">
            <Building2 className="absolute left-3.5 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
            <select
              value={selectedCongressCode}
              onChange={(e) => setSelectedCongressCode(e.target.value)}
              className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs font-semibold focus:outline-none focus:ring-2 focus:ring-[#3EC4AB]"
            >
              {congresses.map((c) => (
                <option key={c.code} value={c.code}>
                  [{c.acronym}] {c.name}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Flujo Guiado 1 -> 2 -> 3 en Tabs */}
      <div className="border-b border-slate-200 dark:border-slate-800">
        <nav className="flex space-x-2 sm:space-x-4 overflow-x-auto pb-1" aria-label="Tabs">
          <button
            onClick={() => setActiveTab('speakers')}
            className={`flex items-center gap-2.5 px-4 py-3 border-b-2 text-xs font-bold transition-all whitespace-nowrap ${
              activeTab === 'speakers'
                ? 'border-[#3EC4AB] text-[#3EC4AB]'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
            }`}
          >
            <span className={`w-5 h-5 rounded-full flex items-center justify-center text-[10px] ${
              activeTab === 'speakers' ? 'bg-[#3EC4AB] text-slate-950' : 'bg-slate-200 text-slate-700'
            }`}>1</span>
            <UserCheck className="w-4 h-4" />
            <span>Paso 1: Ponentes / Expositores</span>
          </button>

          <button
            onClick={() => setActiveTab('days')}
            className={`flex items-center gap-2.5 px-4 py-3 border-b-2 text-xs font-bold transition-all whitespace-nowrap ${
              activeTab === 'days'
                ? 'border-[#3EC4AB] text-[#3EC4AB]'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
            }`}
          >
            <span className={`w-5 h-5 rounded-full flex items-center justify-center text-[10px] ${
              activeTab === 'days' ? 'bg-[#3EC4AB] text-slate-950' : 'bg-slate-200 text-slate-700'
            }`}>2</span>
            <Calendar className="w-4 h-4" />
            <span>Paso 2: Días y Bloques Horarios</span>
          </button>

          <button
            onClick={() => setActiveTab('presentations')}
            className={`flex items-center gap-2.5 px-4 py-3 border-b-2 text-xs font-bold transition-all whitespace-nowrap ${
              activeTab === 'presentations'
                ? 'border-[#3EC4AB] text-[#3EC4AB]'
                : 'border-transparent text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
            }`}
          >
            <span className={`w-5 h-5 rounded-full flex items-center justify-center text-[10px] ${
              activeTab === 'presentations' ? 'bg-[#3EC4AB] text-slate-950' : 'bg-slate-200 text-slate-700'
            }`}>3</span>
            <PresentationIcon className="w-4 h-4" />
            <span>Paso 3: Ponencias y Programación</span>
          </button>
        </nav>
      </div>

      {/* Contenido según la Pestaña Activa */}
      {activeTab === 'speakers' && <SpeakerTab />}
      {activeTab === 'days' && <ConferenceDayTab selectedCongressCode={selectedCongressCode} />}
      {activeTab === 'presentations' && <PresentationTab selectedCongressCode={selectedCongressCode} />}
    </div>
  );
};
