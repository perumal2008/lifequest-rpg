import React, { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bot, Dumbbell, Plus, Search, Swords } from 'lucide-react';
import AppShell from '../components/AppShell';
import EmptyState from '../components/EmptyState';
import MissionCard from '../components/MissionCard';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { enqueueOfflineAction } from '../services/offlineQueue';

const CATEGORY_TABS = [
  ['', 'All Quests'],
  ['MAIN', 'Main Quests'],
  ['DAILY', 'Daily Quests'],
  ['WEEKLY', 'Weekly Quests'],
  ['MONTHLY', 'Monthly Quests'],
  ['SIDE_QUEST', 'Side Quests'],
  ['BOSS_BATTLE', 'Boss Battles'],
];

export default function MissionsPage({ fixedCategory = null, pageTitle = 'Quest Board' }) {
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();

  const [missions, setMissions] = useState([]);
  const [categoryFilter, setCategoryFilter] = useState(fixedCategory || '');
  const [statusFilter, setStatusFilter] = useState('');
  const [difficultySort, setDifficultySort] = useState('NONE');
  const [searchQuery, setSearchQuery] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [loading, setLoading] = useState(true);

  const [form, setForm] = useState({
    title: '',
    category: fixedCategory || 'DAILY',
    description: '',
    difficulty: 'MEDIUM',
    objective: '',
    activityCategory: 'STUDY',
    expectedDurationMinutes: 45,
    completionCriteria: '',
    evidenceRequirements: '',
  });

  useEffect(() => {
    setCategoryFilter(fixedCategory || '');
    setForm((f) => ({ ...f, category: fixedCategory || 'DAILY' }));
  }, [fixedCategory]);

  const loadMissions = async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ size: '80' });
      const effectiveCat = fixedCategory || categoryFilter;
      if (effectiveCat) params.set('category', effectiveCat);
      if (statusFilter) params.set('status', statusFilter);
      const res = await apiClient.get(`/missions?${params.toString()}`);
      setMissions(res.data.data.content || []);
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMissions();
  }, [fixedCategory, categoryFilter, statusFilter]);

  const displayedMissions = useMemo(() => {
    const rankOrder = { EASY: 1, MEDIUM: 2, ADAPTIVE: 2, HARD: 3, BOSS: 4 };
    let list = [...missions];
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      list = list.filter((m) => m.title?.toLowerCase().includes(q) || m.objective?.toLowerCase().includes(q));
    }
    if (difficultySort === 'ASC') {
      list.sort((a, b) => (rankOrder[a.difficulty] || 0) - (rankOrder[b.difficulty] || 0));
    } else if (difficultySort === 'DESC') {
      list.sort((a, b) => (rankOrder[b.difficulty] || 0) - (rankOrder[a.difficulty] || 0));
    }
    return list;
  }, [missions, searchQuery, difficultySort]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post('/missions', { ...form, expectedDurationMinutes: Number(form.expectedDurationMinutes) });
      addToast('Quest forged with backend-validated XP.', 'success');
      setShowCreate(false);
      setForm({ title: '', category: fixedCategory || 'DAILY', description: '', difficulty: 'MEDIUM', objective: '', activityCategory: 'STUDY', expectedDurationMinutes: 45, completionCriteria: '', evidenceRequirements: '' });
      loadMissions();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAction = async (id, action) => {
    try {
      await apiClient.post(`/missions/${id}/${action}`);
      addToast(`Quest ${action}d.`, 'info');
      loadMissions();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (id, body) => {
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: id, ...body });
      await refreshQueueCount();
      addToast('Offline: completion queued safely for server verification.', 'info');
      return;
    }
    const res = await apiClient.post(`/missions/${id}/complete`, body);
    const tx = res.data.data?.xpTransaction;
    showReward({
      badge: 'QUEST CLEARED',
      title: res.data.data?.mission?.title || 'Quest Verified',
      subtitle: 'XP recorded in immutable backend ledger.',
      xp: tx?.xpAmount || 0,
      achievements: res.data.data?.newlyUnlockedAchievements || [],
    });
    loadMissions();
  };

  return (
    <AppShell title={pageTitle}>
      {!fixedCategory && (
        <div className="tabs">
          {CATEGORY_TABS.map(([key, label]) => (
            <button key={label} className={`tab-btn ${categoryFilter === key ? 'active' : ''}`} onClick={() => setCategoryFilter(key)}>
              {label}
            </button>
          ))}
          <Link to="/workouts" className="tab-btn" style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <Dumbbell size={13} /> Workout Quests
          </Link>
        </div>
      )}

      {/* Search, Filter & Forge Controls */}
      <div className="rpg-card" style={{ padding: 14 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, justifyContent: 'space-between', alignItems: 'center' }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, flex: '1 1 280px' }}>
            <div style={{ position: 'relative', flex: '1 1 220px', minWidth: 180 }}>
              <Search size={14} style={{ position: 'absolute', left: 10, top: 12, color: 'var(--text-muted)' }} />
              <input className="input" style={{ paddingLeft: 32 }} placeholder="Search quests..." value={searchQuery} onChange={(e) => setSearchQuery(e.target.value)} />
            </div>
            <select className="select" style={{ width: 'auto' }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="AVAILABLE">Available</option>
              <option value="ACTIVE">Active</option>
              <option value="COMPLETED">Completed</option>
              <option value="POSTPONED">Postponed</option>
            </select>
            <select className="select" style={{ width: 'auto' }} value={difficultySort} onChange={(e) => setDifficultySort(e.target.value)}>
              <option value="NONE">Sort: Recent</option>
              <option value="DESC">Difficulty: Hardest First</option>
              <option value="ASC">Difficulty: Easiest First</option>
            </select>
          </div>

          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {fixedCategory === 'BOSS_BATTLE' && (
              <button
                className="btn btn-danger btn-sm"
                onClick={async () => {
                  await apiClient.post('/ai/chat', { message: 'BOSS BATTLE', learningMode: 'GENERAL_GM' });
                  addToast('Boss Battle summoned!', 'success');
                  loadMissions();
                }}
              >
                <Swords size={14} /> Summon Boss
              </button>
            )}
            <button
              className="btn btn-cyan btn-sm"
              onClick={async () => {
                try {
                  await apiClient.post('/ai/generate-missions', { count: 2, saveToBoard: true });
                  addToast('THE SYSTEM added 2 quests to your board.', 'success');
                  loadMissions();
                } catch (err) {
                  addToast(extractErrorMessage(err), 'error');
                }
              }}
            >
              <Bot size={14} /> AI Quests
            </button>
            <button className="btn btn-primary btn-sm" onClick={() => setShowCreate(true)}>
              <Plus size={14} /> New Quest
            </button>
          </div>
        </div>
      </div>

      {loading ? (
        <div className="rpg-card">Loading quest entries...</div>
      ) : displayedMissions.length === 0 ? (
        <EmptyState
          icon={Swords}
          title="No matching quests"
          description="Create a genuine mission or ask LIFEQUEST AI to calibrate quests from your profile."
          action={<button className="btn btn-primary" onClick={() => setShowCreate(true)}>Create Quest</button>}
        />
      ) : (
        <div className="grid-2">
          {displayedMissions.map((m) => (
            <MissionCard
              key={m.id}
              mission={m}
              onActivate={(id) => handleAction(id, 'activate')}
              onPostpone={(id) => handleAction(id, 'postpone')}
              onCancel={(id) => handleAction(id, 'cancel')}
              onComplete={handleComplete}
            />
          ))}
        </div>
      )}

      {showCreate && (
        <div className="modal-backdrop" onClick={() => setShowCreate(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>Forge New Quest</h3>
              <button className="btn btn-sm" onClick={() => setShowCreate(false)}>Close</button>
            </div>
            <form onSubmit={handleCreate}>
              <div className="form-field"><label>Quest Title</label><input className="input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required minLength={3} /></div>
              <div className="grid-2">
                <div className="form-field">
                  <label>Category</label>
                  <select className="select" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                    <option value="MAIN">Main Quest</option>
                    <option value="DAILY">Daily Quest</option>
                    <option value="WEEKLY">Weekly Quest</option>
                    <option value="MONTHLY">Monthly Quest</option>
                    <option value="SIDE_QUEST">Side Quest</option>
                    <option value="BOSS_BATTLE">Boss Battle</option>
                  </select>
                </div>
                <div className="form-field">
                  <label>Difficulty</label>
                  <select className="select" value={form.difficulty} onChange={(e) => setForm({ ...form, difficulty: e.target.value })}>
                    <option value="EASY">Easy</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="HARD">Hard</option>
                    <option value="BOSS">Boss</option>
                  </select>
                </div>
              </div>
              <div className="grid-2">
                <div className="form-field">
                  <label>Activity Type (Server XP)</label>
                  <select className="select" value={form.activityCategory} onChange={(e) => setForm({ ...form, activityCategory: e.target.value })}>
                    <option value="STUDY">Focused Study (20 XP)</option>
                    <option value="PROGRAMMING">Programming Challenge (30 XP)</option>
                    <option value="ASSIGNMENT">University Assignment (25 XP)</option>
                    <option value="LAB">Practical Lab (30 XP)</option>
                    <option value="PROJECT">Project Milestone (40-100 XP)</option>
                    <option value="CYBERSECURITY">Cybersecurity Lab (30 XP)</option>
                    <option value="BOOK_NOTES">Book Notes (20 XP)</option>
                    <option value="PRESENTATION">Presentation (50 XP)</option>
                    <option value="INTERVIEW">Mock Interview (40 XP)</option>
                    <option value="CAREER">Career Milestone (100 XP)</option>
                  </select>
                </div>
                <div className="form-field"><label>Est. Minutes</label><input className="input" type="number" min={5} max={600} value={form.expectedDurationMinutes} onChange={(e) => setForm({ ...form, expectedDurationMinutes: e.target.value })} /></div>
              </div>
              <div className="form-field"><label>Description</label><textarea className="textarea" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} required /></div>
              <div className="form-field"><label>Objective</label><input className="input" value={form.objective} onChange={(e) => setForm({ ...form, objective: e.target.value })} required /></div>
              <div className="form-field"><label>Completion Criteria</label><input className="input" value={form.completionCriteria} onChange={(e) => setForm({ ...form, completionCriteria: e.target.value })} required /></div>
              <div className="form-field"><label>Evidence Requirements</label><input className="input" value={form.evidenceRequirements} onChange={(e) => setForm({ ...form, evidenceRequirements: e.target.value })} required /></div>
              <button type="submit" className="btn btn-primary">Create Quest</button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
