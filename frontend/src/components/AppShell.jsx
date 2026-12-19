import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bot, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import AIChatWindow from './AIChatWindow';
import BottomNavigation from './BottomNavigation';
import DesktopSidebar from './DesktopSidebar';
import MobileHeader from './MobileHeader';
import PlayerHUD from './PlayerHUD';
import RewardPopup from './RewardPopup';
import RightStatusPanel from './RightStatusPanel';

const QUICK_COMMANDS = [
  'PROFILE', 'STATS', 'START DAY', 'UPDATE', 'END DAY',
  'MISSIONS', 'SKILLS', 'ACHIEVEMENTS', 'WEEKLY REPORT',
  'MONTHLY REPORT', 'BOSS BATTLE', 'LEVEL UP', 'WEAKNESS',
  'NEXT QUEST', 'RESET VIEW',
];

export default function AppShell({ children, title, hideRightPanel = false }) {
  const { logout } = useAuth();
  const { isOnline, pendingCount, syncMessage, syncNow } = useOffline();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const {
    sidebarCollapsed,
    setSidebarCollapsed,
    aiDockOpen,
    setAiDockOpen,
    rewardPopup,
    setRewardPopup,
    triggerHaptic,
    hudStats,
    hudProfile,
    hudAttributes,
    hudSkillsProgress,
    hudAchievements,
    unreadCount,
    refreshGameHud,
  } = useGameUi();

  const [mobileDrawerOpen, setMobileDrawerOpen] = useState(false);
  const [commandOpen, setCommandOpen] = useState(false);
  const [commandResult, setCommandResult] = useState(null);
  const [runningCmd, setRunningCmd] = useState(false);

  const [dockConvId, setDockConvId] = useState(null);
  const [dockMessages, setDockMessages] = useState([]);
  const [dockMode, setDockMode] = useState('GENERAL_GM');
  const [dockSending, setDockSending] = useState(false);

  const runCommand = async (cmd) => {
    triggerHaptic(14);
    if (cmd === 'RESET VIEW') {
      setMobileDrawerOpen(false);
      setCommandResult({ command: 'RESET VIEW', text: 'UI display state reset cleanly. All MongoDB records remain intact.' });
      addToast('Dashboard view reset cleanly.', 'info');
      return;
    }
    setRunningCmd(true);
    try {
      const res = await apiClient.post('/ai/chat', { message: cmd, learningMode: 'GENERAL_GM' });
      setCommandResult({ command: cmd, text: res.data.data.assistantMessage.content });
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setRunningCmd(false);
    }
  };

  const sendDockMessage = async (msg, regenerate = false) => {
    setDockSending(true);
    try {
      const res = await apiClient.post('/ai/chat', {
        conversationId: dockConvId,
        message: msg,
        learningMode: dockMode,
        regenerate,
        hintsOnly: true,
      });
      setDockConvId(res.data.data.conversation.id);
      setDockMessages(res.data.data.messages || []);
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setDockSending(false);
    }
  };

  return (
    <div className="game-shell">
      <div className="hunter-ambient-particles" aria-hidden="true" />
      <DesktopSidebar
        collapsed={sidebarCollapsed}
        onToggleCollapse={() => setSidebarCollapsed(!sidebarCollapsed)}
        mobileOpen={mobileDrawerOpen}
        onCloseMobile={() => setMobileDrawerOpen(false)}
        stats={hudStats}
        profileView={hudProfile}
        unreadNotifs={unreadCount}
        isOnline={isOnline}
        onLogout={async () => {
          await logout();
          navigate('/login');
        }}
      />

      <div className={`workspace-body ${sidebarCollapsed ? 'sidebar-collapsed' : ''}`}>
        <PlayerHUD
          title={title}
          stats={hudStats}
          dailyCompletedCount={hudStats?.completedMissions || 0}
          dailyTotalCount={(hudStats?.completedMissions || 0) + (hudStats?.pendingMissions || 0)}
          unreadNotifs={unreadCount}
          isOnline={isOnline}
          pendingCount={pendingCount}
          onSyncNow={syncNow}
          onOpenCommands={() => setCommandOpen(true)}
          onToggleAiDock={() => setAiDockOpen(!aiDockOpen)}
        />

        <MobileHeader
          stats={hudStats}
          profileView={hudProfile}
          unreadNotifs={unreadCount}
          onOpenDrawer={() => setMobileDrawerOpen(true)}
        />

        {!isOnline && (
          <div className="alert alert-warning" style={{ margin: '12px 20px 0' }}>
            Offline Mode active — displaying previously cached RPG snapshot. New XP requires server verification.
            {pendingCount > 0 ? ` (${pendingCount} queued completion(s) waiting to sync.)` : ''}
          </div>
        )}
        {syncMessage && (
          <div className="alert alert-success" style={{ margin: '12px 20px 0' }}>
            {syncMessage}
          </div>
        )}

        <div className="three-zone-grid" style={hideRightPanel ? { gridTemplateColumns: 'minmax(0, 1fr)' } : undefined}>
          <main className="center-game-world page-transition">{children}</main>

          {!hideRightPanel && (
            <div className="desktop-only">
              <RightStatusPanel
                attributes={hudAttributes}
                skillsProgress={hudSkillsProgress}
                achievements={hudAchievements}
                stats={hudStats}
              />
            </div>
          )}
        </div>
      </div>

      <BottomNavigation onTap={() => triggerHaptic(10)} />

      {/* Collapsible Site-Wide AI System Dock */}
      {aiDockOpen && (
        <div
          style={{
            position: 'fixed',
            right: 20,
            bottom: 84,
            width: 'min(460px, calc(100vw - 24px))',
            zIndex: 65,
          }}
        >
          <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 6 }}>
            <button className="btn btn-sm btn-arcane" onClick={() => setAiDockOpen(false)}>
              <X size={14} /> Collapse System
            </button>
          </div>
          <AIChatWindow
            compact
            messages={dockMessages}
            learningMode={dockMode}
            onChangeMode={setDockMode}
            sending={dockSending}
            onSendMessage={(txt) => sendDockMessage(txt, false)}
            onRegenerate={(txt) => sendDockMessage(txt, true)}
          />
        </div>
      )}

      {!aiDockOpen && (
        <button
          type="button"
          className="btn btn-arcane desktop-only"
          onClick={() => setAiDockOpen(true)}
          style={{ position: 'fixed', right: 20, bottom: 20, zIndex: 55, borderRadius: 999, padding: '10px 16px' }}
        >
          <Bot size={16} /> THE SYSTEM
        </button>
      )}

      {commandOpen && (
        <div className="modal-backdrop" onClick={() => setCommandOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 680 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>
                Command Console (15 RPG Commands)
              </h3>
              <button className="btn btn-sm" onClick={() => setCommandOpen(false)}>Close</button>
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 7, marginBottom: 14 }}>
              {QUICK_COMMANDS.map((cmd) => (
                <button key={cmd} className="btn btn-sm" disabled={runningCmd} onClick={() => runCommand(cmd)}>
                  {cmd}
                </button>
              ))}
            </div>
            {runningCmd && <div className="alert alert-info">Executing command on backend...</div>}
            {commandResult && (
              <div className="rpg-card" style={{ background: '#08090D', padding: 14 }}>
                <div className="badge badge-gold" style={{ marginBottom: 8 }}>{commandResult.command}</div>
                <pre style={{ margin: 0, whiteSpace: 'pre-wrap', fontFamily: 'var(--font-mono)', fontSize: 12.5 }}>
                  {commandResult.text}
                </pre>
              </div>
            )}
          </div>
        </div>
      )}

      <RewardPopup reward={rewardPopup} onClose={() => setRewardPopup(null)} />
    </div>
  );
}
