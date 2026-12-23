import React from 'react';
import { Outlet } from 'react-router-dom';
import { Header } from '../components/common/Header';
import { Footer } from '../components/common/Footer';
import { MemberGateModal } from '../components/auth/MemberGateModal';

export const PublicLayout: React.FC = () => {
  return (
    <div className="min-h-screen flex flex-col bg-[#191B24] text-white">
      <Header />
      <main className="flex-1 pt-[68px]">
        <Outlet />
      </main>
      <Footer />
      <MemberGateModal />
    </div>
  );
};
