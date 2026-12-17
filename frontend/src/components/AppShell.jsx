import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  Activity,
  Award,
  BarChart3,
  Bell,
  Bot,
  Briefcase,
  Compass,
  Dumbbell,
  Flame,
  GitBranch,
  GraduationCap,
  LayoutDashboard,
  Lock,
  LogOut,
  Menu,
  RefreshCw,
  Settings,
  Shield,
  Sliders,
  Sparkles,
  Swords,
  Target,
  Terminal,
  User,
  WifiOff,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { storage } from '../services/storage';

const QUICK_COMMANDS = [
  'PROFILE', 'STATS', 'START DAY', 'UPDATE', 'END DAY',
  'MISSIONS', 'SKILLS', 'ACHIEVEMENTS', 'WEEKLY REPORT',
  'MONTHLY REPORT', 'BOSS BATTLE', 'LEVEL UP', 'WEAKNESS',
  'NEXT QUEST', 'RESET VIEW',
];

export default function AppShell({ children, title }) {
  const { session, logout } = useAuth();
  const { isOnline, pendingCount, syncMessage, syncNow } = useOffline();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const [mobileDrawerOpen, setMobileDrawerOpen] = useState(false);
  const [commandOpen, setCommandOpen] = useState(false);
  const [commandResult, setCommandResult] = useState(null);
  const [runningCmd, setRunningCmd] = useState(false);
  const [statsHeader, setStatsHeader] = useState(null);
  const [unreadNotifs, setUnreadNotifs] = useState(0);

  const loadHeader = async () => {
    try {
      const [sRes, nRes] = await Promise.all([
        apiClient.get('/player/stats'),
        apiClient.get('/notifications'),
      ]);
      setStatsHeader(sRes.data.data);
      setUnreadNotifs(nRes.data.data.unreadCount || 0);
      await storage.setJson('cached_header_stats', sRes.data.data);
    } catch {
      const cached = await storage.getJson('cached_header_stats', null);
      if (cached) setStatsHeader(cached);
    }
  };

  useEffect(() => {
    loadHeader();
  }, []);

  const runCommand = async (cmd) => {
    if (cmd === 'RESET VIEW') {
      setMobileDrawerOpen(false);
      setCommandResult({ command: 'RESET VIEW', text: 'UI display state reset cleanly. No database records were modified.' });
      addToast('Dashboard view reset cleanly', 'info');
      return;
    }
    setRunningCmd(true);
    try {
      const res = await apiClient.post('/ai/chat', { message: cmd, learningMode: 'GENERAL_GM' });
      const msg = res.data.data.assistantMessage;
      setCommandResult({ command: cmd, text: msg.content });
      loadHeader();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setRunningCmd(false);
    }
  };

  const navGroups = [
    {
      label: 'Command Center',
      items: [
        { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
        { to: '/profile', label: 'Player Profile', icon: User },
        { to: '/attributes', label: '18 Attributes', icon: Sliders },
        { to: '/analytics', label: 'Analytics & Reports', icon: BarChart3 },
      ],
    },
    {
      label: 'Quests & Progression',
      items: [
        { to: '/missions', label: 'Mission Board', icon: Target },
        { to: '/missions/daily', label: 'Daily Quests', icon: Flame },
        { to: '/missions/weekly', label: 'Weekly Quests', icon: Activity },
        { to: '/missions/monthly', label: 'Monthly Quests', icon: Compass },
        { to: '/missions/boss', label: 'Boss Battles', icon: Swords },
        { to: '/skills', label: 'Skill Trees (10)', icon: GitBranch },
        { to: '/achievements', label: 'Achievements', icon: Award },
        { to: '/workouts', label: 'Fitness & Workouts', icon: Dumbbell },
      ],
    },
    {
      label: 'AI & Growth',
      items: [
        { to: '/ai', label: 'AI Game Master', icon: Bot },
        { to: '/ai/modes', label: 'AI Learning Modes', icon: GraduationCap },
        { to: '/career', label: 'Career Forge', icon: Briefcase },
      ],
    },
    {
      label: 'System',
      items: [
        { to: '/notifications', label: `Notifications (${unreadNotifs})`, icon: Bell },
        { to: '/settings', label: 'Settings', icon: Settings },
        { to: '/privacy', label: 'Privacy & Export', icon: Lock },
      ],
    },
  ];

  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileDrawerOpen ? 'mobile-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-crest">
            <Shield size={20} />
          </div>
          <div style={{ flex: 1 }}>
            <div className="rpg-title" style={{ fontSize: 15, color: 'var(--gold-400)' }}>
              LIFEQUEST
            </div>
            <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Real-Life RPG System</div>
          </div>
          <button
            className="btn btn-sm mobile-only"
            onClick={() => setMobileDrawerOpen(false)}
            aria-label="Close navigation"
          >
            <X size={16} />
          </button>
        </div>

        {statsHeader && (
          <div className="rpg-card" style={{ padding: 12, marginBottom: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 6 }}>
              <span className="badge badge-gold">Lv {statsHeader.level} · {statsHeader.rank}</span>
              <span className="mono" style={{ color: 'var(--gold-400)' }}>{statsHeader.totalXp} XP</span>
            </div>
            <div className="xp-bar-track">
              <div className="xp-bar-fill" style={{ width: `${statsHeader.levelProgressPercentage || 0}%` }} />
            </div>
            <div style={{ fontSize: 11, color: 'var(--text-muted)', marginTop: 6 }}>
              {statsHeader.currentLevelXp} / {statsHeader.xpForNextLevel} XP · Streak {statsHeader.currentStreak}d
            </div>
          </div>
        )}

        {navGroups.map((group) => (
          <div key={group.label}>
            <div className="sidebar-section-label">{group.label}</div>
            {group.items.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/missions' || item.to === '/ai'}
                  onClick={() => setMobileDrawerOpen(false)}
                  className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
                >
                  <Icon size={16} />
                  <span>{item.label}</span>
                </NavLink>
              );
            })}
          </div>
        ))}

        <div style={{ marginTop: 'auto', paddingTop: 14, borderTop: '1px solid var(--border-subtle)' }}>
          <button
            className="btn btn-danger"
            style={{ width: '100%' }}
            onClick={async () => {
              await logout();
              navigate('/login');
            }}
          >
            <LogOut size={15} /> Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <button
              className="btn btn-sm mobile-only"
              onClick={() => setMobileDrawerOpen(true)}
              aria-label="Open menu"
            >
              <Menu size={18} />
            </button>
            <div>
              <h1 style={{ fontSize: 18 }} className="rpg-title">{title || 'LIFEQUEST RPG'}</h1>
              <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                {session?.playerName || 'Player'} {statsHeader?.primaryClassDisplay ? `· ${statsHeader.primaryClassDisplay}` : ''}
              </div>
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            {!isOnline && (
              <span className="badge badge-crimson">
                <WifiOff size={12} /> Offline Snapshot
              </span>
            )}
            {pendingCount > 0 && (
              <button className="btn btn-sm btn-cyan" onClick={syncNow}>
                <RefreshCw size={13} /> Sync ({pendingCount})
              </button>
            )}
            <button className="btn btn-sm btn-arcane" onClick={() => setCommandOpen(true)}>
              <Terminal size={14} /> <span className="desktop-only">Commands</span>
            </button>
            <NavLink to="/notifications" className="btn btn-sm" aria-label="Notifications">
              <Bell size={15} />
              {unreadNotifs > 0 && <span className="badge badge-gold">{unreadNotifs}</span>}
            </NavLink>
          </div>
        </header>

        {!isOnline && (
          <div className="alert alert-warning" style={{ margin: '12px 24px 0' }}>
            Offline Mode active — displaying previously cached data. New XP awards require backend server verification.
            {pendingCount > 0 ? ` (${pendingCount} queued completion(s) waiting for connection.)` : ''}
          </div>
        )}
        {syncMessage && (
          <div className="alert alert-success" style={{ margin: '12px 24px 0' }}>
            {syncMessage}
          </div>
        )}

        <main className="page-content">{children}</main>
      </div>

      <nav className="bottom-nav" aria-label="Mobile navigation">
        <NavLink to="/dashboard" className={({ isActive }) => `bottom-nav-item ${isActive ? 'active' : ''}`}>
          <LayoutDashboard size={18} />
          <span>Home</span>
        </NavLink>
        <NavLink to="/missions" className={({ isActive }) => `bottom-nav-item ${isActive ? 'active' : ''}`}>
          <Target size={18} />
          <span>Missions</span>
        </NavLink>
        <NavLink to="/ai" className={({ isActive }) => `bottom-nav-item ${isActive ? 'active' : ''}`}>
          <Sparkles size={18} />
          <span>AI GM</span>
        </NavLink>
        <NavLink to="/skills" className={({ isActive }) => `bottom-nav-item ${isActive ? 'active' : ''}`}>
          <GitBranch size={18} />
          <span>Skills</span>
        </NavLink>
        <button className="bottom-nav-item" onClick={() => setMobileDrawerOpen(true)}>
          <Menu size={18} />
          <span>More</span>
        </button>
      </nav>

      {commandOpen && (
        <div className="modal-backdrop" onClick={() => setCommandOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 680 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>
                Command Console (15 RPG Commands)
              </h3>
              <button className="btn btn-sm" onClick={() => setCommandOpen(false)}>Close</button>
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginBottom: 16 }}>
              {QUICK_COMMANDS.map((cmd) => (
                <button
                  key={cmd}
                  className="btn btn-sm"
                  disabled={runningCmd}
                  onClick={() => runCommand(cmd)}
                >
                  {cmd}
                </button>
              ))}
            </div>
            {runningCmd && <div className="alert alert-info">Executing command on backend...</div>}
            {commandResult && (
              <div className="rpg-card" style={{ background: '#090d14', padding: 14 }}>
                <div className="badge badge-gold" style={{ marginBottom: 8 }}>{commandResult.command}</div>
                <pre style={{ margin: 0, whiteSpace: 'pre-wrap', fontFamily: 'var(--font-mono)', fontSize: 12.5 }}>
                  {commandResult.text}
                </pre>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
