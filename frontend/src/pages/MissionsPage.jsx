import React, { useEffect, useState } from 'react';
import { Bot, Plus, Swords } from 'lucide-react';
import AppShell from '../components/AppShell';
import EmptyState from '../components/EmptyState';
import MissionCard from '../components/MissionCard';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { enqueueOfflineAction } from '../services/offlineQueue';

export default function MissionsPage({ fixedCategory = null, pageTitle = 'Mission Board' }) {
  const { isOnline, refreshQueueCount } = useOffline();
  const { addToast } = useToast();

  const [missions, setMissions] = useState([]);
  const [categoryFilter, setCategoryFilter] = useState(fixedCategory || '');
  const [statusFilter, setStatusFilter] = useState('');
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
      const params = new URLSearchParams({ size: '50' });
      const effectiveCat = fixedCategory || categoryFilter;
      if (effectiveCat) params.set('category', effectiveCat);
      if (statusFilter) params.set('status', statusFilter);
      const res = await apiClient.get(`/missions?${params.toString()}`);
      setMissions(res.data.data.content || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMissions();
  }, [fixedCategory, categoryFilter, statusFilter]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await apiClient.post('/missions', {
        ...form,
        expectedDurationMinutes: Number(form.expectedDurationMinutes),
      });
      addToast('Mission created with backend-validated XP.', 'success');
      setShowCreate(false);
      setForm({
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
      loadMissions();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleSummonBoss = async () => {
    try {
      await apiClient.post('/ai/chat', { message: 'BOSS BATTLE', learningMode: 'GENERAL_GM' });
      addToast('Boss Battle summoned!', 'success');
      loadMissions();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAction = async (id, action) => {
    try {
      await apiClient.post(`/missions/${id}/${action}`);
      addToast(`Mission ${action}d.`, 'info');
      loadMissions();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleComplete = async (id, body) => {
    if (!isOnline) {
      await enqueueOfflineAction({ type: 'COMPLETE_MISSION', missionId: id, ...body });
      await refreshQueueCount();
      addToast('Offline: mission completion queued safely for server sync.', 'info');
      return;
    }
    const res = await apiClient.post(`/missions/${id}/complete`, body);
    addToast(`Verified +${res.data.data?.xpTransaction?.xpAmount || 0} XP awarded!`, 'success');
    loadMissions();
  };

  return (
    <AppShell title={pageTitle}>
      <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12, marginBottom: 16 }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {!fixedCategory && (
            <select className="select" style={{ width: 'auto' }} value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)}>
              <option value="">All Categories</option>
              <option value="MAIN">Main Missions</option>
              <option value="DAILY">Daily Missions</option>
              <option value="WEEKLY">Weekly Missions</option>
              <option value="MONTHLY">Monthly Missions</option>
              <option value="SIDE_QUEST">Side Quests</option>
              <option value="BOSS_BATTLE">Boss Battles</option>
            </select>
          )}
          <select className="select" style={{ width: 'auto' }} value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">All Statuses</option>
            <option value="AVAILABLE">Available</option>
            <option value="ACTIVE">Active</option>
            <option value="COMPLETED">Completed</option>
            <option value="POSTPONED">Postponed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {fixedCategory === 'BOSS_BATTLE' && (
            <button className="btn btn-arcane" onClick={handleSummonBoss}>
              <Swords size={15} /> Summon Boss Battle
            </button>
          )}
          <button
            className="btn btn-cyan"
            onClick={async () => {
              try {
                await apiClient.post('/ai/generate-missions', { count: 2, saveToBoard: true });
                addToast('AI generated missions saved to board.', 'success');
                loadMissions();
              } catch (err) {
                addToast(extractErrorMessage(err), 'error');
              }
            }}
          >
            <Bot size={15} /> AI Suggest Quests
          </button>
          <button className="btn btn-primary" onClick={() => setShowCreate(true)}>
            <Plus size={15} /> Create Mission
          </button>
        </div>
      </div>

      {loading ? (
        <div className="rpg-card">Loading missions...</div>
      ) : missions.length === 0 ? (
        <EmptyState
          icon={Swords}
          title={`No ${fixedCategory ? fixedCategory.replace('_', ' ').toLowerCase() : ''} missions found`}
          description="Create a real mission or let the AI Game Master generate calibrated quests with verifiable completion evidence."
          action={<button className="btn btn-primary" onClick={() => setShowCreate(true)}>Create Mission</button>}
        />
      ) : (
        <div className="grid-2">
          {missions.map((m) => (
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
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>New Mission</h3>
              <button className="btn btn-sm" onClick={() => setShowCreate(false)}>Close</button>
            </div>
            <form onSubmit={handleCreate}>
              <div className="form-field"><label>Title</label><input className="input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required minLength={3} /></div>
              <div className="grid-2">
                <div className="form-field">
                  <label>Category</label>
                  <select className="select" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                    <option value="MAIN">Main Mission</option>
                    <option value="DAILY">Daily Mission</option>
                    <option value="WEEKLY">Weekly Mission</option>
                    <option value="MONTHLY">Monthly Mission</option>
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
                  <label>Activity Type (sets server XP)</label>
                  <select className="select" value={form.activityCategory} onChange={(e) => setForm({ ...form, activityCategory: e.target.value })}>
                    <option value="STUDY">Focused Study (20 XP)</option>
                    <option value="PROGRAMMING">Programming Challenge (30 XP)</option>
                    <option value="ASSIGNMENT">University Assignment (25 XP)</option>
                    <option value="LAB">Practical Lab (30 XP)</option>
                    <option value="PROJECT">Project Feature/Milestone (40-100 XP)</option>
                    <option value="CYBERSECURITY">Cybersecurity Lab (30 XP)</option>
                    <option value="BOOK_NOTES">Book Notes (20 XP)</option>
                    <option value="PRESENTATION">Technical Presentation (50 XP)</option>
                    <option value="INTERVIEW">Mock Interview (40 XP)</option>
                    <option value="CAREER">Career Milestone (100 XP)</option>
                  </select>
                </div>
                <div className="form-field"><label>Duration (min)</label><input className="input" type="number" min={5} max={600} value={form.expectedDurationMinutes} onChange={(e) => setForm({ ...form, expectedDurationMinutes: e.target.value })} /></div>
              </div>
              <div className="form-field"><label>Description</label><textarea className="textarea" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} required /></div>
              <div className="form-field"><label>Objective</label><input className="input" value={form.objective} onChange={(e) => setForm({ ...form, objective: e.target.value })} required /></div>
              <div className="form-field"><label>Completion Criteria</label><input className="input" value={form.completionCriteria} onChange={(e) => setForm({ ...form, completionCriteria: e.target.value })} required /></div>
              <div className="form-field"><label>Evidence Requirements</label><input className="input" value={form.evidenceRequirements} onChange={(e) => setForm({ ...form, evidenceRequirements: e.target.value })} required /></div>
              <button type="submit" className="btn btn-primary">Create Mission</button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
