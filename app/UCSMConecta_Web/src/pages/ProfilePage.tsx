import React, { useState, useEffect, useCallback, useRef } from 'react';
import { portalApi } from '../api/portalApi';
import type { 
  MeProfileResponse, 
  MeCongressResponse, 
  MyAttendanceResponse, 
  MyRefreshmentResponse, 
  MyRegistrationResponse 
} from '../types/portalTypes';
import { ProfileHeaderCard } from '../components/profile/ProfileHeaderCard';
import { ParticipantStatsGrid } from '../components/profile/ParticipantStatsGrid';
import { QrCredentialCard } from '../components/profile/QrCredentialCard';
import { AttendancesListCard } from '../components/profile/AttendancesListCard';
import { Loader2, RefreshCw, AlertCircle } from 'lucide-react';

export const ProfilePage: React.FC = () => {
  // Datos principales
  const [profile, setProfile] = useState<MeProfileResponse | null>(null);
  const [congresses, setCongresses] = useState<MeCongressResponse[]>([]);
  const [activeCongress, setActiveCongress] = useState<MeCongressResponse | null>(null);

  // Datos específicos del congreso seleccionado
  const [attendances, setAttendances] = useState<MyAttendanceResponse[]>([]);
  const [refreshments, setRefreshments] = useState<MyRefreshmentResponse[]>([]);
  const [registrations, setRegistrations] = useState<MyRegistrationResponse[]>([]);

  // QR
  const [qrBlobUrl, setQrBlobUrl] = useState<string | null>(null);
  const [isLoadingQr, setIsLoadingQr] = useState<boolean>(false);
  const [qrError, setQrError] = useState<boolean>(false);
  const previousQrUrlRef = useRef<string | null>(null);

  // Estados de carga generales
  const [isLoadingProfile, setIsLoadingProfile] = useState<boolean>(true);
  const [isLoadingDetails, setIsLoadingDetails] = useState<boolean>(false);
  const [globalError, setGlobalError] = useState<string | null>(null);
  const [isRefreshing, setIsRefreshing] = useState<boolean>(false);

  // Carga de la imagen QR para el congreso activo
  const loadQr = useCallback(async (congressCode: string) => {
    setIsLoadingQr(true);
    setQrError(false);
    try {
      const blob = await portalApi.getCongressQrBlob(congressCode);
      const url = URL.createObjectURL(blob);
      if (previousQrUrlRef.current) {
        URL.revokeObjectURL(previousQrUrlRef.current);
      }
      previousQrUrlRef.current = url;
      setQrBlobUrl(url);
    } catch (_) {
      setQrError(true);
    } finally {
      setIsLoadingQr(false);
    }
  }, []);

  // Carga de asistencias, refrigerios e inscripciones
  const loadCongressDetails = useCallback(async (congressCode: string) => {
    setIsLoadingDetails(true);
    try {
      const [attRes, refRes, regRes] = await Promise.allSettled([
        portalApi.getMyAttendances(congressCode),
        portalApi.getMyRefreshments(congressCode),
        portalApi.getMyRegistrations(congressCode),
      ]);

      if (attRes.status === 'fulfilled') setAttendances(attRes.value);
      if (refRes.status === 'fulfilled') setRefreshments(refRes.value);
      if (regRes.status === 'fulfilled') setRegistrations(regRes.value);
    } catch (e) {
      console.error('Error al cargar detalles del congreso', e);
    } finally {
      setIsLoadingDetails(false);
    }
  }, []);

  // Carga inicial del perfil y congresos
  const loadInitialData = useCallback(async () => {
    setIsLoadingProfile(true);
    setGlobalError(null);
    try {
      const [profileData, congressesData] = await Promise.all([
        portalApi.getProfile(),
        portalApi.getMyCongresses(),
      ]);

      setProfile(profileData);
      setCongresses(congressesData);

      // Auto-seleccionar congreso activo o el primero disponible
      if (congressesData.length > 0) {
        const active = congressesData.find((c) => c.congress.isActive) || congressesData[0];
        setActiveCongress(active || null);
        if (active) {
          loadCongressDetails(active.congress.code);
          loadQr(active.congress.code);
        }
      }
    } catch (err: any) {
      setGlobalError(err.message || 'No se pudo cargar la información de tu perfil');
    } finally {
      setIsLoadingProfile(false);
    }
  }, [loadCongressDetails, loadQr]);

  useEffect(() => {
    loadInitialData();

    return () => {
      if (previousQrUrlRef.current) {
        URL.revokeObjectURL(previousQrUrlRef.current);
      }
    };
  }, [loadInitialData]);

  // Manejo de cambio de congreso
  const handleSelectCongress = (congress: MeCongressResponse) => {
    setActiveCongress(congress);
    loadCongressDetails(congress.congress.code);
    loadQr(congress.congress.code);
  };

  // Recarga manual
  const handleRefresh = async () => {
    if (!activeCongress) {
      await loadInitialData();
      return;
    }
    setIsRefreshing(true);
    try {
      await Promise.all([
        loadCongressDetails(activeCongress.congress.code),
        loadQr(activeCongress.congress.code),
      ]);
    } finally {
      setIsRefreshing(false);
    }
  };

  // Pantalla de carga
  if (isLoadingProfile) {
    return (
      <div className="py-24 flex flex-col items-center justify-center gap-3">
        <Loader2 className="w-10 h-10 animate-spin text-[#3EC4AB]" />
        <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">
          Cargando credencial y perfil...
        </p>
      </div>
    );
  }

  // Error global
  if (globalError || !profile) {
    return (
      <div className="py-16 text-center space-y-4 max-w-sm mx-auto">
        <div className="inline-flex p-3 rounded-full bg-rose-50 text-rose-500">
          <AlertCircle className="w-8 h-8" />
        </div>
        <div className="space-y-1">
          <h2 className="text-base font-bold text-slate-800 dark:text-white">
            Error al acceder al perfil
          </h2>
          <p className="text-xs text-slate-500">
            {globalError || 'Asegúrate de tener un participante asociado a tu usuario'}
          </p>
        </div>
        <button
          onClick={loadInitialData}
          className="px-4 py-2 rounded-xl bg-[#3EC4AB] text-white text-xs font-bold hover:bg-[#3EC4AB]/90 transition-colors cursor-pointer"
        >
          Reintentar
        </button>
      </div>
    );
  }

  // Contadores para métricas
  const confirmedAttendancesCount = attendances.filter(
    (a) => a.status === 'PRESENT' || a.status === 'ATTENDED'
  ).length;

  const deliveredRefreshmentsCount = refreshments.filter(
    (r) => r.status === 'DELIVERED'
  ).length;

  const activeRegistrationsCount = registrations.filter(
    (r) => r.status !== 'CANCELLED'
  ).length;

  return (
    <div className="space-y-5 animate-in fade-in duration-300">
      
      {/* Botón flotante de refrescar / estado */}
      <div className="flex items-center justify-between">
        <span className="text-xs font-bold text-slate-400 uppercase tracking-wider">
          Mi Información
        </span>
        <button
          onClick={handleRefresh}
          disabled={isRefreshing || isLoadingDetails}
          className="flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-[#3EC4AB] bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 px-3 py-1.5 rounded-xl transition-all shadow-2xs cursor-pointer disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${isRefreshing ? 'animate-spin text-[#3EC4AB]' : ''}`} />
          <span>Actualizar</span>
        </button>
      </div>

      {/* 1. Header con datos del participante y selector de congreso */}
      <ProfileHeaderCard
        profile={profile}
        congresses={congresses}
        activeCongress={activeCongress}
        onSelectCongress={handleSelectCongress}
      />

      {/* 2. Métricas y estadísticas rápidas */}
      <ParticipantStatsGrid
        totalAttendances={confirmedAttendancesCount}
        totalRefreshments={deliveredRefreshmentsCount}
        totalRegistrations={activeRegistrationsCount}
      />

      {/* 3. Credencial QR oficial con modal de escaneo rápido */}
      <QrCredentialCard
        qrBlobUrl={qrBlobUrl}
        isLoadingQr={isLoadingQr}
        qrError={qrError}
        profile={profile}
        activeCongress={activeCongress}
        onRetryQr={() => activeCongress && loadQr(activeCongress.congress.code)}
      />

      {/* 4. Lista detallada de asistencias confirmadas, inscripciones y refrigerios */}
      <AttendancesListCard
        attendances={attendances}
        refreshments={refreshments}
        registrations={registrations}
        isLoading={isLoadingDetails}
      />

    </div>
  );
};
