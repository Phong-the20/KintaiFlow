import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { FileSpreadsheet, Lock, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import { Department, Holiday, MonthlyClosing, UserProfile } from '../types';

export const AdminPage: React.FC = () => {
  const { t } = useTranslation();
  const [tab, setTab] = useState<'employees' | 'holidays' | 'closings'>('employees');
  const [employees, setEmployees] = useState<UserProfile[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [holidays, setHolidays] = useState<Holiday[]>([]);
  const [closings, setClosings] = useState<MonthlyClosing[]>([]);
  const [yearMonth, setYearMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [newEmp, setNewEmp] = useState({
    employeeCode: '',
    email: '',
    password: 'Password123!',
    fullName: '',
    fullNameJa: '',
    role: 'EMPLOYEE',
    departmentId: 1,
    annualLeaveBalance: 12,
  });

  const [newHol, setNewHol] = useState({
    holidayDate: '',
    name: '',
    nameJa: '',
    national: true,
  });

  const load = async () => {
    const [eRes, dRes, hRes, cRes] = await Promise.all([
      api.get('/admin/employees'),
      api.get('/admin/departments'),
      api.get('/admin/holidays'),
      api.get('/admin/closings'),
    ]);
    setEmployees(eRes.data.data);
    setDepartments(dRes.data.data);
    if (dRes.data.data.length > 0) {
      setNewEmp((prev) => ({ ...prev, departmentId: prev.departmentId || dRes.data.data[0].id }));
    }
    setHolidays(hRes.data.data);
    setClosings(cRes.data.data);
  };

  useEffect(() => {
    load();
  }, []);

  const exportExcel = async () => {
    try {
      const res = await api.get(`/reports/monthly-excel?yearMonth=${yearMonth}`, { responseType: 'blob' });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const a = document.createElement('a');
      a.href = url;
      a.download = `kintaiflow-${yearMonth}.xlsx`;
      a.click();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Export failed' });
    }
  };

  const closeMonth = async () => {
    setFeedback(null);
    try {
      await api.post('/admin/closings', { yearMonth, note: 'Closed via HR Admin panel' });
      setFeedback({ type: 'ok', text: `Month ${yearMonth} closed successfully!` });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Failed to close month' });
    }
  };

  const addEmployee = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await api.post('/admin/employees', newEmp);
      setNewEmp({ ...newEmp, employeeCode: '', email: '', fullName: '', fullNameJa: '' });
      setFeedback({ type: 'ok', text: 'Employee created successfully!' });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Failed to create employee' });
    }
  };

  const addHoliday = async (e: React.FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      await api.post('/admin/holidays', newHol);
      setNewHol({ holidayDate: '', name: '', nameJa: '', national: true });
      setFeedback({ type: 'ok', text: 'Holiday added!' });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Failed to add holiday' });
    }
  };

  const deleteHoliday = async (id: number) => {
    setFeedback(null);
    try {
      await api.delete(`/admin/holidays/${id}`);
      setFeedback({ type: 'ok', text: 'Holiday deleted.' });
      await load();
    } catch (err: any) {
      setFeedback({ type: 'err', text: err.response?.data?.message || 'Failed to delete holiday' });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h2 className="text-2xl font-bold text-slate-900">{t('admin.title')}</h2>
        <div className="flex items-center gap-2">
          <input
            type="month"
            value={yearMonth}
            onChange={(e) => setYearMonth(e.target.value)}
            className="px-3 py-2 rounded-lg border border-slate-300 bg-white text-sm"
          />
          <button
            onClick={exportExcel}
            className="flex items-center gap-2 px-4 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-medium cursor-pointer"
          >
            <FileSpreadsheet className="w-4 h-4" />
            {t('admin.exportExcel')}
          </button>
        </div>
      </div>

      <div className="flex gap-2 border-b border-slate-200">
        {(['employees', 'holidays', 'closings'] as const).map((k) => (
          <button
            key={k}
            onClick={() => setTab(k)}
            className={`px-4 py-2.5 text-sm font-medium border-b-2 cursor-pointer ${
              tab === k
                ? 'border-indigo-600 text-indigo-600'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            {t(`admin.${k}`)}
          </button>
        ))}
      </div>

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

      {tab === 'employees' && (
        <div className="space-y-6">
          <form onSubmit={addEmployee} className="bg-white p-5 rounded-xl border border-slate-200 grid grid-cols-1 md:grid-cols-4 gap-3">
            <input
              required
              placeholder="Code (EMP005)"
              value={newEmp.employeeCode}
              onChange={(e) => setNewEmp({ ...newEmp, employeeCode: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <input
              required
              type="email"
              placeholder="Email"
              value={newEmp.email}
              onChange={(e) => setNewEmp({ ...newEmp, email: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <input
              required
              placeholder="Full Name"
              value={newEmp.fullName}
              onChange={(e) => setNewEmp({ ...newEmp, fullName: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <select
              value={newEmp.departmentId}
              onChange={(e) => setNewEmp({ ...newEmp, departmentId: Number(e.target.value) })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
            >
              {departments.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </select>
            <select
              value={newEmp.role}
              onChange={(e) => setNewEmp({ ...newEmp, role: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm bg-white"
            >
              <option value="EMPLOYEE">EMPLOYEE</option>
              <option value="MANAGER">MANAGER</option>
              <option value="HR_ADMIN">HR_ADMIN</option>
            </select>
            <button
              type="submit"
              className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-semibold cursor-pointer"
            >
              {t('admin.addEmployee')}
            </button>
          </form>

          <div className="bg-white rounded-xl border border-slate-200 overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Email</th>
                  <th className="px-4 py-3">Dept</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="px-4 py-3">Leave Bal</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {employees.map((e) => (
                  <tr key={e.id}>
                    <td className="px-4 py-3 font-mono">{e.employeeCode}</td>
                    <td className="px-4 py-3 font-medium">{e.fullName}</td>
                    <td className="px-4 py-3">{e.email}</td>
                    <td className="px-4 py-3">{e.departmentName}</td>
                    <td className="px-4 py-3">{e.role}</td>
                    <td className="px-4 py-3">{e.annualLeaveBalance} d</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'holidays' && (
        <div className="space-y-6">
          <form onSubmit={addHoliday} className="bg-white p-5 rounded-xl border border-slate-200 flex flex-wrap gap-3">
            <input
              type="date"
              required
              value={newHol.holidayDate}
              onChange={(e) => setNewHol({ ...newHol, holidayDate: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <input
              required
              placeholder="Holiday Name (EN)"
              value={newHol.name}
              onChange={(e) => setNewHol({ ...newHol, name: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <input
              required
              placeholder="祝日名 (JA)"
              value={newHol.nameJa}
              onChange={(e) => setNewHol({ ...newHol, nameJa: e.target.value })}
              className="px-3 py-2 rounded-lg border border-slate-300 text-sm"
            />
            <button
              type="submit"
              className="px-4 py-2 bg-indigo-600 text-white rounded-lg text-sm font-semibold cursor-pointer"
            >
              {t('admin.addHoliday')}
            </button>
          </form>

          <div className="bg-white rounded-xl border border-slate-200 overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Name (EN)</th>
                  <th className="px-4 py-3">祝日名 (JA)</th>
                  <th className="px-4 py-3">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {holidays.map((h) => (
                  <tr key={h.id}>
                    <td className="px-4 py-2.5 font-mono">{h.holidayDate}</td>
                    <td className="px-4 py-2.5">{h.name}</td>
                    <td className="px-4 py-2.5">{h.nameJa}</td>
                    <td className="px-4 py-2.5">
                      <button
                        onClick={() => deleteHoliday(h.id)}
                        className="text-rose-600 hover:text-rose-800 cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'closings' && (
        <div className="space-y-4">
          <div className="bg-white p-5 rounded-xl border border-slate-200 flex items-center justify-between">
            <div>
              <div className="font-semibold text-slate-900">Close Attendance for {yearMonth}</div>
              <div className="text-xs text-slate-500">
                Once closed, employees cannot check in/out or submit requests for this month.
              </div>
            </div>
            <button
              onClick={closeMonth}
              className="flex items-center gap-2 px-4 py-2 rounded-lg bg-amber-600 hover:bg-amber-700 text-white text-sm font-semibold cursor-pointer"
            >
              <Lock className="w-4 h-4" />
              {t('admin.closeMonth')}
            </button>
          </div>

          <div className="bg-white rounded-xl border border-slate-200 overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 text-xs uppercase text-slate-600 border-b border-slate-200">
                <tr>
                  <th className="px-4 py-3">Month</th>
                  <th className="px-4 py-3">Closed By</th>
                  <th className="px-4 py-3">Note</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {closings.map((c) => (
                  <tr key={c.id}>
                    <td className="px-4 py-2.5 font-mono font-semibold">{c.yearMonth}</td>
                    <td className="px-4 py-2.5">{c.closedByName}</td>
                    <td className="px-4 py-2.5">{c.note}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};
