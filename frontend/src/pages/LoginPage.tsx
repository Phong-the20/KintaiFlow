import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext';

export const LoginPage: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('dev@kintaiflow.jp');
  const [password, setPassword] = useState('Password123!');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/');
    } catch (err: any) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setSubmitting(false);
    }
  };

  const quickFill = (demoEmail: string) => {
    setEmail(demoEmail);
    setPassword('Password123!');
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-900 via-indigo-950 to-slate-900 p-4">
      <div className="w-full max-w-md bg-white rounded-2xl shadow-2xl p-8 space-y-6">
        <div className="flex justify-between items-start">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-xl bg-indigo-600 text-white flex items-center justify-center font-bold text-xl">
              勤
            </div>
            <div>
              <h1 className="text-xl font-bold text-slate-900">{t('login.title')}</h1>
              <p className="text-xs text-slate-500">{t('login.subtitle')}</p>
            </div>
          </div>
          <div className="flex gap-1">
            {['en', 'ja', 'vi'].map((lang) => (
              <button
                key={lang}
                type="button"
                onClick={() => {
                  i18n.changeLanguage(lang);
                  localStorage.setItem('kf_lang', lang);
                }}
                className={`px-2 py-1 text-xs rounded font-medium cursor-pointer ${
                  i18n.language === lang ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-600'
                }`}
              >
                {lang.toUpperCase()}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-sm">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t('login.email')}</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700 mb-1">{t('login.password')}</label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
            />
          </div>
          <button
            type="submit"
            disabled={submitting}
            className="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white font-semibold rounded-lg transition-colors disabled:opacity-60 cursor-pointer"
          >
            {submitting ? '...' : t('login.submit')}
          </button>
        </form>

        <div className="pt-4 border-t border-slate-200">
          <p className="text-xs font-medium text-slate-500 mb-2">{t('login.demoTitle')}</p>
          <div className="grid grid-cols-3 gap-2">
            {[
              { label: 'Employee', email: 'dev@kintaiflow.jp' },
              { label: 'Manager', email: 'manager@kintaiflow.jp' },
              { label: 'HR Admin', email: 'hr@kintaiflow.jp' },
            ].map((acc) => (
              <button
                key={acc.email}
                type="button"
                onClick={() => quickFill(acc.email)}
                className="px-2 py-1.5 text-xs font-medium rounded-lg border border-slate-200 hover:border-indigo-400 hover:bg-indigo-50 text-slate-700 cursor-pointer"
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
