import React from 'react';
import { CheckCircle2, AlertTriangle, XCircle, Info, X } from 'lucide-react';
import { useToastStore } from '../../store/toastStore';

export const ToastContainer: React.FC = () => {
  const { toasts, dismiss } = useToastStore();
  if (toasts.length === 0) return null;

  return (
    <div className="fixed bottom-5 right-5 z-[100] flex flex-col gap-2.5 max-w-sm w-full pointer-events-none">
      {toasts.map((t) => {
        const style =
          t.type === 'success'
            ? 'border-[#22C55E]/40 bg-[#202330] text-white'
            : t.type === 'error'
              ? 'border-[#EF4444]/40 bg-[#202330] text-white'
              : t.type === 'warning'
                ? 'border-[#F59E0B]/40 bg-[#202330] text-white'
                : 'border-[#38BDF8]/40 bg-[#202330] text-white';

        const Icon =
          t.type === 'success'
            ? CheckCircle2
            : t.type === 'error'
              ? XCircle
              : t.type === 'warning'
                ? AlertTriangle
                : Info;

        const iconColor =
          t.type === 'success'
            ? 'text-[#22C55E]'
            : t.type === 'error'
              ? 'text-[#EF4444]'
              : t.type === 'warning'
                ? 'text-[#F59E0B]'
                : 'text-[#38BDF8]';

        return (
          <div
            key={t.id}
            className={`pointer-events-auto flex items-start gap-3 rounded-xl border px-4 py-3 shadow-2xl backdrop-blur-md ${style}`}
          >
            <Icon className={`w-5 h-5 shrink-0 mt-0.5 ${iconColor}`} />
            <p className="text-sm text-[#D1D5DB] flex-1 leading-snug">{t.message}</p>
            <button
              onClick={() => dismiss(t.id)}
              className="text-[#9CA3AF] hover:text-white transition"
              aria-label="Đóng thông báo"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
};
