import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Clock, Users, CheckCircle2, Calendar, Lock } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, Legend } from 'recharts';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { DashboardOverview } from '../types';

export const DashboardPage: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { user } = useAuth();
  const [data, setData] = useState<DashboardOverview | null>(null);

  useEffect(() => {
    api.get('/dashboard/overview').then((res) => setData(res.data.data));
  }, []);

  if (!data) {
    return <div className="text-slate-500 py-10">Loading dashboard...</div>;
  }

  const chartData = data.departmentStats.map((d) => ({
    name: i18n.language === 'ja' ? d.departmentNameJa : d.departmentName,
    otHours: d.totalOvertimeHours,
    lateCount: d.lateCount,
  }));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">
            {t('dashboard.welcome')}, {user?.fullName}
          </h2>
          <p className="text-sm text-slate-500">{data.yearMonth}</p>
        </div>
        <div
          className={`flex items-center gap-2 px-3.5 py-1.5 rounded-full text-xs font-semibold border ${
            data.monthClosed
              ? 'bg-amber-50 text-amber-700 border-amber-200'
              : 'bg-emerald-50 text-emerald-700 border-emerald-200'
          }`}
        >
          <Lock className="w-3.5 h-3.5" />
          {t('dashboard.monthStatus')}: {data.monthClosed ? t('dashboard.closed') : t('dashboard.open')}
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>{t('dashboard.todayCheckedIn')}</span>
            <Users className="w-4 h-4 text-indigo-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">
            {data.todayCheckedInCount} / {data.totalActiveEmployees}
          </div>
        </div>

        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>{t('dashboard.myWorkedHours')}</span>
            <Clock className="w-4 h-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{data.myMonthlyWorkedHours} h</div>
          <div className="text-xs text-slate-500 mt-0.5">
            OT: <span className="font-semibold text-amber-600">{data.myMonthlyOvertimeHours} h</span>
          </div>
        </div>

        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>{t('dashboard.leaveBalance')}</span>
            <Calendar className="w-4 h-4 text-sky-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{data.myAnnualLeaveBalance} days</div>
        </div>

        <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>{t('dashboard.pendingApprovals')}</span>
            <CheckCircle2 className="w-4 h-4 text-rose-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-slate-900">{data.pendingApprovalsCount}</div>
        </div>
      </div>

      {/* Department OT & Late Chart */}
      <div className="bg-white p-6 rounded-xl border border-slate-200 shadow-sm">
        <h3 className="text-base font-semibold text-slate-900 mb-4">{t('dashboard.deptChart')}</h3>
        <div className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis dataKey="name" tick={{ fontSize: 12 }} />
              <YAxis tick={{ fontSize: 12 }} />
              <Tooltip />
              <Legend />
              <Bar dataKey="otHours" name="OT (Hours)" fill="#4f46e5" radius={[4, 4, 0, 0]} />
              <Bar dataKey="lateCount" name="Late Count" fill="#f59e0b" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
};
