import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Award,
  CheckCircle2,
  Flame,
  History,
  Shield,
  Skull,
  Sparkles,
  Swords,
  Target,
  Trophy,
} from 'lucide-react';
import AppShell from '../components/AppShell';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import '../styles/BossRaidsPage.css';

const CATEGORY_TABS = [
  ['ALL', 'All Bosses'],
  ['ACADEMIC', 'Academic'],
  ['PROGRAMMING', 'Programming'],
  ['CYBERSECURITY', 'Cybersecurity'],
  ['FITNESS', 'Fitness'],
  ['GOV_EXAM', 'Govt Exam'],
];

const CATEGORY_LABELS = {
  ACADEMIC: 'Academic Boss',
  PROGRAMMING: 'Programming Boss',
  CYBERSECURITY: 'Cybersecurity Boss',
  FITNESS: 'Fitness Boss',
  GOV_EXAM: 'Govt Exam Boss',
};

export default function BossRaidsPage() {
  const { addToast } = useToast();
  const { setHudStats, refreshGameHud, showReward } = useGameUi();

  const [tab, setTab] = useState('DAILY');
  const [category, setCategory] = useState('ALL');
  const [data, setData] = useState(null);
  const [selectedId, setSelectedId] = useState(null);
  const [historyPage, setHistoryPage] = useState({ content: [], number: 0, totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  // Evidence strike modal
  const [strikeModal, setStrikeModal] = useState(null);
  const [evidenceText, setEvidenceText] = useState('');

  // Damage FX state
  const [hitFx, setHitFx] = useState(null); // { raidId, damage }

  const loadRaids = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await apiClient.get('/boss-raids');
      const payload = res.data?.data || {};
      setData(payload);
      if (payload.stats) setHudStats(payload.stats);

      const list = tab === 'WEEKLY' ? (payload.weeklyRaids || []) : (payload.dailyRaids || []);
      const defaultPick =
        (payload.activeRaids && payload.activeRaids[0])
        || list[0]
        || (payload.raids && payload.raids[0])
        || null;
      setSelectedId((prev) => {
        const all = payload.raids || [];
        return prev && all.some((r) => r.id === prev) ? prev : (defaultPick?.id || null);
      });
    } catch (err) {
      const msg = extractErrorMessage(err);
      setError(msg);
      addToast(msg, 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast, setHudStats, tab]);

  const loadHistory = useCallback(async (page = 0) => {
    setHistoryLoading(true);
    try {
      const res = await apiClient.get(`/boss-raids/history?page=${page}&size=10`);
      const pg = res.data?.data || {};
      setHistoryPage({
        content: Array.isArray(pg.content) ? pg.content : [],
        number: pg.number || 0,
        totalPages: pg.totalPages || 0,
        totalElements: pg.totalElements || 0,
      });
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setHistoryLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadRaids();
    const onRetry = () => loadRaids();
    window.addEventListener('lifequest:retry-connection', onRetry);
    return () => window.removeEventListener('lifequest:retry-connection', onRetry);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (tab === 'HISTORY') loadHistory(0);
  }, [tab, loadHistory]);

  const visibleRaids = useMemo(() => {
    if (!data) return [];
    const pool = tab === 'WEEKLY' ? (data.weeklyRaids || []) : (data.dailyRaids || []);
    return category === 'ALL' ? pool : pool.filter((r) => r.category === category);
  }, [category, data, tab]);

  const selectedRaid = useMemo(() => {
    if (!data?.raids) return null;
    return data.raids.find((r) => r.id === selectedId) || visibleRaids[0] || null;
  }, [data, selectedId, visibleRaids]);

  const replaceRaidInState = (updated) => {
    setData((prev) => {
      if (!prev) return prev;
      const swap = (arr = []) => arr.map((r) => (r.id === updated.id ? updated : r));
      const nextRaids = swap(prev.raids);
      return {
        ...prev,
        raids: nextRaids,
        dailyRaids: swap(prev.dailyRaids),
        weeklyRaids: swap(prev.weeklyRaids),
        activeRaids: nextRaids.filter((r) => r.status === 'ACTIVE'),
      };
    });
  };

  const handleAccept = async (raid) => {
    setBusyId(raid.id);
    try {
      const res = await apiClient.post(`/boss-raids/${raid.id}/accept`);
      const updated = res.data?.data;
      if (updated) {
        replaceRaidInState(updated);
        setSelectedId(updated.id);
      }
      addToast(`Accepted ${raid.bossName}! Complete verified objectives to deal damage (0 XP until defeated).`, 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const handleStrikeSubmit = async (e) => {
    e.preventDefault();
    if (!strikeModal) return;
    if (evidenceText.trim().length < 8) {
      addToast('Enter at least 8 characters describing your completed real-world proof.', 'warning');
      return;
    }
    const { raid, objective } = strikeModal;
    setBusyId(`${raid.id}:${objective.key}`);
    try {
      const res = await apiClient.post(
        `/boss-raids/${raid.id}/objectives/${encodeURIComponent(objective.key)}/complete`,
        { evidence: evidenceText.trim() }
      );
      const payload = res.data?.data || {};
      const updated = payload.raid;
      if (updated) replaceRaidInState(updated);
      if (payload.stats) setHudStats(payload.stats);

      setHitFx({ raidId: raid.id, damage: payload.damageDealt || objective.damage });
      setTimeout(() => setHitFx(null), 1200);
      setStrikeModal(null);
      setEvidenceText('');

      if (payload.bossDefeated) {
        showReward({
          title: `BOSS DEFEATED — ${raid.bossName}!`,
          xp: payload.xpAwarded,
          levelUp: Boolean(payload.levelUp),
          newLevel: payload.stats?.level,
          subtitle: `${raid.rewardTitle} · Verified XP added to ledger`,
        });
        refreshGameHud();
        loadRaids();
      } else {
        addToast(`Critical hit! -${payload.damageDealt} HP dealt to ${raid.bossName}.`, 'success');
      }
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusyId(null);
    }
  };

  const summary = data?.summary || {};
  const hpPct = selectedRaid && selectedRaid.maxHp > 0
    ? Math.max(0, Math.min(100, Math.round((selectedRaid.currentHp / selectedRaid.maxHp) * 100)))
    : 0;
  const isHit = Boolean(hitFx && selectedRaid && hitFx.raidId === selectedRaid.id);

  return (
    <AppShell title="Boss Raids Arena">
      <div style={{ display: 'grid', gap: 16 }}>
        {/* Header Summary HUD */}
        <div className="rpg-card arcane-frame">
          <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, alignItems: 'center' }}>
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-accent-purple)', fontSize: 12, fontWeight: 700, letterSpacing: '0.08em' }}>
                <Skull size={15} /> HUNTER RAID CHAMBER · {summary.currentRank || 'E-Rank'} (LV {summary.playerLevel || 1})
              </div>
              <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--text-primary)', margin: '4px 0' }}>
                BOSS RAIDS
              </h2>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                Verified real-world objectives reduce boss HP. Zero XP for viewing or accepting — rest days are never penalized.
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <span className="badge badge-cyan">Active: {summary.activeCount ?? 0}</span>
              <span className="badge badge-emerald">Defeated: {summary.totalDefeated ?? 0}</span>
              <span className="badge badge-gold">Daily Cycle: {summary.dailyCycle || 'IST'}</span>
              <span className="badge badge-arcane">Weekly: {summary.weeklyCycle || 'ISO'}</span>
            </div>
          </div>
        </div>

        {/* Cadence Tabs */}
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center' }}>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button type="button" className={`btn btn-sm ${tab === 'DAILY' ? 'btn-cyan' : ''}`} onClick={() => setTab('DAILY')}>
              <Flame size={14} /> Daily Raids ({data?.dailyRaids?.length ?? 5})
            </button>
            <button type="button" className={`btn btn-sm ${tab === 'WEEKLY' ? 'btn-arcane' : ''}`} onClick={() => setTab('WEEKLY')}>
              <Swords size={14} /> Weekly Raids ({data?.weeklyRaids?.length ?? 5})
            </button>
            <button type="button" className={`btn btn-sm ${tab === 'HISTORY' ? 'btn-primary' : ''}`} onClick={() => setTab('HISTORY')}>
              <History size={14} /> Raid History ({summary.totalDefeated ?? 0})
            </button>
          </div>
          {tab !== 'HISTORY' && (
            <button type="button" className="btn btn-sm" onClick={loadRaids}>Refresh</button>
          )}
        </div>

        {error && (
          <ConnectionError
            message={error}
            onRetry={loadRaids}
            retrying={loading}
          />
        )}

        {loading && !data && (
          <PageLoading
            title="Summoning Raid Chamber…"
            subtitle="Fetching active Boss Raids, HP status, and objective targets."
            cards={3}
            compact
          />
        )}

        {/* Active / Selected Boss Chamber */}
        {tab !== 'HISTORY' && selectedRaid && (
          <div className={`boss-raid-hero ${isHit ? 'hit-shake' : ''}`} style={{ padding: 18 }}>
            <div className="boss-hero-split" style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 1.05fr) minmax(0, 1.25fr)', gap: 18, alignItems: 'start' }}>
              <div>
                <div className={`boss-raid-art-wrap ${isHit ? 'flash' : ''}`}>
                  <img
                    src={selectedRaid.artUrl}
                    alt={selectedRaid.bossName}
                    loading="eager"
                  />
                  {isHit && (
                    <div className="boss-damage-float">-{hitFx.damage} HP</div>
                  )}
                  <div style={{
                    position: 'absolute',
                    inset: 'auto 0 0 0',
                    padding: '28px 14px 12px',
                    background: 'linear-gradient(180deg, transparent, rgba(3, 8, 22, 0.94))',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'flex-end',
                    gap: 8,
                  }}>
                    <div>
                      <div style={{ fontSize: 11, fontWeight: 700, color: '#67E8F9', letterSpacing: '0.08em' }}>
                        {CATEGORY_LABELS[selectedRaid.category] || selectedRaid.category} · {selectedRaid.cadence}
                      </div>
                      <div className="rpg-title" style={{ fontSize: 20, color: '#FFFFFF' }}>{selectedRaid.bossName}</div>
                    </div>
                    <span className="badge badge-crimson">{selectedRaid.rankLabel}</span>
                  </div>
                </div>

                {/* Boss Health Bar */}
                <div style={{ marginTop: 12 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, marginBottom: 5 }}>
                    <strong style={{ color: selectedRaid.status === 'DEFEATED' ? 'var(--emerald)' : 'var(--red)' }}>
                      {selectedRaid.status === 'DEFEATED' ? 'DEFEATED' : 'BOSS HP'}
                    </strong>
                    <span className="mono" style={{ color: 'var(--text-primary)', fontWeight: 700 }}>
                      {selectedRaid.currentHp} / {selectedRaid.maxHp} HP ({hpPct}%)
                    </span>
                  </div>
                  <div className="boss-hp-track">
                    <div
                      className={`boss-hp-fill ${selectedRaid.status === 'DEFEATED' ? 'defeated' : ''}`}
                      style={{ width: `${hpPct}%` }}
                    />
                  </div>
                </div>

                {/* Reward Preview */}
                <div style={{
                  marginTop: 12,
                  padding: '10px 12px',
                  borderRadius: 10,
                  background: 'var(--glass-secondary)',
                  border: '1px solid var(--border-strong)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 8,
                }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12.5 }}>
                    <Trophy size={16} color="var(--gold)" />
                    <div>
                      <div style={{ color: 'var(--gold-bright)', fontWeight: 700 }}>Reward Preview</div>
                      <div style={{ color: 'var(--text-secondary)' }}>+{selectedRaid.rewardXp} Verified XP · {selectedRaid.rewardTitle}</div>
                    </div>
                  </div>
                  <span className={`badge ${selectedRaid.status === 'DEFEATED' ? 'badge-emerald' : selectedRaid.status === 'ACTIVE' ? 'badge-cyan' : 'badge-gold'}`}>
                    {selectedRaid.status}
                  </span>
                </div>
              </div>

              {/* Objectives & Action Panel */}
              <div style={{ display: 'grid', gap: 12 }}>
                <div>
                  <h3 className="rpg-title" style={{ fontSize: 19, color: 'var(--text-primary)', margin: 0 }}>{selectedRaid.title}</h3>
                  <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '6px 0 0' }}>{selectedRaid.description}</p>
                </div>

                {selectedRaid.status === 'AVAILABLE' && (
                  <button
                    type="button"
                    className="btn btn-cyan"
                    disabled={busyId === selectedRaid.id}
                    onClick={() => handleAccept(selectedRaid)}
                    style={{ width: 'fit-content' }}
                  >
                    <Swords size={16} /> Accept Raid Challenge (0 XP to start)
                  </button>
                )}

                <div style={{ display: 'grid', gap: 9 }}>
                  <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--text-accent-cyan)', letterSpacing: '0.06em', display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Target size={14} /> VERIFIED RAID OBJECTIVES
                  </div>
                  {(selectedRaid.objectives || []).map((obj) => (
                    <div
                      key={obj.key}
                      style={{
                        padding: '11px 12px',
                        borderRadius: 10,
                        background: obj.completed ? 'rgba(16, 185, 129, 0.14)' : 'var(--glass-secondary)',
                        border: obj.completed ? '1px solid var(--emerald)' : '1px solid var(--glass-border)',
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        gap: 10,
                        flexWrap: 'wrap',
                      }}
                    >
                      <div style={{ flex: 1, minWidth: 190 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 700, fontSize: 13.5, color: obj.completed ? 'var(--emerald)' : 'var(--text-primary)' }}>
                          {obj.completed ? <CheckCircle2 size={15} color="var(--emerald)" /> : <Shield size={14} color="var(--text-accent-cyan)" />}
                          {obj.title}
                        </div>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 3 }}>{obj.description}</div>
                        {obj.completed && obj.evidence && (
                          <div style={{ fontSize: 11, color: 'var(--emerald)', marginTop: 4 }}>Proof: {obj.evidence}</div>
                        )}
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <span className="badge badge-crimson">-{obj.damage} HP</span>
                        {!obj.completed && selectedRaid.status === 'ACTIVE' && (
                          <button
                            type="button"
                            className="btn btn-sm btn-primary"
                            disabled={busyId === `${selectedRaid.id}:${obj.key}`}
                            onClick={() => {
                              setStrikeModal({ raid: selectedRaid, objective: obj });
                              setEvidenceText('');
                            }}
                          >
                            <Swords size={13} /> Strike
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>

                {selectedRaid.status === 'DEFEATED' && (
                  <div className="alert alert-success" style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Award size={16} /> Boss conquered in this cycle! Awarded +{selectedRaid.xpAwarded} verified XP to the central ledger.
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {/* Category Filter + Raid Roster */}
        {tab !== 'HISTORY' && data && (
          <>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
              {CATEGORY_TABS.map(([k, lbl]) => (
                <button
                  key={k}
                  type="button"
                  className={`btn btn-sm ${category === k ? 'btn-primary' : ''}`}
                  onClick={() => setCategory(k)}
                >
                  {lbl}
                </button>
              ))}
            </div>

            <div className="boss-card-grid">
              {visibleRaids.map((raid) => {
                const pct = raid.maxHp > 0 ? Math.round((raid.currentHp / raid.maxHp) * 100) : 0;
                const isSel = selectedRaid?.id === raid.id;
                return (
                  <button
                    key={raid.id}
                    type="button"
                    className={`boss-raid-card ${isSel ? 'selected' : ''}`}
                    onClick={() => setSelectedId(raid.id)}
                  >
                    <img src={raid.artUrl} alt={raid.bossName} className="boss-raid-card-thumb" loading="lazy" />
                    <div style={{ padding: 12 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                        <span className="badge badge-crimson" style={{ fontSize: 10 }}>{raid.rankLabel}</span>
                        <span className={`badge ${raid.status === 'DEFEATED' ? 'badge-emerald' : raid.status === 'ACTIVE' ? 'badge-cyan' : 'badge-gold'}`} style={{ fontSize: 10 }}>
                          {raid.status}
                        </span>
                      </div>
                      <div className="rpg-title" style={{ fontSize: 15, color: 'var(--text-primary)', marginTop: 6 }}>{raid.bossName}</div>
                      <div style={{ fontSize: 11.5, color: '#9EB8D6', marginBottom: 8 }}>
                        {CATEGORY_LABELS[raid.category] || raid.category} · +{raid.rewardXp} XP
                      </div>
                      <div className="boss-hp-track" style={{ height: 10 }}>
                        <div
                          className={`boss-hp-fill ${raid.status === 'DEFEATED' ? 'defeated' : ''}`}
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                      <div style={{ fontSize: 11, color: '#8FB2D8', marginTop: 4 }} className="mono">
                        {raid.currentHp}/{raid.maxHp} HP
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          </>
        )}

        {/* Paginated Raid History */}
        {tab === 'HISTORY' && (
          <div className="rpg-card blue-frame" style={{ display: 'grid', gap: 12 }}>
            <div className="card-header" style={{ marginBottom: 0 }}>
              <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--text-primary)', margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
                <History size={18} color="#24CEFF" /> Defeated Boss Raid History ({historyPage.totalElements})
              </h3>
              <button type="button" className="btn btn-sm" onClick={() => loadHistory(historyPage.number)}>Refresh</button>
            </div>
            {historyLoading ? (
              <div style={{ color: 'var(--text-accent-cyan)', padding: 16 }}>Loading raid history...</div>
            ) : historyPage.content.length === 0 ? (
              <div style={{ textAlign: 'center', padding: 24, color: 'var(--text-muted)' }}>
                <Sparkles size={24} color="#9657FF" />
                <p style={{ margin: '8px 0 0' }}>No bosses defeated yet. Accept any Daily or Weekly Raid to begin your hunt.</p>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="rpg-table">
                  <thead>
                    <tr>
                      <th>Defeated</th>
                      <th>Boss</th>
                      <th>Category</th>
                      <th>Cadence</th>
                      <th>Rank</th>
                      <th>XP Awarded</th>
                    </tr>
                  </thead>
                  <tbody>
                    {historyPage.content.map((h) => (
                      <tr key={h.id}>
                        <td className="mono">{h.defeatedAt ? new Date(h.defeatedAt).toLocaleString() : h.cycleKey}</td>
                        <td><strong>{h.bossName}</strong><div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{h.title}</div></td>
                        <td><span className="badge">{CATEGORY_LABELS[h.category] || h.category}</span></td>
                        <td>{h.cadence}</td>
                        <td><span className="badge badge-crimson">{h.rankLabel}</span></td>
                        <td className="mono" style={{ color: '#FFD36A' }}>+{h.xpAwarded} XP</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {historyPage.totalPages > 1 && (
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-sm" disabled={historyPage.number <= 0} onClick={() => loadHistory(historyPage.number - 1)}>Prev</button>
                <span style={{ fontSize: 12, color: '#9EB8D6', alignSelf: 'center' }}>
                  Page {historyPage.number + 1} / {historyPage.totalPages}
                </span>
                <button type="button" className="btn btn-sm" disabled={historyPage.number + 1 >= historyPage.totalPages} onClick={() => loadHistory(historyPage.number + 1)}>Next</button>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Strike Evidence Modal */}
      {strikeModal && (
        <div className="modal-backdrop" onClick={() => setStrikeModal(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 480 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: '#FFD36A', margin: 0 }}>
                Strike {strikeModal.raid.bossName} (-{strikeModal.objective.damage} HP)
              </h3>
              <button type="button" className="btn btn-sm" onClick={() => setStrikeModal(null)}>Close</button>
            </div>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 0 }}>
              <strong>Objective:</strong> {strikeModal.objective.title}<br />
              <span style={{ color: '#9EB8D6' }}>{strikeModal.objective.description}</span>
            </p>
            <form onSubmit={handleStrikeSubmit} style={{ display: 'grid', gap: 10 }}>
              <label style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                Real-world completion proof (min. 8 characters)
              </label>
              <textarea
                className="form-control textarea"
                required
                minLength={8}
                placeholder="e.g. Solved 10 aptitude questions on percentages, scored 8/10, reviewed 2 errors."
                value={evidenceText}
                onChange={(e) => setEvidenceText(e.target.value)}
              />
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setStrikeModal(null)}>Cancel</button>
                <button
                  type="submit"
                  className="btn btn-cyan"
                  disabled={busyId === `${strikeModal.raid.id}:${strikeModal.objective.key}`}
                >
                  <Swords size={14} /> Confirm Verified Strike
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
