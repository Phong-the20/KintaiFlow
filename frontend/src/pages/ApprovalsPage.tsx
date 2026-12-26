import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Check, X } from 'lucide-react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { LeaveOtRequest } from '../types';

export const ApprovalsPage: React.FC = () => {
  const { t } = useTranslation();
  const { user } = useAuth();
  const [pending, setPending] = useState<LeaveOtRequest[]>([]);
  const [allRequests, setAllRequests] = useState<LeaveOtRequest[]>([]);
  const [comments, setComments] = useState<Record<number, string>>({});
  const [err, setErr] = useState('');

  const load = async () => {
    const pRes = await api.get('/requests/pending');
    setPending(pRes.data.data);
    if (user?.role === 'HR_ADMIN') {
      const aRes = await api.get('/requests/all');
      setAllRequests(aRes.data.data);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const decide = async (id: number, action: 'approve' | 'reject') => {
    setErr('');
    try {
      await api.post(`/requests/${id}/${action}`, { comment: comments[id] || '' });
      await load();
    } catch (e: any) {
      setErr(e.response?.data?.message || 'Action failed');
    }
  };

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-bold text-slate-900">{t('approvals.title')}</h2>

      {err && <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">{err}</div>}

      {pending.length === 0 ? (
        <div className="bg-white p-8 rounded-xl border border-slate-200 text-center text-slate-500 text-sm">
          {t('approvals.pendingEmpty')}
        </div>
      ) : (
        <div className="space-y-3">
          {pending.map((r) => (
            <div
              key={r.id}
              className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4"
            >
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="font-semibold text-slate-900">
                    {r.employeeName} ({r.employeeCode})
                  </span>
                  <span className="text-xs px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-medium">
                    {r.requestType}
                  </span>
                  <span className="text-xs px-2 py-0.5 rounded bg-amber-50 text-amber-700 font-medium">
                    {r.status}
                  </span>
                </div>
                <div className="text-xs text-slate-500 font-mono">
                  {r.startDate} ~ {r.endDate} ({r.durationDays} days)
                </div>
                <div className="text-sm text-slate-700">{r.reason}</div>
              </div>

              <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2">
                <input
                  type="text"
                  placeholder={t('approvals.commentPrompt')}
                  value={comments[r.id] || ''}
                  onChange={(e) => setComments({ ...comments, [r.id]: e.target.value })}
                  className="px-3 py-1.5 rounded-lg border border-slate-300 text-sm w-56"
                />
                <button
                  onClick={() => decide(r.id, 'approve')}
                  className="flex items-center justify-center gap-1 px-3.5 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium cursor-pointer"
                >
                  <Check className="w-4 h-4" />
                  {t('approvals.approve')}
                </button>
                <button
                  onClick={() => decide(r.id, 'reject')}
                  className="flex items-center justify-center gap-1 px-3.5 py-1.5 rounded-lg bg-rose-600 hover:bg-rose-700 text-white text-sm font-medium cursor-pointer"
                >
                  <X className="w-4 h-4" />
                  {t('approvals.reject')}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {user?.role === 'HR_ADMIN' && allRequests.length > 0 && (
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-x-auto">
          <div className="px-5 py-3.5 border-b border-slate-200 font-semibold text-slate-900">
            {t('approvals.allHistory')}
          </div>
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 text-slate-600 text-xs uppercase border-b border-slate-200">
              <tr>
                <th className="px-4 py-3">Employee</th>
                <th className="px-4 py-3">Type</th>
                <th className="px-4 py-3">Dates</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Reason</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {allRequests.map((r) => (
                <tr key={r.id}>
                  <td className="px-4 py-2.5 font-medium">{r.employeeName}</td>
                  <td className="px-4 py-2.5">{r.requestType}</td>
                  <td className="px-4 py-2.5 font-mono text-xs">
                    {r.startDate} ~ {r.endDate}
                  </td>
                  <td className="px-4 py-2.5">{r.status}</td>
                  <td className="px-4 py-2.5 truncate max-w-xs">{r.reason}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
