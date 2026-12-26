import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { PlusCircle, XCircle } from 'lucide-react';
import { api } from '../api/client';
import { LeaveOtRequest, RequestType } from '../types';

const REQUEST_TYPES: RequestType[] = [
  'PAID_LEAVE',
  'HALF_DAY_AM',
  'HALF_DAY_PM',
  'SICK_LEAVE',
  'UNPAID_LEAVE',
  'OVERTIME',
  'WFH',
  'ATTENDANCE_CORRECTION',
];

export const RequestsPage: React.FC = () => {
  const { t } = useTranslation();
  const [list, setList] = useState<LeaveOtRequest[]>([]);
  const [requestType, setRequestType] = useState<RequestType>('PAID_LEAVE');
  const [startDate, setStartDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [endDate, setEndDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [startTime, setStartTime] = useState('18:00');
  const [endTime, setEndTime] = useState('20:00');
  const [reason, setReason] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const needsTime = requestType === 'OVERTIME' || requestType === 'ATTENDANCE_CORRECTION';

  const load = async () => {
    const res = await api.get('/requests/mine');
    setList(res.data.data);
  };

  useEffect(() => {
    load();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await api.post('/requests', {
        requestType,
        startDate,
        endDate,
        startTime: needsTime ? startTime : null,
        endTime: needsTime ? endTime : null,
        reason,
      });
      setReason('');
      setFeedback({ type: 'ok', text: 'Request submitted!' });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Submission failed' });
    }
  };

  const handleCancel = async (id: number) => {
    setFeedback(null);
    try {
      await api.post(`/requests/${id}/cancel`);
      setFeedback({ type: 'ok', text: 'Request cancelled.' });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Cancel failed' });
    }
  };

  const statusBadge = (s: string) => {
    if (s === 'APPROVED') return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    if (s === 'REJECTED') return 'bg-rose-50 text-rose-700 border-rose-200';
    if (s === 'CANCELLED') return 'bg-slate-100 text-slate-500 border-slate-200';
    return 'bg-amber-50 text-amber-700 border-amber-200';
  };

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-bold text-slate-900">{t('requests.title')}</h2>

      {/* New Request Form */}
      <form onSubmit={handleSubmit} className="bg-white p-6 rounded-xl border border-slate-200 shadow-sm space-y-4">
        <h3 className="font-semibold text-slate-900 flex items-center gap-2">
          <PlusCircle className="w-4 h-4 text-indigo-600" />
          {t('requests.newRequest')}
        </h3>

        {feedback && (
          <div
            className={`p-3 rounded-lg text-sm border ${
              feedback.type === 'ok'
                ? 'bg-emerald-50 border-emerald-200 text-emerald-700'
                : 'bg-rose-50 border-rose-200 text-rose-700'
            }`}
          >
            {feedback.text}
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.type')}</label>
            <select
              value={requestType}
              onChange={(e) => setRequestType(e.target.value as RequestType)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
            >
              {REQUEST_TYPES.map((rt) => (
                <option key={rt} value={rt}>
                  {rt}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.startDate')}</label>
            <input
              type="date"
              required
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.endDate')}</label>
            <input
              type="date"
              required
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
              className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
          </div>
        </div>

        {needsTime && (
          <div className="grid grid-cols-2 gap-4 max-w-md">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.startTime')}</label>
              <input
                type="time"
                required
                value={startTime}
                onChange={(e) => setStartTime(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.endTime')}</label>
              <input
                type="time"
                required
                value={endTime}
                onChange={(e) => setEndTime(e.target.value)}
                className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
              />
            </div>
          </div>
        )}

        <div>
          <label className="block text-xs font-medium text-slate-600 mb-1">{t('requests.reason')}</label>
          <textarea
            required
            rows={2}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            className="w-full px-3 py-2 rounded-lg border border-slate-300 text-sm"
          />
        </div>

        <button
          type="submit"
          className="px-5 py-2 bg-indigo-600 hover:bg-indigo-700 text-white font-semibold rounded-lg text-sm cursor-pointer"
        >
          {t('requests.submit')}
        </button>
      </form>

      {/* Request History */}
      <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-x-auto">
        <div className="px-5 py-3.5 border-b border-slate-200 font-semibold text-slate-900">
          {t('requests.myRequests')}
        </div>
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 text-slate-600 text-xs uppercase border-b border-slate-200">
            <tr>
              <th className="px-4 py-3">{t('requests.type')}</th>
              <th className="px-4 py-3">Period</th>
              <th className="px-4 py-3">{t('requests.days')}</th>
              <th className="px-4 py-3">{t('requests.reason')}</th>
              <th className="px-4 py-3">{t('requests.status')}</th>
              <th className="px-4 py-3">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {list.map((r) => (
              <tr key={r.id} className="hover:bg-slate-50">
                <td className="px-4 py-3 font-medium">{r.requestType}</td>
                <td className="px-4 py-3 text-xs font-mono">
                  {r.startDate} ~ {r.endDate}
                  {r.startTime ? ` (${r.startTime.slice(0, 5)}-${r.endTime?.slice(0, 5)})` : ''}
                </td>
                <td className="px-4 py-3">{r.durationDays}</td>
                <td className="px-4 py-3 max-w-xs truncate" title={r.reason}>
                  {r.reason}
                  {r.rejectionReason && (
                    <div className="text-xs text-rose-600 mt-0.5">Reject: {r.rejectionReason}</div>
                  )}
                </td>
                <td className="px-4 py-3">
                  <span className={`px-2 py-0.5 rounded-full text-xs font-medium border ${statusBadge(r.status)}`}>
                    {r.status}
                  </span>
                </td>
                <td className="px-4 py-3">
                  {(r.status === 'PENDING_MANAGER' || r.status === 'PENDING_HR') && (
                    <button
                      onClick={() => handleCancel(r.id)}
                      className="flex items-center gap-1 text-xs text-rose-600 hover:underline cursor-pointer"
                    >
                      <XCircle className="w-3.5 h-3.5" />
                      {t('requests.cancel')}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
