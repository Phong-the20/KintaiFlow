import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { LogIn, LogOut, Download } from 'lucide-react';
import { api } from '../api/client';
import { AttendanceRecord, MonthlySummary } from '../types';

export const AttendancePage: React.FC = () => {
  const { t } = useTranslation();
  const [today, setToday] = useState<AttendanceRecord | null>(null);
  const [yearMonth, setYearMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const [summary, setSummary] = useState<MonthlySummary | null>(null);
  const [note, setNote] = useState('');
  const [now, setNow] = useState(new Date());
  const [msg, setMsg] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  const loadData = async () => {
    const [tRes, mRes] = await Promise.all([
      api.get('/attendance/today'),
      api.get(`/attendance/monthly?yearMonth=${yearMonth}`),
    ]);
    setToday(tRes.data.data);
    setSummary(mRes.data.data);
  };

  useEffect(() => {
    loadData();
  }, [yearMonth]);

  const handleAction = async (type: 'check-in' | 'check-out') => {
    setMsg(null);
    try {
      await api.post(`/attendance/${type}`, { note });
      setNote('');
      setMsg({ type: 'ok', text: type === 'check-in' ? 'Checked in!' : 'Checked out!' });
      await loadData();
    } catch (err: any) {
      setMsg({ type: 'err', text: err.response?.data?.message || 'Action failed' });
    }
  };

  const handleExportPdf = async () => {
    const res = await api.get(`/reports/personal-pdf?yearMonth=${yearMonth}`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data]));
    const a = document.createElement('a');
    a.href = url;
    a.download = `kintai-${yearMonth}.pdf`;
    a.click();
  };

  const fmtTime = (iso: string | null) => (iso ? iso.slice(11, 16) : '--:--');

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h2 className="text-2xl font-bold text-slate-900">{t('attendance.title')}</h2>
        <div className="flex items-center gap-3">
          <input
            type="month"
            value={yearMonth}
            onChange={(e) => setYearMonth(e.target.value)}
            className="px-3 py-2 rounded-lg border border-slate-300 bg-white text-sm"
          />
          <button
            onClick={handleExportPdf}
            className="flex items-center gap-2 px-3.5 py-2 rounded-lg bg-slate-800 hover:bg-slate-900 text-white text-sm font-medium cursor-pointer"
          >
            <Download className="w-4 h-4" />
            {t('attendance.exportPdf')}
          </button>
        </div>
      </div>

      {/* Dakoku Panel */}
      <div className="bg-white p-6 rounded-xl border border-slate-200 shadow-sm flex flex-col md:flex-row items-center justify-between gap-6">
        <div>
          <div className="text-3xl font-mono font-bold text-slate-900">
            {now.toLocaleTimeString('ja-JP', { hour12: false })}
          </div>
          <div className="text-sm text-slate-500 mt-1">
            {now.toLocaleDateString('en-CA')} • In: <b>{fmtTime(today?.checkInTime ?? null)}</b> | Out:{' '}
            <b>{fmtTime(today?.checkOutTime ?? null)}</b>
          </div>
        </div>

        <div className="flex-1 w-full max-w-md">
          <input
            type="text"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder={t('attendance.notePlaceholder')}
            className="w-full px-3.5 py-2 rounded-lg border border-slate-300 text-sm"
          />
        </div>

        <div className="flex gap-3">
          <button
            onClick={() => handleAction('check-in')}
            disabled={!!today?.checkInTime}
            className="flex items-center gap-2 px-5 py-2.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-semibold text-sm disabled:opacity-40 cursor-pointer"
          >
            <LogIn className="w-4 h-4" />
            {t('attendance.checkIn')}
          </button>
          <button
            onClick={() => handleAction('check-out')}
            disabled={!today?.checkInTime || !!today?.checkOutTime}
            className="flex items-center gap-2 px-5 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white font-semibold text-sm disabled:opacity-40 cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            {t('attendance.checkOut')}
          </button>
        </div>
      </div>

      {msg && (
        <div
          className={`p-3 rounded-lg text-sm border ${
            msg.type === 'ok'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-700'
              : 'bg-rose-50 border-rose-200 text-rose-700'
          }`}
        >
          {msg.text}
        </div>
      )}

      {/* Monthly Summary */}
      {summary && (
        <>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            <div className="bg-white p-4 rounded-xl border border-slate-200">
              <div className="text-xs text-slate-500">{t('attendance.summaryDays')}</div>
              <div className="text-xl font-bold text-slate-900 mt-1">{summary.totalWorkDays}</div>
            </div>
            <div className="bg-white p-4 rounded-xl border border-slate-200">
              <div className="text-xs text-slate-500">{t('attendance.summaryHours')}</div>
              <div className="text-xl font-bold text-slate-900 mt-1">
                {(summary.totalWorkedMinutes / 60).toFixed(1)} h
              </div>
            </div>
            <div className="bg-white p-4 rounded-xl border border-slate-200">
              <div className="text-xs text-slate-500">{t('attendance.summaryOt')}</div>
              <div className="text-xl font-bold text-amber-600 mt-1">
                {(
                  (summary.totalOvertimeMinutes +
                    summary.totalNightOvertimeMinutes +
                    summary.totalHolidayOvertimeMinutes) /
                  60
                ).toFixed(1)}{' '}
                h
              </div>
            </div>
            <div className="bg-white p-4 rounded-xl border border-slate-200">
              <div className="text-xs text-slate-500">{t('attendance.summaryLate')}</div>
              <div className="text-xl font-bold text-rose-600 mt-1">{summary.lateCount}</div>
            </div>
          </div>

          <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-slate-600 text-xs uppercase border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">{t('attendance.date')}</th>
                  <th className="px-4 py-3">{t('attendance.inTime')}</th>
                  <th className="px-4 py-3">{t('attendance.outTime')}</th>
                  <th className="px-4 py-3">{t('attendance.worked')}</th>
                  <th className="px-4 py-3">{t('attendance.ot')}</th>
                  <th className="px-4 py-3">{t('attendance.late')}</th>
                  <th className="px-4 py-3">{t('attendance.status')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {summary.records.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-medium">{r.workDate}</td>
                    <td className="px-4 py-3 font-mono">{fmtTime(r.checkInTime)}</td>
                    <td className="px-4 py-3 font-mono">{fmtTime(r.checkOutTime)}</td>
                    <td className="px-4 py-3">{(r.workedMinutes / 60).toFixed(1)} h</td>
                    <td className="px-4 py-3 font-mono text-xs">
                      {r.overtimeMinutes}m / {r.nightOvertimeMinutes}m / {r.holidayOvertimeMinutes}m
                    </td>
                    <td className="px-4 py-3">{r.lateMinutes > 0 ? `${r.lateMinutes}m` : '-'}</td>
                    <td className="px-4 py-3">
                      <span className="px-2 py-0.5 rounded-full text-xs font-medium bg-indigo-50 text-indigo-700">
                        {r.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  );
};
