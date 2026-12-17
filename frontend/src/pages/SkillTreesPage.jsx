import React, { useEffect, useMemo, useState } from 'react';
import { CheckCircle2, GitBranch, Lock, ShieldCheck } from 'lucide-react';
import AppShell from '../components/AppShell';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

export default function SkillTreesPage() {
  const { addToast } = useToast();
  const [skills, setSkills] = useState([]);
  const [progress, setProgress] = useState(null);
  const [activeTree, setActiveTree] = useState('COMPUTER_SCIENCE');
  const [selectedSkill, setSelectedSkill] = useState(null);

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
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { load(); }, []);

  const trees = progress?.trees || [];
  const treeSkills = useMemo(
    () => skills.filter((s) => s.treeCategory === activeTree),
    [skills, activeTree]
  );

  // Compute SVG node coordinates by Tier (1-4)
  const svgGraph = useMemo(() => {
    const byTier = { 1: [], 2: [], 3: [], 4: [] };
    treeSkills.forEach((s) => {
      const t = Math.min(4, Math.max(1, s.tier || 1));
      byTier[t].push(s);
    });
    const positions = {};
    Object.entries(byTier).forEach(([tierStr, list]) => {
      const tier = Number(tierStr);
      const y = 55 + (tier - 1) * 90;
      const count = list.length || 1;
      list.forEach((node, idx) => {
        const x = ((idx + 1) * 760) / (count + 1);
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
      await apiClient.post(`/skills/${selectedSkill.code}/unlock`, {
        completedMilestones: checkedMilestones,
        challengeSubmission,
        assessmentAnswer,
        completionEvidence,
      });
      addToast(`Unlocked ${selectedSkill.name}!`, 'success');
      setSelectedSkill(null);
      load();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppShell title="Interconnected Skill Trees (10 Domains)">
      <div className="alert alert-info">
        Mastery Rule: XP never unlocks skills automatically. Every skill requires unlocked prerequisites plus practical challenge & assessment verification.
      </div>

      {/* Tree Tabs */}
      <div className="tabs">
        {trees.map((t) => (
          <button
            key={t.treeCategory}
            className={`tab-btn ${activeTree === t.treeCategory ? 'active' : ''}`}
            onClick={() => setActiveTree(t.treeCategory)}
          >
            {t.displayName} ({t.unlocked}/{t.total})
          </button>
        ))}
      </div>

      {/* Visual SVG Dependency Diagram */}
      <div className="rpg-card arcane-frame" style={{ marginBottom: 18, overflowX: 'auto' }}>
        <div className="card-header">
          <h3 style={{ fontSize: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
            <GitBranch size={17} color="var(--arcane-400)" /> {trees.find((t) => t.treeCategory === activeTree)?.displayName || activeTree} Tree Diagram
          </h3>
          <span className="badge badge-gold">{progress?.totalUnlocked || 0}/{progress?.totalSkills || 0} Total Unlocked</span>
        </div>

        <svg viewBox="0 0 760 390" style={{ width: '100%', minWidth: 580, height: 320, background: '#090d14', borderRadius: 12 }}>
          {/* Edges */}
          {treeSkills.map((node) =>
            (node.prerequisites || []).map((preCode) => {
              const from = svgGraph[preCode];
              const to = svgGraph[node.code];
              if (!from || !to) return null;
              return (
                <line
                  key={`${preCode}->${node.code}`}
                  x1={from.x}
                  y1={from.y}
                  x2={to.x}
                  y2={to.y}
                  stroke={node.status === 'UNLOCKED' ? '#10b981' : '#334155'}
                  strokeWidth="2"
                  strokeDasharray={node.status === 'UNLOCKED' ? '' : '5,4'}
                />
              );
            })
          )}
          {/* Nodes */}
          {Object.values(svgGraph).map(({ x, y, node }) => {
            const unlocked = node.status === 'UNLOCKED';
            const ready = node.prerequisitesMet;
            const stroke = unlocked ? '#10b981' : ready ? '#e5b84b' : '#475569';
            const fill = unlocked ? '#064e3b' : ready ? '#1e293b' : '#0f172a';
            return (
              <g key={node.code} style={{ cursor: 'pointer' }} onClick={() => openUnlock(node)}>
                <rect x={x - 78} y={y - 22} width="156" height="44" rx="10" fill={fill} stroke={stroke} strokeWidth="2" />
                <text x={x} y={y - 2} textAnchor="middle" fill="#f8fafc" fontSize="11" fontWeight="600">
                  {node.name.length > 20 ? `${node.name.slice(0, 19)}…` : node.name}
                </text>
                <text x={x} y={y + 14} textAnchor="middle" fill={unlocked ? '#6ee7b7' : ready ? '#f6d365' : '#94a3b8'} fontSize="9.5">
                  {unlocked ? 'UNLOCKED' : ready ? `READY · +${node.xpReward} XP` : `TIER ${node.tier} LOCKED`}
                </text>
              </g>
            );
          })}
        </svg>
      </div>

      {/* Detailed Skill Cards */}
      <div className="grid-2">
        {treeSkills.map((skill) => {
          const unlocked = skill.status === 'UNLOCKED';
          return (
            <div key={skill.code} className={`rpg-card ${unlocked ? 'gold-frame' : ''}`}>
              <div className="card-header">
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <span className="badge">Tier {skill.tier}</span>
                  <span className={`badge ${unlocked ? 'badge-emerald' : skill.prerequisitesMet ? 'badge-gold' : ''}`}>
                    {unlocked ? 'UNLOCKED' : skill.prerequisitesMet ? 'ASSESSMENT READY' : 'PREREQ LOCKED'}
                  </span>
                </div>
                <span className="badge badge-gold">+{skill.xpReward} XP</span>
              </div>
              <h3 style={{ fontSize: 16, marginBottom: 6 }}>{skill.name}</h3>
              <p style={{ fontSize: 13, color: 'var(--text-secondary)', margin: '0 0 8px' }}>{skill.description}</p>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)', marginBottom: 10 }}>
                <div><strong>Prerequisites:</strong> {skill.prerequisites?.length ? skill.prerequisites.join(', ') : 'None (Entry Tier)'}</div>
                <div><strong>Practical Challenge:</strong> {skill.practicalChallenge}</div>
              </div>
              {unlocked ? (
                <div className="badge badge-emerald">
                  <CheckCircle2 size={13} /> Verified {skill.unlockedAt ? new Date(skill.unlockedAt).toLocaleDateString() : ''}
                </div>
              ) : (
                <button
                  className={`btn btn-sm ${skill.prerequisitesMet ? 'btn-primary' : ''}`}
                  disabled={!skill.prerequisitesMet}
                  onClick={() => openUnlock(skill)}
                >
                  {skill.prerequisitesMet ? <><ShieldCheck size={14} /> Verify & Unlock</> : <><Lock size={14} /> Unlock Prerequisites First</>}
                </button>
              )}
            </div>
          );
        })}
      </div>

      {selectedSkill && (
        <div className="modal-backdrop" onClick={() => setSelectedSkill(null)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ color: 'var(--gold-400)' }}>Verify {selectedSkill.name}</h3>
              <button className="btn btn-sm" onClick={() => setSelectedSkill(null)}>Close</button>
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginBottom: 12 }}>
              <div><strong>Challenge:</strong> {selectedSkill.practicalChallenge}</div>
              <div style={{ marginTop: 6 }}><strong>Assessment Question:</strong> {selectedSkill.assessmentQuestion}</div>
            </div>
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
              <button type="submit" className="btn btn-primary" disabled={submitting || !selectedSkill.prerequisitesMet}>
                {submitting ? 'Verifying...' : 'Submit Assessment & Unlock Skill'}
              </button>
            </form>
          </div>
        </div>
      )}
    </AppShell>
  );
}
