import React from 'react';
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuthStore } from '../store/authStore';
import { toast } from '../store/toastStore';

export const CustomerProtectedRoute: React.FC = () => {
  const { user } = useAuthStore();
  const location = useLocation();

  if (!user) {
    return <Navigate to={`/dang-nhap?redirect=${encodeURIComponent(location.pathname)}`} replace />;
  }
  if (user.role !== 'CUSTOMER') {
    return <Navigate to="/staff/dashboard" replace />;
  }
  return <Outlet />;
};

export const StaffProtectedRoute: React.FC = () => {
  const { user } = useAuthStore();
  const location = useLocation();

  if (!user) {
    return <Navigate to={`/dang-nhap?redirect=${encodeURIComponent(location.pathname)}`} replace />;
  }
  if (user.role !== 'STAFF') {
    toast.error('403 Forbidden — Khu vực này chỉ dành cho Quản trị viên (STAFF).');
    return <Navigate to="/phimhay" replace />;
  }
  return <Outlet />;
};
