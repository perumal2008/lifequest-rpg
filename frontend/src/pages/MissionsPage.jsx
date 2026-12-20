import React, { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, Dumbbell, RefreshCw, Save, Search, Swords } from 'lucide-react';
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
  const [loading, setLoading] = useState(true);
  const [skillData, setSkillData] = useState([]);
  const [preferences, setPreferences] = useState({ configured: false, selectedSkillTrees: [], availableSkillTrees: [] });
  const [selectedSkillTrees, setSelectedSkillTrees] = useState([]);
  const [savingPreferences, setSavingPreferences] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [completedMissions, setCompletedMissions] = useState([]);

  useEffect(() => {
    setCategoryFilter(fixedCategory || '');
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

  const loadPreferences = async () => {
    try {
      const [preferenceRes, skillsRes, historyRes] = await Promise.all([
        apiClient.get('/missions/preferences'),
        apiClient.get('/skills'),
        apiClient.get('/missions?status=COMPLETED&size=80'),
      ]);
      const preferenceData = preferenceRes.data.data || {};
      setPreferences(preferenceData);
      setSelectedSkillTrees(preferenceData.selectedSkillTrees || []);
      setSkillData(skillsRes.data.data || []);
      setCompletedMissions(historyRes.data.data.content || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => {
    loadMissions();
  }, [fixedCategory, categoryFilter, statusFilter]);

  useEffect(() => {
    loadPreferences();
  }, []);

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

  const treeNames = useMemo(() => {
    const names = {};
    skillData.forEach((skill) => {
      if (skill.treeCategory) names[skill.treeCategory] = skill.treeDisplayName;
    });
    return names;
  }, [skillData]);

  const groupedMissions = useMemo(() => {
    const groups = {};
    displayedMissions.forEach((mission) => {
      const key = mission.skillTreeCategory || 'OTHER';
      if (!groups[key]) groups[key] = [];
      groups[key].push(mission);
    });
    return groups;
  }, [displayedMissions]);

  const toggleSkillTree = (tree) => {
    setSelectedSkillTrees((current) => (
      current.includes(tree) ? current.filter((item) => item !== tree) : [...current, tree]
    ));
  };

  const savePreferences = async () => {
    setSavingPreferences(true);
    try {
      await apiClient.put('/missions/preferences', { selectedSkillTrees });
      setPreferences((current) => ({ ...current, configured: true, selectedSkillTrees }));
      if (selectedSkillTrees.length > 0) {
        await apiClient.post('/missions/generate-selected');
        await Promise.all([loadMissions(), loadPreferences()]);
        addToast('Training categories saved and skill-linked quests generated.', 'success');
      } else {
        await loadMissions();
        addToast('Training categories cleared. No active quests will be assigned.', 'success');
      }
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSavingPreferences(false);
    }
  };

  const generateSelectedQuests = async () => {
    setGenerating(true);
    try {
      await apiClient.post('/missions/generate-selected');
      addToast('Skill-linked quests generated for your saved categories.', 'success');
      await Promise.all([loadMissions(), loadPreferences()]);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setGenerating(false);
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
    loadPreferences();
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

      <div className="rpg-card arcane-frame" style={{ padding: 14 }}>
        <div className="card-header" style={{ marginBottom: 10 }}>
          <div>
            <h3 className="rpg-title" style={{ fontSize: 16, margin: 0, color: 'var(--purple-light)' }}>
              Training Category Selection
            </h3>
            <p style={{ fontSize: 12, color: 'var(--text-muted)', margin: '5px 0 0' }}>
              Select existing LIFEQUEST Skill Trees. Quests are generated only from these saved categories.
            </p>
          </div>
          {preferences.configured && (
            <span className="badge badge-emerald"><Check size={12} /> SELECTION SAVED</span>
          )}
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {(preferences.availableSkillTrees || []).map((tree) => {
            const selected = selectedSkillTrees.includes(tree);
            return (
              <button
                key={tree}
                type="button"
                className={`btn btn-sm ${selected ? 'btn-primary' : ''}`}
                onClick={() => toggleSkillTree(tree)}
                aria-pressed={selected}
              >
                {selected && <Check size={12} />}
                {treeNames[tree] || tree.replaceAll('_', ' ')}
              </button>
            );
          })}
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
          <button type="button" className="btn btn-cyan" onClick={savePreferences} disabled={savingPreferences}>
            <Save size={14} /> {savingPreferences ? 'Saving...' : 'Save Selection'}
          </button>
          <button type="button" className="btn" onClick={generateSelectedQuests} disabled={generating}>
            <RefreshCw size={14} /> {generating ? 'Generating...' : 'Generate Selected Quests'}
          </button>
        </div>
      </div>

      {/* Search and display controls */}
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

          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }} />
        </div>
      </div>

      {loading ? (
        <div className="rpg-card">Loading quest entries...</div>
      ) : displayedMissions.length === 0 ? (
        <EmptyState
          icon={Swords}
          title={preferences.configured ? 'No active quests for these selections' : 'Choose your training categories'}
          description={preferences.configured
            ? 'Generate quests from your existing Skill Trees or review completed quest history below.'
            : 'Save one or more existing Skill Trees before generating quests.'}
          action={preferences.configured
            ? <button className="btn btn-primary" onClick={generateSelectedQuests} disabled={generating}>Generate Quests</button>
            : null}
        />
      ) : (
        <div style={{ display: 'grid', gap: 14 }}>
          {Object.entries(groupedMissions).map(([tree, missions]) => (
            <section key={tree} className="rpg-card blue-frame" style={{ padding: 12 }}>
              <h3 className="rpg-title" style={{ fontSize: 15, margin: '0 0 10px', color: 'var(--cyan-light)' }}>
                {treeNames[tree] || tree.replaceAll('_', ' ')}
              </h3>
              <div className="grid-2">
                {missions.map((m) => (
                  <MissionCard
                    key={m.id}
                    mission={m}
                    onActivate={(id) => handleAction(id, 'activate')}
                    onPostpone={(id) => handleAction(id, 'postpone')}
                    onCancel={(id) => handleAction(id, 'cancel')}
                    onResume={(id) => handleAction(id, 'resume')}
                    onComplete={handleComplete}
                  />
                ))}
              </div>
            </section>
          ))}
        </div>
      )}

      <section className="rpg-card" style={{ padding: 14 }}>
        <div className="card-header" style={{ marginBottom: 10 }}>
          <h3 className="rpg-title" style={{ fontSize: 16, margin: 0, color: 'var(--gold-bright)' }}>
            Completed Quest History
          </h3>
          <span className="badge badge-emerald">{completedMissions.length} completed</span>
        </div>
        {completedMissions.length === 0 ? (
          <p style={{ fontSize: 12, color: 'var(--text-muted)', margin: 0 }}>
            Completed and XP-verified quests will appear here.
          </p>
        ) : (
          <div className="grid-2">
            {completedMissions.slice(0, 20).map((mission) => (
              <MissionCard
                key={mission.id}
                mission={mission}
                onComplete={null}
                onActivate={null}
                onPostpone={null}
                onCancel={null}
                onResume={null}
              />
            ))}
          </div>
        )}
      </section>
    </AppShell>
  );
}
