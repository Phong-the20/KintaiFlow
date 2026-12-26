import React from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  Clock,
  LayoutDashboard,
  FileText,
  CheckSquare,
  ShieldCheck,
  LogOut,
  Globe,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const Layout: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const changeLang = (lang: string) => {
    i18n.changeLanguage(lang);
    localStorage.setItem('kf_lang', lang);
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm font-medium transition-colors ${
      isActive
        ? 'bg-indigo-600 text-white shadow-sm'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Sidebar */}
      <aside className="w-64 bg-white border-r border-slate-200 flex flex-col">
        <div className="p-5 border-b border-slate-200">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-lg bg-indigo-600 text-white flex items-center justify-center font-bold text-lg">
              勤
            </div>
            <div>
              <h1 className="font-bold text-slate-900 leading-tight">{t('appTitle')}</h1>
              <p className="text-[11px] text-slate-500">勤怠管理システム</p>
            </div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-1">
          <NavLink to="/" end className={navClass}>
            <LayoutDashboard className="w-4 h-4" />
            {t('nav.dashboard')}
          </NavLink>
          <NavLink to="/attendance" className={navClass}>
            <Clock className="w-4 h-4" />
            {t('nav.attendance')}
          </NavLink>
          <NavLink to="/requests" className={navClass}>
            <FileText className="w-4 h-4" />
            {t('nav.requests')}
          </NavLink>
          {(user?.role === 'MANAGER' || user?.role === 'HR_ADMIN') && (
            <NavLink to="/approvals" className={navClass}>
              <CheckSquare className="w-4 h-4" />
              {t('nav.approvals')}
            </NavLink>
          )}
          {user?.role === 'HR_ADMIN' && (
            <NavLink to="/admin" className={navClass}>
              <ShieldCheck className="w-4 h-4" />
              {t('nav.admin')}
            </NavLink>
          )}
        </nav>

        {/* Language Switcher & User Card */}
        <div className="p-4 border-t border-slate-200 space-y-3">
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span className="flex items-center gap-1">
              <Globe className="w-3.5 h-3.5" /> Lang
            </span>
            <div className="flex gap-1">
              {[
                { code: 'en', label: 'EN' },
                { code: 'ja', label: '日本語' },
                { code: 'vi', label: 'VI' },
              ].map((l) => (
                <button
                  key={l.code}
                  onClick={() => changeLang(l.code)}
                  className={`px-2 py-0.5 rounded font-medium cursor-pointer ${
                    i18n.language === l.code
                      ? 'bg-indigo-100 text-indigo-700'
                      : 'hover:bg-slate-100 text-slate-600'
                  }`}
                >
                  {l.label}
                </button>
              ))}
            </div>
          </div>

          {user && (
            <div className="bg-slate-50 rounded-lg p-3 border border-slate-200">
              <div className="text-sm font-semibold text-slate-900 truncate">{user.fullName}</div>
              <div className="text-xs text-slate-500 truncate">
                {user.employeeCode} • {user.departmentName}
              </div>
              <span className="inline-block mt-1.5 text-[10px] font-semibold px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700 border border-indigo-200">
                {user.role}
              </span>
            </div>
          )}

          <button
            onClick={handleLogout}
            className="w-full flex items-center justify-center gap-2 px-3 py-2 text-sm font-medium text-rose-600 hover:bg-rose-50 rounded-lg transition-colors cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            {t('nav.logout')}
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-6 md:p-8 overflow-y-auto">
        <div className="max-w-6xl mx-auto">
          <Outlet />
        </div>
      </main>
    </div>
  );
};
