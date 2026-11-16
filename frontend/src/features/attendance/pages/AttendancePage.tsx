import React, { useState } from 'react';
import { QrCode, Coffee, Users, ListChecks } from 'lucide-react';
import { AttendanceScannerTab } from '../components/AttendanceScannerTab';
import { RefreshmentDeliveryTab } from '../components/RefreshmentDeliveryTab';
import { LiveOccupancyTab } from '../components/LiveOccupancyTab';
import { AttendanceManagementTab } from '../components/AttendanceManagementTab';

export const AttendancePage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'ATTENDANCE' | 'REFRESHMENT' | 'LIVE_OCCUPANCY' | 'MANAGE'>('ATTENDANCE');

  return (
    <div className="space-y-6 pb-12 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900 dark:text-white tracking-tight">
            Asistencia & Entrega de Refrigerios (QR)
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Módulo interactivo para escaneo QR, marcación por DNI, control de aforo y entrega de refrigerios.
          </p>
        </div>
      </div>

      {/* Tabs Bar */}
      <div className="flex items-center gap-2 p-1.5 bg-slate-100 dark:bg-slate-800/80 rounded-2xl border border-slate-200/80 dark:border-slate-800 w-fit">
        <button
          onClick={() => setActiveTab('ATTENDANCE')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'ATTENDANCE'
              ? 'bg-white dark:bg-slate-700 text-[#3EC4AB] shadow-md shadow-slate-200/50 dark:shadow-none'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <QrCode className="w-4 h-4" />
          <span>Control de Asistencia (QR / DNI)</span>
        </button>

        <button
          onClick={() => setActiveTab('REFRESHMENT')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'REFRESHMENT'
              ? 'bg-white dark:bg-slate-700 text-amber-500 shadow-md shadow-slate-200/50 dark:shadow-none'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <Coffee className="w-4 h-4" />
          <span>Entrega de Refrigerios</span>
        </button>

        <button
          onClick={() => setActiveTab('LIVE_OCCUPANCY')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'LIVE_OCCUPANCY'
              ? 'bg-white dark:bg-slate-700 text-indigo-500 shadow-md shadow-slate-200/50 dark:shadow-none'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <Users className="w-4 h-4" />
          <span>Aforo y Registro en Vivo</span>
        </button>

        <button
          onClick={() => setActiveTab('MANAGE')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'MANAGE'
              ? 'bg-white dark:bg-slate-700 text-rose-500 shadow-md shadow-slate-200/50 dark:shadow-none'
              : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
          }`}
        >
          <ListChecks className="w-4 h-4" />
          <span>Gestión de Asistencias</span>
        </button>
      </div>

      {/* Tab Contents */}
      {activeTab === 'ATTENDANCE' && <AttendanceScannerTab />}
      {activeTab === 'REFRESHMENT' && <RefreshmentDeliveryTab />}
      {activeTab === 'LIVE_OCCUPANCY' && <LiveOccupancyTab />}
      {activeTab === 'MANAGE' && <AttendanceManagementTab />}
    </div>
  );
};
