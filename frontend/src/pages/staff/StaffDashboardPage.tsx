import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Film,
  Tv,
  Users,
  AlertTriangle,
  MessageSquareWarning,
  Eye,
  RefreshCw,
  ArrowRight,
  ScrollText,
} from 'lucide-react';
import { staffService } from '../../services/staffService';
import { formatCompactViews, formatDateTime, formatIssueCategory } from '../../utils/format';

export const StaffDashboardPage: React.FC = () => {
  const { data: kpis, isLoading, refetch, isFetching } = useQuery({
    queryKey: ['staff-kpis'],
    queryFn: () => staffService.getKpis(),
  });

  if (isLoading || !kpis) {
    return <div className="py-20 text-center text-sm text-[#9CA3AF]">Đang tổng hợp chỉ số vận hành...</div>;
  }

  const cards = [
    {
      label: 'Phim đã xuất bản',
      value: kpis.totalPublishedFilms,
      sub: `+ ${kpis.totalDraftFilms} bản nháp`,
      icon: Film,
      accent: 'border-l-[#F5C542]',
      iconColor: 'text-[#F5C542]',
      to: '/staff/films',
    },
    {
      label: 'Tổng tập phim',
      value: kpis.totalPublishedEpisodes,
      sub: 'Đã xuất bản',
      icon: Tv,
      accent: 'border-l-[#38BDF8]',
      iconColor: 'text-[#38BDF8]',
      to: '/staff/films',
    },
    {
      label: 'Khách hàng thành viên',
      value: kpis.totalRegisteredCustomers,
      sub: 'Tài khoản Customer',
      icon: Users,
      accent: 'border-l-[#22C55E]',
      iconColor: 'text-[#22C55E]',
      to: '/staff/customers',
    },
    {
      label: 'Tổng lượt xem',
      value: formatCompactViews(kpis.totalViews),
      sub: 'Lũy kế toàn nền tảng',
      icon: Eye,
      accent: 'border-l-[#F5C542]',
      iconColor: 'text-[#F5C542]',
      to: '/staff/films',
    },
    {
      label: 'Báo lỗi chờ xử lý',
      value: kpis.openIssueReports,
      sub: 'Hàng đợi Báo lỗi',
      icon: AlertTriangle,
      accent: 'border-l-[#EF4444]',
      iconColor: 'text-[#EF4444]',
      to: '/staff/issues',
    },
    {
      label: 'Bình luận bị báo cáo',
      value: kpis.flaggedComments,
      sub: 'Cần kiểm duyệt',
      icon: MessageSquareWarning,
      accent: 'border-l-[#F59E0B]',
      iconColor: 'text-[#F59E0B]',
      to: '/staff/moderation',
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-white">Tổng quan Vận hành (Staff KPIs)</h1>
          <p className="text-xs text-[#9CA3AF] mt-1">Theo dõi sức khỏe danh mục phim, phiếu báo lỗi và kiểm duyệt cộng đồng theo thời gian thực.</p>
        </div>
        <button
          onClick={() => refetch()}
          disabled={isFetching}
          className="inline-flex items-center gap-2 rounded-xl bg-[#202330] hover:bg-[#272B3B] border border-[#2E3346] px-4 py-2 text-xs font-semibold text-white cursor-pointer"
        >
          <RefreshCw className={`w-4 h-4 text-[#F5C542] ${isFetching ? 'animate-spin' : ''}`} /> Làm mới số liệu
        </button>
      </div>

      {/* KPI Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
        {cards.map((c) => (
          <Link
            key={c.label}
            to={c.to}
            className={`rounded-2xl bg-[#202330] border border-[#2E3346] border-l-4 ${c.accent} p-5 hover:bg-[#272B3B]/80 transition flex items-start justify-between`}
          >
            <div>
              <p className="text-xs font-semibold text-[#9CA3AF] uppercase">{c.label}</p>
              <p className="text-3xl font-extrabold text-white mt-1.5">{c.value}</p>
              <p className="text-xs text-[#9CA3AF] mt-1">{c.sub}</p>
            </div>
            <div className={`p-2.5 rounded-xl bg-[#191B24] ${c.iconColor}`}>
              <c.icon className="w-5 h-5" />
            </div>
          </Link>
        ))}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        {/* Priority Open Issues */}
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-[#EF4444]" /> Phiếu báo lỗi chờ xử lý
            </h2>
            <Link to="/staff/issues" className="text-xs font-semibold text-[#F5C542] hover:underline flex items-center gap-1">
              Xem tất cả <ArrowRight className="w-3.5 h-3.5" />
            </Link>
          </div>

          {kpis.recentOpenIssues.length === 0 ? (
            <p className="text-xs text-[#9CA3AF] py-6 text-center">Tuyệt vời! Hiện không có phiếu báo lỗi nào đang mở.</p>
          ) : (
            <div className="divide-y divide-[#2E3346]">
              {kpis.recentOpenIssues.map((issue) => (
                <div key={issue.id} className="py-3 flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-sm font-semibold text-white truncate">
                      {issue.filmViTitle} {issue.episodeNumber ? `(Tập ${issue.episodeNumber})` : ''}
                    </p>
                    <p className="text-xs text-[#EF4444] font-medium mt-0.5">
                      {formatIssueCategory(issue.issueCategory)}
                      {issue.serverLabel ? ` • ${issue.serverLabel}` : ''}
                    </p>
                    {issue.note && <p className="text-xs text-[#9CA3AF] mt-0.5 line-clamp-1">{issue.note}</p>}
                  </div>
                  <Link
                    to="/staff/issues"
                    className="shrink-0 rounded-lg bg-[#F5C542] text-[#191B24] px-3 py-1.5 text-xs font-bold"
                  >
                    Xử lý
                  </Link>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Audit Log Feed */}
        <div className="rounded-2xl bg-[#202330] border border-[#2E3346] p-5 space-y-4">
          <h2 className="text-base font-bold text-white flex items-center gap-2">
            <ScrollText className="w-4 h-4 text-[#38BDF8]" /> Nhật ký kiểm toán Staff gần nhất (Audit Logs)
          </h2>
          <div className="divide-y divide-[#2E3346] max-h-80 overflow-y-auto">
            {kpis.recentAuditLogs.map((log) => (
              <div key={log.id} className="py-2.5 text-xs space-y-0.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-bold text-[#F5C542]">{log.actionType}</span>
                  <span className="text-[#9CA3AF]">{formatDateTime(log.createdAt)}</span>
                </div>
                <p className="text-[#D1D5DB]">{log.reason}</p>
                <p className="text-[11px] text-[#9CA3AF]">
                  Thực hiện: {log.staffName} ({log.staffEmail}) • {log.targetEntity}
                </p>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
