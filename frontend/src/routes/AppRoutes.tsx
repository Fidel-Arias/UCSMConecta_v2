import React, { useEffect } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { useAuthStore } from '../store/useAuthStore';
import { RequireAuth } from '../features/auth/components/RequireAuth';
import { MainLayout } from '../components/layout/MainLayout';
import { DashboardPage } from '../features/dashboard/pages/DashboardPage';
import { SchoolsPage } from '../features/schools/pages/SchoolsPage';
import { AcademicDegreesPage } from '../features/academic-degrees/pages/AcademicDegreesPage';
import { CongressesPage } from '../features/congresses/pages/CongressesPage';
import { ParticipantsPage } from '../features/participants/pages/ParticipantsPage';
import { BulkImportPage } from '../features/participants/pages/BulkImportPage';
import { SessionsPage } from '../features/sessions/pages/SessionsPage';
import { AttendancePage } from '../features/attendance/pages/AttendancePage';
import { AuditPage } from '../features/audit/pages/AuditPage';
import { LocationsPage } from '../features/locations/pages/LocationsPage';
import { AdminsPage } from '../features/admins/pages/AdminsPage';
import { ReportsPage } from '../features/reports/pages/ReportsPage';
import { CommentsPage } from '../features/comments/pages/CommentsPage';
import { CredentialMailsPage } from '../features/credential-mails/pages/CredentialMailsPage';
import { QrIdentifyPage } from '../features/qr-identify/pages/QrIdentifyPage';
import { PresentationRegistrationsPage } from '../features/presentation-registrations/pages/PresentationRegistrationsPage';

export const AppRoutes: React.FC = () => {
  const { initAuth } = useAuthStore();

  useEffect(() => {
    initAuth();
  }, [initAuth]);

  return (
    <BrowserRouter>
      <Routes>
        {/* Rutas Protegidas dentro del Shell MainLayout */}
        <Route
          path="/"
          element={
            <RequireAuth>
              <MainLayout />
            </RequireAuth>
          }
        >
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="schools" element={<RequireAuth allowedRoles={['SUPER_ADMIN']}><SchoolsPage /></RequireAuth>} />
          <Route path="degrees" element={<RequireAuth allowedRoles={['SUPER_ADMIN']}><AcademicDegreesPage /></RequireAuth>} />
          <Route path="locations" element={<LocationsPage />} />
          <Route path="congresses" element={<CongressesPage />} />
          <Route path="participants" element={<ParticipantsPage />} />
          <Route path="participants/import" element={<BulkImportPage />} />
          <Route path="sessions" element={<SessionsPage />} />
          <Route path="attendance" element={<AttendancePage />} />
          <Route path="presentation-registrations" element={<RequireAuth allowedRoles={['SUPER_ADMIN', 'ADMIN']}><PresentationRegistrationsPage /></RequireAuth>} />
          <Route path="credential-mails" element={<RequireAuth allowedRoles={['SUPER_ADMIN', 'ADMIN']}><CredentialMailsPage /></RequireAuth>} />
          <Route path="comments" element={<RequireAuth allowedRoles={['SUPER_ADMIN', 'ADMIN']}><CommentsPage /></RequireAuth>} />
          <Route path="reports" element={<ReportsPage />} />
          <Route path="audit" element={<AuditPage />} />
          <Route path="qr-identify" element={<RequireAuth allowedRoles={['SUPER_ADMIN', 'ADMIN']}><QrIdentifyPage /></RequireAuth>} />
          <Route path="admins" element={<RequireAuth allowedRoles={['SUPER_ADMIN']}><AdminsPage /></RequireAuth>} />
        </Route>

        {/* Fallback general */}
        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
};
