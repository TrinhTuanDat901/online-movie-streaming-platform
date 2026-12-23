import React, { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { PublicLayout } from '../layouts/PublicLayout';
import { CustomerDashboardLayout } from '../layouts/CustomerDashboardLayout';
import { StaffAdminLayout } from '../layouts/StaffAdminLayout';
import { CustomerProtectedRoute, StaffProtectedRoute } from '../routes/ProtectedRoutes';
import { ToastContainer } from '../components/common/ToastContainer';

import { HomePage } from '../pages/public/HomePage';
import { CatalogListPage } from '../pages/public/CatalogListPage';
import { SearchPage } from '../pages/public/SearchPage';
import { PersonPage } from '../pages/public/PersonPage';
import { FilmDetailPage } from '../pages/public/FilmDetailPage';
import { WatchPage } from '../pages/public/WatchPage';

import { LoginPage } from '../pages/auth/LoginPage';
import { RegisterPage } from '../pages/auth/RegisterPage';
import { ForgotPasswordPage } from '../pages/auth/ForgotPasswordPage';
import { OidcCallbackPage } from '../pages/auth/OidcCallbackPage';

import { CustomerProfilePage } from '../pages/customer/CustomerProfilePage';
import { ChangePasswordPage } from '../pages/customer/ChangePasswordPage';
import { FavoritesPage } from '../pages/customer/FavoritesPage';
import { WatchlistsPage } from '../pages/customer/WatchlistsPage';
import { WatchHistoryPage } from '../pages/customer/WatchHistoryPage';

import { StaffDashboardPage } from '../pages/staff/StaffDashboardPage';
import { StaffCustomersPage } from '../pages/staff/StaffCustomersPage';
import { StaffFilmsPage } from '../pages/staff/StaffFilmsPage';
import { StaffTaxonomiesPage } from '../pages/staff/StaffTaxonomiesPage';
import { StaffPeoplePage } from '../pages/staff/StaffPeoplePage';
import { StaffIssuesPage } from '../pages/staff/StaffIssuesPage';
import { StaffModerationPage } from '../pages/staff/StaffModerationPage';
import { StaffProfilePage } from '../pages/staff/StaffProfilePage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

const ScrollToTop: React.FC = () => {
  const { pathname, search } = useLocation();
  useEffect(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' });
  }, [pathname, search]);
  return null;
};

export const App: React.FC = () => {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <ScrollToTop />
        <Routes>
          {/* Standalone Auth Routes */}
          <Route path="/dang-nhap" element={<LoginPage />} />
          <Route path="/dang-ky" element={<RegisterPage />} />
          <Route path="/quen-mat-khau" element={<ForgotPasswordPage />} />
          <Route path="/auth/callback" element={<OidcCallbackPage />} />

          {/* Public Discovery & Streaming Routes */}
          <Route element={<PublicLayout />}>
            <Route path="/" element={<Navigate to="/phimhay" replace />} />
            <Route path="/phimhay" element={<HomePage />} />
            <Route path="/phim-le" element={<CatalogListPage presetFormat="MOVIE" mode="format" />} />
            <Route path="/phim-bo" element={<CatalogListPage presetFormat="SERIES" mode="format" />} />
            <Route path="/the-loai/:slug" element={<CatalogListPage mode="genre" />} />
            <Route path="/quoc-gia/:slug" element={<CatalogListPage mode="country" />} />
            <Route path="/chu-de/:slug" element={<CatalogListPage mode="topic" />} />
            <Route path="/danh-muc" element={<CatalogListPage mode="all" />} />
            <Route path="/tim-kiem" element={<SearchPage />} />
            <Route path="/nghe-si/:id" element={<PersonPage />} />
            <Route path="/phim/:slug" element={<FilmDetailPage />} />
            <Route path="/xem-phim/:slug" element={<WatchPage />} />
            <Route path="/xem-phim/:slug/:episodeId" element={<WatchPage />} />
          </Route>

          {/* Customer Protected Dashboard */}
          <Route element={<CustomerProtectedRoute />}>
            <Route element={<CustomerDashboardLayout />}>
              <Route path="/tai-khoan" element={<CustomerProfilePage />} />
              <Route path="/tai-khoan/doi-mat-khau" element={<ChangePasswordPage />} />
              <Route path="/tai-khoan/yeu-thich" element={<FavoritesPage />} />
              <Route path="/tai-khoan/danh-sach" element={<WatchlistsPage />} />
              <Route path="/tai-khoan/xem-tiep" element={<WatchHistoryPage />} />
            </Route>
          </Route>

          {/* Staff Protected Portal */}
          <Route element={<StaffProtectedRoute />}>
            <Route element={<StaffAdminLayout />}>
              <Route path="/staff" element={<Navigate to="/staff/dashboard" replace />} />
              <Route path="/staff/dashboard" element={<StaffDashboardPage />} />
              <Route path="/staff/customers" element={<StaffCustomersPage />} />
              <Route path="/staff/films" element={<StaffFilmsPage />} />
              <Route path="/staff/taxonomies" element={<StaffTaxonomiesPage />} />
              <Route path="/staff/people" element={<StaffPeoplePage />} />
              <Route path="/staff/issues" element={<StaffIssuesPage />} />
              <Route path="/staff/moderation" element={<StaffModerationPage />} />
              <Route path="/staff/profile" element={<StaffProfilePage />} />
            </Route>
          </Route>

          {/* Fallback */}
          <Route path="*" element={<Navigate to="/phimhay" replace />} />
        </Routes>
        <ToastContainer />
      </BrowserRouter>
    </QueryClientProvider>
  );
};

export default App;
