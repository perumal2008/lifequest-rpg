import React, { useEffect, useMemo, useState } from 'react';
import { GitBranch, RotateCcw, ShieldCheck, ZoomIn, ZoomOut } from 'lucide-react';
import AppShell from '../components/AppShell';
import SkillTreeNode from '../components/SkillTreeNode';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function SkillTreesPage() {
  const { addToast } = useToast();
  const { refreshGameHud, showReward } = useGameUi();
  const [skills, setSkills] = useState([]);
  const [progress, setProgress] = useState(null);
  const [activeTree, setActiveTree] = useState('COMPUTER_SCIENCE');
  const [selectedSkill, setSelectedSkill] = useState(null);

  // Zoom & Pan Canvas State
  const [zoom, setZoom] = useState(1);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const [dragging, setDragging] = useState(false);
  const [dragOrigin, setDragOrigin] = useState({ x: 0, y: 0 });

  const [checkedMilestones, setCheckedMilestones] = useState([]);
  const [challengeSubmission, setChallengeSubmission] = useState('');
  const [assessmentAnswer, setAssessmentAnswer] = useState('');
  const [completionEvidence, setCompletionEvidence] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const load = async () => {
    try {
      const [sRes, pRes] = await Promise.all([apiClient.get('/skills'), apiClient.get('/skills/progress')]);
      setSkills(sRes.data.data || []);
      setProgress(pRes.data.data);
      refreshGameHud();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const trees = progress?.trees || [];
  const treeSkills = useMemo(() => skills.filter((s) => s.treeCategory === activeTree), [skills, activeTree]);

  const svgGraph = useMemo(() => {
    const byTier = { 1: [], 2: [], 3: [], 4: [] };
    treeSkills.forEach((s) => {
      const t = Math.min(4, Math.max(1, s.tier || 1));
      byTier[t].push(s);
    });
    const positions = {};
    Object.entries(byTier).forEach(([tierStr, list]) => {
      const tier = Number(tierStr);
      const y = 60 + (tier - 1) * 95;
      const count = list.length || 1;
      list.forEach((node, idx) => {
        const x = ((idx + 1) * 820) / (count + 1);
        positions[node.code] = { x, y, node };
      });
    });
    return positions;
  }, [treeSkills]);

  const openUnlock = (skill) => {
    setSelectedSkill(skill);
    setCheckedMilestones(skill.learningMilestones || []);
    setChallengeSubmission('');
    setAssessmentAnswer('');
    setCompletionEvidence('');
  };

  const handleUnlock = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const res = await apiClient.post(`/skills/${selectedSkill.code}/unlock`, {
        completedMilestones: checkedMilestones,
        challengeSubmission,
        assessmentAnswer,
        completionEvidence,
      });
      const tx = res.data.data?.xpTransaction;
      showReward({
        badge: 'SKILL NODE UNLOCKED',
        title: selectedSkill.name,
        subtitle: `Verified practical mastery in ${selectedSkill.treeDisplayName}.`,
        xp: tx?.xpAmount || selectedSkill.xpReward,
        achievements: res.data.data?.newlyUnlockedAchievements || [],
      });
      setSelectedSkill(null);
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppShell title="Interactive Skill Tree">
      <div className="alert alert-info">
        Mastery Rule: XP never unlocks skills automatically. Select any node to inspect milestones; prerequisites and practical verification must be satisfied.
      </div>

      <div className="tabs">
        {trees.map((t) => (
          <button
            key={t.treeCategory}
            className={`tab-btn ${activeTree === t.treeCategory ? 'active' : ''}`}
            onClick={() => { setActiveTree(t.treeCategory); setZoom(1); setPan({ x: 0, y: 0 }); }}
          >
            {t.displayName} ({t.unlocked}/{t.total})
          </button>
        ))}
      </div>

      {/* Interactive Zoom / Pan Skill Tree Canvas */}
      <div className="rpg-card arcane-frame" style={{ overflow: 'hidden' }}>
        <div className="card-header">
          <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--arcane-400)', display: 'flex', alignItems: 'center', gap: 8 }}>
            <GitBranch size={17} /> {trees.find((t) => t.treeCategory === activeTree)?.displayName || activeTree} Constellation
          </h3>
          <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
            <span className="badge badge-gold">{progress?.totalUnlocked || 0}/{progress?.totalSkills || 76} Unlocked</span>
            <button className="btn btn-sm" onClick={() => setZoom((z) => Math.max(0.65, Math.round((z - 0.15) * 100) / 100))} aria-label="Zoom out">
              <ZoomOut size={14} />
            </button>
            <button className="btn btn-sm" onClick={() => setZoom((z) => Math.min(1.6, Math.round((z + 0.15) * 100) / 100))} aria-label="Zoom in">
              <ZoomIn size={14} />
            </button>
            <button className="btn btn-sm" onClick={() => { setZoom(1); setPan({ x: 0, y: 0 }); }} aria-label="Reset view">
              <RotateCcw size={14} />
            </button>
          </div>
        </div>

        <div
          style={{ width: '100%', height: 360, background: '#07090E', borderRadius: 12, overflow: 'hidden', cursor: dragging ? 'grabbing' : 'grab', touchAction: 'none' }}
          onPointerDown={(e) => { setDragging(true); setDragOrigin({ x: e.clientX - pan.x, y: e.clientY - pan.y }); }}
          onPointerMove={(e) => { if (dragging) setPan({ x: e.clientX - dragOrigin.x, y: e.clientY - dragOrigin.y }); }}
          onPointerUp={() => setDragging(false)}
          onPointerLeave={() => setDragging(false)}
        >
          <svg viewBox="0 0 820 420" style={{ width: '100%', height: '100%' }}>
            <g transform={`translate(${pan.x}, ${pan.y}) scale(${zoom})`} style={{ transformOrigin: 'center center' }}>
              {treeSkills.map((node) =>
                (node.prerequisites || []).map((preCode) => {
                  const from = svgGraph[preCode];
                  const to = svgGraph[node.code];
                  if (!from || !to) return null;
                  const lit = node.status === 'UNLOCKED';
                  return (
                    <line
                      key={`${preCode}->${node.code}`}
                      x1={from.x}
                      y1={from.y}
                      x2={to.x}
                      y2={to.y}
                      stroke={lit ? '#32D69A' : node.prerequisitesMet ? '#E8B84A' : '#283247'}
                      strokeWidth={lit ? '2.5' : '1.8'}
                      strokeDasharray={lit ? '' : '6,4'}
                    />
                  );
                })
              )}
              {Object.values(svgGraph).map(({ x, y, node }) => {
                const unlocked = node.status === 'UNLOCKED';
                const ready = node.prerequisitesMet;
                const stroke = unlocked ? '#32D69A' : ready ? '#E8B84A' : '#3E4B66';
                const fill = unlocked ? '#0C2D23' : ready ? '#1C2236' : '#0D111A';
                return (
                  <g key={node.code} style={{ cursor: 'pointer', opacity: unlocked || ready ? 1 : 0.62 }} onClick={() => openUnlock(node)}>
                    <rect x={x - 84} y={y - 24} width="168" height="48" rx="11" fill={fill} stroke={stroke} strokeWidth={unlocked ? '2.4' : '1.8'} />
                    <text x={x} y={y - 3} textAnchor="middle" fill="#F3F6FC" fontSize="11.5" fontWeight="700">
                      {node.name.length > 21 ? `${node.name.slice(0, 20)}…` : node.name}
                    </text>
                    <text x={x} y={y + 14} textAnchor="middle" fill={unlocked ? '#32D69A' : ready ? '#F7D479' : '#66758F'} fontSize="9.5">
                      {unlocked ? 'UNLOCKED' : ready ? `READY · +${node.xpReward} XP` : `PREREQS: ${node.prerequisites?.length || 0}`}
                    </text>
                  </g>
                );
              })}
            </g>
          </svg>
        </div>
      </div>

      {/* Node Cards */}
      <div className="grid-2">
        {treeSkills.map((skill) => (
          <SkillTreeNode key={skill.code} skill={skill} onSelect={openUnlock} />
        ))}
      </div>

      {selectedSkill && (
        <div className="modal-backdrop" onClick={() => setSelectedSkill(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-bright)' }}>{selectedSkill.name}</h3>
              <button className="btn btn-sm" onClick={() => setSelectedSkill(null)}>Close</button>
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginBottom: 12 }}>
              <div><strong>Prerequisites:</strong> {selectedSkill.prerequisites?.length ? selectedSkill.prerequisites.join(', ') : 'None'}</div>
              <div style={{ marginTop: 4 }}><strong>Practical Challenge:</strong> {selectedSkill.practicalChallenge}</div>
              <div style={{ marginTop: 4 }}><strong>Assessment Question:</strong> {selectedSkill.assessmentQuestion}</div>
            </div>
            {selectedSkill.status === 'UNLOCKED' ? (
              <div className="alert alert-success">
                Unlocked on {new Date(selectedSkill.unlockedAt).toLocaleString()} — Evidence: {selectedSkill.completionEvidence}
              </div>
            ) : !selectedSkill.prerequisitesMet ? (
              <div className="alert alert-warning">
                Locked: Unlock prerequisite skill(s) ({selectedSkill.prerequisites.join(', ')}) first.
              </div>
            ) : (
              <form onSubmit={handleUnlock}>
                <div className="form-field">
                  <label>Practical Challenge Submission (min 10 chars)</label>
                  <textarea className="textarea" value={challengeSubmission} onChange={(e) => setChallengeSubmission(e.target.value)} required minLength={10} />
                </div>
                <div className="form-field">
                  <label>Assessment Answer (min 10 chars)</label>
                  <textarea className="textarea" value={assessmentAnswer} onChange={(e) => setAssessmentAnswer(e.target.value)} required minLength={10} />
                </div>
                <div className="form-field">
                  <label>Completion Evidence (repo/notes/test run)</label>
                  <input className="input" value={completionEvidence} onChange={(e) => setCompletionEvidence(e.target.value)} required minLength={8} />
                </div>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  <ShieldCheck size={14} /> {submitting ? 'Verifying...' : 'Submit Assessment & Unlock'}
                </button>
              </form>
            )}
          </div>
        </div>
      )}
    </AppShell>
  );
}
