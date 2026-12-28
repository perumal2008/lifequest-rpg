import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  ArrowRight,
  ChevronRight,
  GitBranch,
  Info,
  Plus,
  RotateCcw,
  ShieldCheck,
  Sliders,
  Sparkles,
  Target,
  Trash2,
} from 'lucide-react';
import AppShell from '../components/AppShell';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function AttributesPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();

  const [attributes, setAttributes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [busy, setBusy] = useState(false);

  // Calibrate / Assess modal state
  const [selected, setSelected] = useState(null);
  const [score, setScore] = useState(50);
  const [method, setMethod] = useState('PRACTICAL_CHALLENGE');
  const [evidence, setEvidence] = useState('');
  const [reason, setReason] = useState('');
  const [approveEvidence, setApproveEvidence] = useState('');

  // Attribute Detail modal state
  const [detailData, setDetailData] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [detailKey, setDetailKey] = useState(null);

  // Delete confirmation modal state
  const [deleteTarget, setDeleteTarget] = useState(null);

  // Restore Deleted Attributes ("Add Attribute") modal state
  const [restoreOpen, setRestoreOpen] = useState(false);
  const [deletedAttributes, setDeletedAttributes] = useState([]);
  const [deletedLoading, setDeletedLoading] = useState(false);

  const load = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const res = await apiClient.get('/player/attributes');
      setAttributes(res.data.data || []);
    } catch (err) {
      const msg = extractErrorMessage(err);
      setLoadError(msg);
      addToast(msg, 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openDetail = async (attrKey) => {
    setDetailKey(attrKey);
    setDetailLoading(true);
    setDetailError('');
    setDetailData(null);
    try {
      const res = await apiClient.get(`/player/attributes/${attrKey}/detail`);
      setDetailData(res.data.data);
    } catch (err) {
      const msg = extractErrorMessage(err);
      setDetailError(msg);
      addToast(msg, 'error');
    } finally {
      setDetailLoading(false);
    }
  };

  useEffect(() => {
    const requestedKey = searchParams.get('detail');
    if (requestedKey && !loading && attributes.some((a) => a.attributeKey === requestedKey)) {
      openDetail(requestedKey);
      setSearchParams({}, { replace: true });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchParams, loading, attributes]);

  const openRestoreModal = async () => {
    setRestoreOpen(true);
    setDeletedLoading(true);
    try {
      const res = await apiClient.get('/player/attributes/deleted');
      setDeletedAttributes(res.data.data || []);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setDeletedLoading(false);
    }
  };

  const handleRestore = async (attr) => {
    setBusy(true);
    try {
      await apiClient.post('/player/attributes/restore', { attributeKey: attr.attributeKey });
      addToast(`${attr.displayName} restored with its progression history.`, 'success');
      setDeletedAttributes((prev) => prev.filter((item) => item.attributeKey !== attr.attributeKey));
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteConfirm = async () => {
    if (!deleteTarget) return;
    setBusy(true);
    try {
      await apiClient.delete(`/player/attributes/${deleteTarget.attributeKey}`);
      addToast(`${deleteTarget.displayName} removed from active attributes. History preserved.`, 'info');
      if (detailKey === deleteTarget.attributeKey) {
        setDetailKey(null);
        setDetailData(null);
      }
      setDeleteTarget(null);
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const submitAssessment = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await apiClient.post(`/player/attributes/${selected.attributeKey}/assess`, {
        score: Number(score),
        assessmentMethod: method,
        evidence,
        reason,
      });
      addToast(`${selected.displayName} calibrated with verified evidence.`, 'success');
      const updatedKey = selected.attributeKey;
      setSelected(null);
      setEvidence('');
      setReason('');
      await load();
      refreshGameHud();
      if (detailKey === updatedKey) {
        openDetail(updatedKey);
      }
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const approveAiRec = async (attr) => {
    if (!approveEvidence || approveEvidence.trim().length < 8) {
      addToast('Evidence (8+ chars) is required to approve an AI recommendation.', 'error');
      return;
    }
    setBusy(true);
    try {
      await apiClient.post(`/player/attributes/${attr.attributeKey}/approve-ai`, { evidence: approveEvidence });
      addToast(`Approved AI rating for ${attr.displayName}.`, 'success');
      setApproveEvidence('');
      await load();
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <AppShell title="Character Attributes">
      <div className="rpg-card" style={{ marginBottom: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div style={{ display: 'grid', gap: 4 }}>
          <strong style={{ fontSize: 15, color: 'var(--text-primary)' }}>
            Active Hunter Attributes ({attributes.length})
          </strong>
          <span style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
            Click any attribute card to inspect how its score works, connected skill trees, and next actions.
          </span>
        </div>
        <button
          type="button"
          className="btn btn-cyan"
          onClick={openRestoreModal}
          data-testid="add-attribute-btn"
        >
          <Plus size={15} /> Add Attribute
        </button>
      </div>

      <div className="alert alert-info" style={{ marginBottom: 14 }}>
        Anti-Inflation Rule: Attributes start as <strong>UNKNOWN</strong> and only progress from verified mission/skill completions or concrete practical evidence.
      </div>

      {loading && attributes.length === 0 ? (
        <PageLoading title="Loading Hunter Attributes…" subtitle="Fetching active attributes and progression records." cards={6} />
      ) : loadError && attributes.length === 0 ? (
        <ConnectionError onRetry={load} retrying={loading} />
      ) : attributes.length === 0 ? (
        <div className="rpg-card" style={{ textAlign: 'center', padding: 28 }}>
          <strong style={{ color: 'var(--text-primary)', fontSize: 15 }}>No active attributes</strong>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
            All attributes have been removed from your active list. Click &ldquo;Add Attribute&rdquo; to restore previously deleted attributes.
          </p>
        </div>
      ) : (
        <div className="grid-3">
          {attributes.map((attr) => (
            <div
              key={attr.attributeKey}
              className="rpg-card lq-attr-card-interactive"
              role="button"
              tabIndex={0}
              onClick={() => openDetail(attr.attributeKey)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                  e.preventDefault();
                  openDetail(attr.attributeKey);
                }
              }}
              data-testid={`attr-card-${attr.attributeKey}`}
              style={{ cursor: 'pointer', display: 'flex', flexDirection: 'column', gap: 10 }}
            >
              <div className="card-header" style={{ gap: 8 }}>
                <strong style={{ fontSize: 15, color: 'var(--text-primary)' }}>{attr.displayName}</strong>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span className={`badge ${attr.status === 'VERIFIED' ? 'badge-emerald' : attr.status === 'ESTIMATED' ? 'badge-cyan' : ''}`}>
                    {attr.status}
                  </span>
                  <button
                    type="button"
                    className="btn btn-sm btn-danger"
                    style={{ padding: '4px 7px' }}
                    aria-label={`Delete ${attr.displayName}`}
                    title={`Delete ${attr.displayName}`}
                    data-testid={`delete-attr-${attr.attributeKey}`}
                    onClick={(e) => {
                      e.stopPropagation();
                      setDeleteTarget(attr);
                    }}
                  >
                    <Trash2 size={13} />
                  </button>
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
                <span className="stat-value mono" style={{ fontSize: 24, color: attr.currentScore === null ? 'var(--text-muted)' : 'var(--gold-400)' }}>
                  {attr.currentScore === null ? 'UNKNOWN' : `${attr.currentScore}/100`}
                </span>
                <span className="mono" style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  Lv.{attr.attributeLevel || 1} {attr.previousScore !== null ? `· Prev ${attr.previousScore}` : ''}
                </span>
              </div>

              <div className="xp-bar-track">
                <div className="xp-bar-fill" style={{ width: `${attr.currentScore ?? 0}%` }} />
              </div>

              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', display: 'grid', gap: 4 }}>
                <div><strong>Next Step:</strong> {attr.nextMilestone}</div>
                {attr.evidence?.length > 0 && (
                  <div><strong>Latest Evidence:</strong> {attr.evidence[attr.evidence.length - 1]}</div>
                )}
              </div>

              {attr.pendingAiRecommendation && (
                <div className="alert alert-warning" style={{ marginBottom: 4 }} onClick={(e) => e.stopPropagation()}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                    <Sparkles size={14} /> AI Suggested: {attr.pendingAiRecommendation.recommendedScore}/100
                  </div>
                  <div style={{ fontSize: 12 }}>{attr.pendingAiRecommendation.reason}</div>
                  <input
                    className="input"
                    style={{ marginTop: 8 }}
                    placeholder="Enter evidence to approve..."
                    value={approveEvidence}
                    onChange={(e) => setApproveEvidence(e.target.value)}
                  />
                  <button type="button" className="btn btn-sm btn-primary" style={{ marginTop: 6 }} onClick={() => approveAiRec(attr)}>
                    Approve with Evidence
                  </button>
                </div>
              )}

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, marginTop: 'auto', paddingTop: 4 }}>
                <span style={{ fontSize: 12, color: 'var(--text-accent-cyan)', display: 'inline-flex', alignItems: 'center', gap: 4, fontWeight: 600 }}>
                  <Info size={13} /> Inspect &amp; Improve <ChevronRight size={13} />
                </span>
                <button
                  type="button"
                  className="btn btn-sm btn-cyan"
                  onClick={(e) => {
                    e.stopPropagation();
                    setSelected(attr);
                    setScore(attr.currentScore ?? 50);
                  }}
                >
                  <Sliders size={14} /> Assess
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Restore Deleted Attributes Modal ("Add Attribute") */}
      {restoreOpen && (
        <div className="modal-backdrop" onClick={() => setRestoreOpen(false)}>
          <div className="modal-panel" style={{ maxWidth: 540 }} onClick={(e) => e.stopPropagation()} data-testid="restore-attributes-modal">
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--text-accent-cyan)' }}>
                Restore Deleted Attributes
              </h3>
              <button type="button" className="btn btn-sm" onClick={() => setRestoreOpen(false)}>Close</button>
            </div>
            <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 4 }}>
              Only attributes you previously deleted appear here. Restoring an attribute brings back its original identity and progression history.
            </p>
            {deletedLoading ? (
              <div style={{ padding: 20, textAlign: 'center', color: 'var(--text-secondary)' }}>Loading deleted attributes…</div>
            ) : deletedAttributes.length === 0 ? (
              <div className="alert alert-info" style={{ textAlign: 'center', padding: 20 }} data-testid="no-deleted-attributes-msg">
                No deleted attributes available to restore.
              </div>
            ) : (
              <div style={{ display: 'grid', gap: 10, maxHeight: 360, overflowY: 'auto' }}>
                {deletedAttributes.map((dAttr) => (
                  <div
                    key={dAttr.attributeKey}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: 12,
                      padding: 12,
                      borderRadius: 10,
                      border: '1px solid var(--border-subtle)',
                      background: 'var(--glass-secondary)',
                    }}
                  >
                    <div>
                      <strong style={{ color: 'var(--text-primary)', fontSize: 14 }}>{dAttr.displayName}</strong>
                      <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                        Score: {dAttr.currentScore === null ? 'UNKNOWN' : `${dAttr.currentScore}/100`} · Lv.{dAttr.attributeLevel || 1}
                      </div>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-cyan"
                      disabled={busy}
                      onClick={() => handleRestore(dAttr)}
                      data-testid={`restore-attr-${dAttr.attributeKey}`}
                    >
                      <RotateCcw size={13} /> Restore
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Delete Confirmation Dialog */}
      {deleteTarget && (
        <div className="modal-backdrop" onClick={() => setDeleteTarget(null)}>
          <div className="modal-panel" style={{ maxWidth: 440 }} onClick={(e) => e.stopPropagation()} data-testid="delete-attr-confirm-modal">
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--red)' }}>Remove {deleteTarget.displayName}?</h3>
              <button type="button" className="btn btn-sm" onClick={() => setDeleteTarget(null)}>Cancel</button>
            </div>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              <strong>{deleteTarget.displayName}</strong> will be removed from your active attribute list. Its progression history, XP, and related skill trees remain safely preserved, and you can restore it anytime via <strong>Add Attribute</strong>.
            </p>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10, marginTop: 14 }}>
              <button type="button" className="btn btn-sm" onClick={() => setDeleteTarget(null)}>Keep Attribute</button>
              <button type="button" className="btn btn-sm btn-danger" disabled={busy} onClick={handleDeleteConfirm} data-testid="confirm-delete-attr-btn">
                <Trash2 size={13} /> Confirm Delete
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Interactive Attribute Detail Modal (Sections A–E) */}
      {detailKey && (
        <div className="modal-backdrop" onClick={() => { setDetailKey(null); setDetailData(null); }}>
          <div
            className="modal-panel"
            style={{ maxWidth: 760, maxHeight: '88vh', overflowY: 'auto' }}
            onClick={(e) => e.stopPropagation()}
            data-testid="attribute-detail-modal"
          >
            <div className="card-header" style={{ position: 'sticky', top: 0, background: 'var(--bg-panel)', zIndex: 2, paddingBottom: 10 }}>
              <h3 className="rpg-title" style={{ color: 'var(--text-accent-cyan)' }}>
                {detailData?.overview?.displayName || detailKey} — Attribute Intelligence
              </h3>
              <button type="button" className="btn btn-sm" onClick={() => { setDetailKey(null); setDetailData(null); }}>
                Close
              </button>
            </div>

            {detailLoading ? (
              <div style={{ padding: 24, textAlign: 'center', color: 'var(--text-secondary)' }}>Loading attribute intelligence…</div>
            ) : detailError ? (
              <div className="alert alert-danger" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span>{detailError}</span>
                <button type="button" className="btn btn-sm" onClick={() => openDetail(detailKey)}>Retry</button>
              </div>
            ) : detailData && (
              <div style={{ display: 'grid', gap: 16 }}>
                {/* Section A: Overview */}
                <section style={{ padding: 14, borderRadius: 12, border: '1px solid var(--border-subtle)', background: 'var(--glass-secondary)' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                    <div>
                      <span className="badge badge-arcane" style={{ marginRight: 6 }}>
                        Lv.{detailData.overview.attributeLevel} · {detailData.overview.attributeRank}
                      </span>
                      <span className="badge badge-cyan">{detailData.overview.status}</span>
                    </div>
                    <strong className="mono" style={{ fontSize: 20, color: 'var(--gold-400)' }}>
                      {detailData.overview.currentScore === null ? 'UNKNOWN' : `${detailData.overview.currentScore}/100`}
                    </strong>
                  </div>
                  <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '8px 0 10px' }}>
                    {detailData.overview.description}
                  </p>
                  <div className="xp-bar-track">
                    <div className="xp-bar-fill" style={{ width: `${detailData.overview.progressPercent || 0}%` }} />
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11.5, color: 'var(--text-muted)', marginTop: 6 }}>
                    <span>Attribute XP: {detailData.overview.attributeXp} ({detailData.overview.xpIntoLevel}/{detailData.overview.xpForNextLevel} to next Lv)</span>
                    <span>{detailData.overview.nextMilestone}</span>
                  </div>
                </section>

                {/* Section B: How Your Score Works */}
                <section style={{ padding: 14, borderRadius: 12, border: '1px solid var(--border-subtle)' }}>
                  <h4 style={{ color: 'var(--text-primary)', marginBottom: 6 }}>How Your Score Works</h4>
                  <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '0 0 8px' }}>
                    {detailData.howScoreWorks.explanation}
                  </p>
                  <ul style={{ margin: 0, paddingLeft: 18, fontSize: 12.5, color: 'var(--text-secondary)', display: 'grid', gap: 4 }}>
                    {(detailData.howScoreWorks.rules || []).map((rule, idx) => (
                      <li key={idx}>{rule}</li>
                    ))}
                  </ul>
                </section>

                {/* Section C: What Should I Do Next? */}
                <section style={{ padding: 14, borderRadius: 12, border: '1px solid var(--border-subtle)' }}>
                  <h4 style={{ color: 'var(--text-primary)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Target size={15} color="var(--text-accent-cyan)" /> What Should I Do Next?
                  </h4>
                  <div style={{ display: 'grid', gap: 8 }}>
                    {(detailData.recommendedNextActions || []).map((act, idx) => (
                      <div
                        key={idx}
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          gap: 10,
                          padding: 10,
                          borderRadius: 10,
                          border: '1px solid var(--border-subtle)',
                          background: 'var(--glass-standard)',
                        }}
                      >
                        <div>
                          <strong style={{ fontSize: 13, color: 'var(--text-primary)' }}>{act.title}</strong>
                          <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{act.detail}</div>
                        </div>
                        <button
                          type="button"
                          className="btn btn-sm btn-cyan"
                          onClick={() => {
                            setDetailKey(null);
                            if (act.route && act.route !== '/attributes') {
                              navigate(act.route);
                            } else {
                              const matching = attributes.find((a) => a.attributeKey === detailData.overview.attributeKey);
                              if (matching) {
                                setSelected(matching);
                                setScore(matching.currentScore ?? 50);
                              }
                            }
                          }}
                        >
                          Go <ArrowRight size={12} />
                        </button>
                      </div>
                    ))}
                  </div>
                </section>

                {/* Section D: Connected Skill Trees */}
                <section style={{ padding: 14, borderRadius: 12, border: '1px solid var(--border-subtle)' }}>
                  <h4 style={{ color: 'var(--text-primary)', marginBottom: 8, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <GitBranch size={15} color="var(--primary-purple)" /> Connected Skill Trees
                  </h4>
                  <div style={{ display: 'grid', gap: 8 }}>
                    {(detailData.connectedSkillTrees || []).map((tree) => (
                      <div
                        key={tree.treeId}
                        role="button"
                        tabIndex={0}
                        onClick={() => {
                          setDetailKey(null);
                          navigate(tree.route || '/skills');
                        }}
                        onKeyDown={(e) => {
                          if (e.key === 'Enter') {
                            setDetailKey(null);
                            navigate(tree.route || '/skills');
                          }
                        }}
                        style={{
                          cursor: 'pointer',
                          padding: 10,
                          borderRadius: 10,
                          border: '1px solid var(--border-subtle)',
                          background: 'var(--glass-standard)',
                          display: 'grid',
                          gap: 4,
                        }}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                          <strong style={{ fontSize: 13.5, color: 'var(--text-primary)' }}>
                            {tree.treeName} {tree.isCustom ? '(Custom)' : ''}
                          </strong>
                          <span className="badge badge-emerald">
                            {tree.completedSkills}/{tree.totalSkills} Skills ({tree.progressPercent}%)
                          </span>
                        </div>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                          <strong>Next Skill:</strong> {tree.nextAvailableSkill} · {tree.unlockRequirements}
                        </div>
                        <div style={{ fontSize: 12, color: 'var(--text-accent-cyan)' }}>
                          {tree.recommendedNextStep}
                        </div>
                      </div>
                    ))}
                  </div>
                </section>

                {/* Section E: Progression Instructions */}
                <section style={{ padding: 14, borderRadius: 12, border: '1px solid var(--border-subtle)' }}>
                  <h4 style={{ color: 'var(--text-primary)', marginBottom: 8 }}>Progression Pipeline</h4>
                  <div style={{ display: 'grid', gap: 6 }}>
                    {(detailData.progressionPipeline || []).map((step, idx) => (
                      <div key={idx} style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 12.5 }}>
                        <span className="badge badge-cyan">{idx + 1}</span>
                        <div>
                          <strong style={{ color: 'var(--text-primary)' }}>{step.step}:</strong>{' '}
                          <span style={{ color: 'var(--text-secondary)' }}>{step.detail}</span>
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Assess / Calibrate Modal */}
      {selected && (
        <div className="modal-backdrop" onClick={() => setSelected(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>
                Assess {selected.displayName}
              </h3>
              <button type="button" className="btn btn-sm" onClick={() => setSelected(null)}>Close</button>
            </div>
            <form onSubmit={submitAssessment}>
              <div className="form-field">
                <label>New Rating (0–100)</label>
                <input className="input" type="number" min={0} max={100} value={score} onChange={(e) => setScore(e.target.value)} required />
              </div>
              <div className="form-field">
                <label>Assessment Method</label>
                <select className="select" value={method} onChange={(e) => setMethod(e.target.value)}>
                  <option value="PRACTICAL_CHALLENGE">Practical Challenge</option>
                  <option value="PROJECT_EVIDENCE">Completed Project Evidence</option>
                  <option value="ACADEMIC_EXAM">Exam / Assignment Result</option>
                  <option value="ESTIMATED">Initial Honest Estimate</option>
                </select>
              </div>
              <div className="form-field">
                <label>Supporting Evidence (min 8 chars)</label>
                <textarea className="textarea" value={evidence} onChange={(e) => setEvidence(e.target.value)} required minLength={8} placeholder="Describe test score, repository deliverable, or verified performance..." />
              </div>
              <div className="form-field">
                <label>Reason / Reflection</label>
                <input className="input" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Optional summary" />
              </div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                <ShieldCheck size={15} /> Save Verified Rating
              </button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
