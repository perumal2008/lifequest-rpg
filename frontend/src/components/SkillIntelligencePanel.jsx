import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Award,
  BookOpen,
  CheckCircle2,
  ChevronRight,
  Clock,
  Compass,
  Edit3,
  HelpCircle,
  Layers,
  Lock,
  Play,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Target,
  Trash2,
  X,
} from 'lucide-react';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { useToast } from '../context/ToastContext';
import { useGameUi } from '../context/GameUiContext';

const STAGE_BADGE = {
  LOCKED: { label: 'Locked', cls: 'badge' },
  AVAILABLE: { label: 'Available', cls: 'badge badge-gold' },
  LEARNING: { label: 'Learning', cls: 'badge badge-arcane' },
  PRACTICED: { label: 'Practiced', cls: 'badge badge-cyan' },
  PROFICIENT: { label: 'Proficient', cls: 'badge badge-emerald' },
  MASTERED: { label: 'Mastered', cls: 'badge badge-emerald' },
};

const TABS = [
  { id: 'overview', label: 'Overview', icon: Compass },
  { id: 'syllabus', label: 'Syllabus & Lessons', icon: BookOpen },
  { id: 'roadmap', label: 'Roadmap & Practice', icon: Layers },
  { id: 'quiz', label: 'Quiz & Mastery', icon: Target },
  { id: 'resources', label: 'Resources', icon: Sparkles },
];

export default function SkillIntelligencePanel({
  sourceType,
  treeId,
  refId,
  onClose,
  onNavigateSkill,
  onProgressUpdated,
  customActions,
  standardActions,
}) {
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeTab, setActiveTab] = useState('overview');
  const [busy, setBusy] = useState(false);

  // Lesson viewer state
  const [openLessonId, setOpenLessonId] = useState(null);
  const [knowledgeChecks, setKnowledgeChecks] = useState({});

  // Practice state
  const [practiceNotes, setPracticeNotes] = useState('');

  // Quiz state
  const [quizAnswers, setQuizAnswers] = useState({});
  const [quizResult, setQuizResult] = useState(null);
  const [showMistakesOnly, setShowMistakesOnly] = useState(false);

  // Mastery evidence state
  const [masterEvidence, setMasterEvidence] = useState('');

  const baseUrl =
    sourceType === 'STANDARD'
      ? `/skill-intelligence/standard/${encodeURIComponent(refId)}`
      : `/skill-intelligence/custom/${encodeURIComponent(treeId)}/${encodeURIComponent(refId)}`;

  const loadIntelligence = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await apiClient.get(baseUrl);
      setData(res.data);
      const firstLesson = res.data?.modules?.[0]?.lessons?.[0]?.lessonId || null;
      setOpenLessonId((prev) => prev || firstLesson);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setQuizResult(null);
    setQuizAnswers({});
    setShowMistakesOnly(false);
    setKnowledgeChecks({});
    setOpenLessonId(null);
    loadIntelligence();
  }, [sourceType, treeId, refId]);

  const handleAction = async (fn) => {
    setBusy(true);
    try {
      const res = await fn();
      setData(res.data);
      if (res.data?.actionMessage) {
        addToast(res.data.actionMessage, 'success');
      }
      if (res.data?.xpAwarded > 0) {
        refreshGameHud?.();
      }
      onProgressUpdated?.();
      return res.data;
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
      return null;
    } finally {
      setBusy(false);
    }
  };

  const handleStartLearning = () =>
    handleAction(async () => {
      const r = await apiClient.post(`${baseUrl}/start`);
      setActiveTab('syllabus');
      return r;
    });

  const handleCompleteLesson = (lessonId) =>
    handleAction(() => apiClient.post(`${baseUrl}/lessons/${encodeURIComponent(lessonId)}/complete`, { minutesSpent: 20 }));

  const handleToggleResource = (index) =>
    handleAction(() => apiClient.post(`${baseUrl}/resources/${index}/toggle`));

  const handleSubmitPractice = async (e) => {
    e.preventDefault();
    const res = await handleAction(() => apiClient.post(`${baseUrl}/practice`, { notes: practiceNotes }));
    if (res) setPracticeNotes('');
  };

  const handleSubmitQuiz = async (e) => {
    e.preventDefault();
    const res = await handleAction(() => apiClient.post(`${baseUrl}/quiz`, { answers: quizAnswers }));
    if (res?.quizResult) {
      setQuizResult(res.quizResult);
      if (res.quizResult.passed) {
        addToast(`Assessment passed (${res.quizResult.score}%)!`, 'success');
      } else {
        addToast(`Scored ${res.quizResult.score}%. Review mistakes and try again!`, 'error');
      }
    }
  };

  const handleMasterSkill = async (e) => {
    e.preventDefault();
    const res = await handleAction(() => apiClient.post(`${baseUrl}/master`, { evidence: masterEvidence }));
    if (res) setMasterEvidence('');
  };

  const stage = data?.masteryStage || 'AVAILABLE';
  const stageMeta = STAGE_BADGE[stage] || STAGE_BADGE.AVAILABLE;

  return (
    <div
      className="modal-backdrop"
      style={{ justifyContent: 'flex-end', alignItems: 'stretch', padding: 0 }}
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label="Skill Intelligence Panel"
    >
      <div
        className="modal-panel skill-intelligence-drawer"
        onClick={(e) => e.stopPropagation()}
        style={{
          width: 'min(700px, 100vw)',
          maxWidth: '100vw',
          height: '100vh',
          maxHeight: '100vh',
          margin: 0,
          borderRadius: 0,
          overflowY: 'auto',
          display: 'flex',
          flexDirection: 'column',
          gap: 14,
          padding: '18px 20px 28px',
        }}
      >
        {/* Top Navigation & Controls */}
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
          <button type="button" className="btn btn-sm" onClick={onClose}>
            <ArrowLeft size={14} /> Back to Skill Tree
          </button>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
            {customActions && (
              <>
                <button
                  type="button"
                  className="btn btn-sm btn-arcane"
                  disabled={Boolean(customActions.linkedMissionId)}
                  onClick={customActions.onAddToQuests}
                >
                  <BookOpen size={13} /> {customActions.linkedMissionId ? 'In Quests' : 'Add to Quests'}
                </button>
                <button type="button" className="btn btn-sm" onClick={customActions.onEdit}>
                  <Edit3 size={13} /> Edit
                </button>
                <button type="button" className="btn btn-sm btn-danger" onClick={customActions.onDelete}>
                  <Trash2 size={13} /> Delete
                </button>
              </>
            )}
            {standardActions?.onDelete && (
              <button type="button" className="btn btn-sm btn-danger" onClick={standardActions.onDelete}>
                <Trash2 size={13} /> Delete
              </button>
            )}
            <button type="button" className="btn btn-sm" onClick={onClose} aria-label="Close panel">
              <X size={14} />
            </button>
          </div>
        </div>

        {loading && (
          <div className="rpg-card" style={{ textAlign: 'center', padding: 32 }}>
            <RefreshCw size={22} style={{ marginBottom: 8 }} />
            <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>Loading Skill Intelligence...</div>
          </div>
        )}

        {error && !loading && (
          <div className="alert alert-danger" style={{ display: 'grid', gap: 8 }}>
            <span>{error}</span>
            <button type="button" className="btn btn-sm" onClick={loadIntelligence}>Retry</button>
          </div>
        )}

        {data && !loading && (
          <>
            {/* Header Banner */}
            <div className="rpg-card" style={{ padding: 16 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 10, flexWrap: 'wrap' }}>
                <div>
                  <div style={{ fontSize: 11, color: 'var(--text-secondary)', textTransform: 'uppercase', letterSpacing: 1 }}>
                    {data.category} · {data.sourceType === 'CUSTOM' ? 'Custom Skill Tree' : 'Standard Skill Tree'}
                  </div>
                  <h2 className="rpg-title" style={{ margin: '4px 0 8px', color: 'var(--cyan-accent)', fontSize: 20 }}>
                    {data.skillName}
                  </h2>
                </div>
                <span className={stageMeta.cls}>{stageMeta.label}</span>
              </div>

              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 10 }}>
                <span className="badge">{data.difficulty}</span>
                <span className="badge"><Clock size={11} /> {data.estimatedDuration}</span>
                <span className="badge badge-gold">+{data.xpReward} Mastery XP</span>
                <span className="badge badge-cyan">{data.progress?.completedLessons || 0}/{data.progress?.totalLessons || 0} Lessons</span>
                <span className="badge">Best Quiz: {data.progress?.bestQuizScore || 0}%</span>
              </div>

              {/* Mastery Progress Bar */}
              <div style={{ display: 'grid', gap: 4 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: 'var(--text-secondary)' }}>
                  <span>Mastery Progression ({stageMeta.label})</span>
                  <strong style={{ color: 'var(--cyan-accent)' }}>{data.masteryPercent}%</strong>
                </div>
                <div className="progress-track" style={{ height: 8 }}>
                  <div className="progress-fill" style={{ width: `${data.masteryPercent}%` }} />
                </div>
              </div>

              {/* Quick Interactive Actions */}
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
                {data.locked ? (
                  <div className="alert alert-warning" style={{ width: '100%', margin: 0, display: 'flex', gap: 8, alignItems: 'center' }}>
                    <Lock size={16} />
                    <span>
                      Locked: Complete prerequisite(s){' '}
                      <strong>{data.unlockRequirements?.missingPrerequisites?.join(', ')}</strong> to unlock learning.
                    </span>
                  </div>
                ) : (
                  <>
                    {stage === 'AVAILABLE' ? (
                      <button type="button" className="btn btn-cyan btn-sm" disabled={busy} onClick={handleStartLearning}>
                        <Play size={13} /> Start Learning
                      </button>
                    ) : (
                      <button type="button" className="btn btn-cyan btn-sm" onClick={() => setActiveTab('syllabus')}>
                        <BookOpen size={13} /> Continue Learning
                      </button>
                    )}
                    <button type="button" className="btn btn-sm" onClick={() => setActiveTab('roadmap')}>
                      <Layers size={13} /> Practise
                    </button>
                    <button type="button" className="btn btn-sm btn-arcane" onClick={() => setActiveTab('quiz')}>
                      <HelpCircle size={13} /> Take Quiz
                    </button>
                    <button type="button" className="btn btn-sm" onClick={() => setActiveTab('quiz')}>
                      <Award size={13} /> Test Mastery
                    </button>
                  </>
                )}
              </div>
            </div>

            {/* Section Tabs */}
            <div className="tabs" style={{ marginBottom: 0 }}>
              {TABS.map((t) => {
                const Icon = t.icon;
                return (
                  <button
                    key={t.id}
                    type="button"
                    className={`tab-btn ${activeTab === t.id ? 'active' : ''}`}
                    onClick={() => setActiveTab(t.id)}
                  >
                    <Icon size={13} /> {t.label}
                  </button>
                );
              })}
            </div>

            {/* TAB 1: OVERVIEW & PREREQUISITES */}
            {activeTab === 'overview' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div className="rpg-card" style={{ display: 'grid', gap: 10, fontSize: 13 }}>
                  <div>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Description</strong>
                    <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)' }}>{data.description}</p>
                  </div>
                  <div>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Real-World Importance</strong>
                    <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)' }}>{data.realWorldImportance}</p>
                  </div>
                  <div>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Why Learn This?</strong>
                    <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)' }}>{data.whyLearnIt}</p>
                  </div>
                  <div>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Practical Applications</strong>
                    <ul style={{ margin: '4px 0 0', paddingLeft: 18, color: 'var(--text-secondary)' }}>
                      {(data.practicalApplications || []).map((app, i) => <li key={i}>{app}</li>)}
                    </ul>
                  </div>
                  <div>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Expected Learning Outcomes</strong>
                    <ul style={{ margin: '4px 0 0', paddingLeft: 18, color: 'var(--text-secondary)' }}>
                      {(data.expectedOutcomes || []).map((o, i) => <li key={i}>{o}</li>)}
                    </ul>
                  </div>
                </div>

                {/* Prerequisites & Unlock Requirements */}
                <div className="rpg-card" style={{ display: 'grid', gap: 10, fontSize: 13 }}>
                  <strong style={{ color: 'var(--gold-bright)' }}>Prerequisites & Background</strong>
                  <p style={{ margin: 0, color: 'var(--text-secondary)' }}>{data.recommendedBackground}</p>
                  {data.prerequisites?.length > 0 && (
                    <div style={{ display: 'grid', gap: 6 }}>
                      {data.prerequisites.map((p) => (
                        <button
                          key={p.codeOrNodeId}
                          type="button"
                          className="btn btn-sm"
                          style={{ justifyContent: 'space-between', width: '100%' }}
                          onClick={() => onNavigateSkill?.(p)}
                        >
                          <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                            {p.satisfied ? <CheckCircle2 size={14} color="#32D69A" /> : <Lock size={14} color="#E8B84A" />}
                            {p.name} ({p.satisfied ? 'Completed' : 'Required — Jump to Node'})
                          </span>
                          <ChevronRight size={14} />
                        </button>
                      ))}
                    </div>
                  )}

                  <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: 10 }}>
                    <strong style={{ color: 'var(--cyan-accent)' }}>Mastery Unlock Checklist</strong>
                    <ul style={{ margin: '6px 0 0', paddingLeft: 18, color: 'var(--text-secondary)' }}>
                      <li>
                        Lessons completed: <strong>{data.unlockRequirements?.completedLessons}</strong> / {data.unlockRequirements?.requiredLessons} required
                      </li>
                      <li>
                        Assessment best score: <strong>{data.unlockRequirements?.bestQuizScore}%</strong> / {data.unlockRequirements?.requiredQuizScore}% required
                      </li>
                      <li>
                        Practical challenge evidence: <strong>{data.unlockRequirements?.projectCompleted ? 'Submitted' : 'Pending'}</strong>
                      </li>
                    </ul>
                  </div>
                </div>
              </div>
            )}

            {/* TAB 2: SYLLABUS & LESSONS */}
            {activeTab === 'syllabus' && (
              <div style={{ display: 'grid', gap: 12 }}>
                {(data.modules || []).map((mod) => (
                  <div key={mod.moduleId} className="rpg-card" style={{ display: 'grid', gap: 10 }}>
                    <div>
                      <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>{mod.title}</strong>
                      <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>{mod.summary}</div>
                    </div>

                    {(mod.lessons || []).map((lesson) => {
                      const isOpen = openLessonId === lesson.lessonId;
                      const selectedCheck = knowledgeChecks[lesson.lessonId];
                      return (
                        <div
                          key={lesson.lessonId}
                          style={{
                            border: '1px solid var(--border-subtle)',
                            borderRadius: 10,
                            padding: 12,
                            display: 'grid',
                            gap: 10,
                          }}
                        >
                          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                            <button
                              type="button"
                              className="btn btn-sm"
                              style={{ flex: 1, justifyContent: 'space-between', textAlign: 'left' }}
                              onClick={() => setOpenLessonId(isOpen ? null : lesson.lessonId)}
                            >
                              <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                                {lesson.completed ? <CheckCircle2 size={14} color="#32D69A" /> : <BookOpen size={14} />}
                                {lesson.title} ({lesson.durationMinutes} min)
                              </span>
                              <ChevronRight size={14} style={{ transform: isOpen ? 'rotate(90deg)' : 'none', transition: 'transform 0.15s' }} />
                            </button>
                            {!data.locked && (
                              <button
                                type="button"
                                className={`btn btn-sm ${lesson.completed ? '' : 'btn-cyan'}`}
                                disabled={busy || lesson.completed}
                                onClick={() => handleCompleteLesson(lesson.lessonId)}
                              >
                                {lesson.completed ? 'Completed' : 'Mark Lesson Complete (+10 XP)'}
                              </button>
                            )}
                          </div>

                          {isOpen && (
                            <div style={{ display: 'grid', gap: 10, fontSize: 13, paddingTop: 6, borderTop: '1px solid var(--border-subtle)' }}>
                              <div>
                                <strong style={{ color: 'var(--cyan-accent)' }}>Clear Explanation</strong>
                                <p style={{ margin: '4px 0 0', color: 'var(--text-secondary)' }}>{lesson.explanation}</p>
                              </div>
                              <div>
                                <strong>Subtopics & Important Points</strong>
                                <ul style={{ margin: '4px 0 0', paddingLeft: 18, color: 'var(--text-secondary)' }}>
                                  {(lesson.subtopics || []).map((s, idx) => <li key={idx}>{s}</li>)}
                                  {(lesson.keyConcepts || []).map((k, idx) => <li key={`k-${idx}`}>{k}</li>)}
                                </ul>
                              </div>
                              {lesson.definitions?.length > 0 && (
                                <div>
                                  <strong>Key Definitions</strong>
                                  <div style={{ display: 'grid', gap: 4, marginTop: 4 }}>
                                    {lesson.definitions.map((d, idx) => (
                                      <div key={idx} style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                                        <strong>{d.term}:</strong> {d.definition}
                                      </div>
                                    ))}
                                  </div>
                                </div>
                              )}
                              <div>
                                <strong>Worked Examples</strong>
                                <ul style={{ margin: '4px 0 0', paddingLeft: 18, color: 'var(--text-secondary)' }}>
                                  {(lesson.examples || []).map((ex, idx) => <li key={idx}>{ex}</li>)}
                                </ul>
                              </div>
                              <div className="alert alert-info" style={{ margin: 0 }}>
                                <strong>Practical Exercise:</strong> {lesson.practicalExercise}
                              </div>
                              {lesson.knowledgeCheck && (
                                <div style={{ display: 'grid', gap: 6 }}>
                                  <strong>Quick Knowledge Check: {lesson.knowledgeCheck.question}</strong>
                                  {(lesson.knowledgeCheck.options || []).map((opt, idx) => (
                                    <button
                                      key={idx}
                                      type="button"
                                      className={`btn btn-sm ${selectedCheck === idx ? 'btn-arcane' : ''}`}
                                      style={{ justifyContent: 'flex-start', textAlign: 'left' }}
                                      onClick={() => setKnowledgeChecks((prev) => ({ ...prev, [lesson.lessonId]: idx }))}
                                    >
                                      {opt}
                                    </button>
                                  ))}
                                  {selectedCheck !== undefined && (
                                    <div className={`alert ${selectedCheck === lesson.knowledgeCheck.correctIndex ? 'alert-success' : 'alert-warning'}`} style={{ margin: 0 }}>
                                      {selectedCheck === lesson.knowledgeCheck.correctIndex ? 'Correct! ' : 'Not quite — '}
                                      {lesson.knowledgeCheck.explanation}
                                    </div>
                                  )}
                                </div>
                              )}
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                ))}
              </div>
            )}

            {/* TAB 3: 8-STEP ROADMAP & PRACTICE */}
            {activeTab === 'roadmap' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div className="rpg-card" style={{ display: 'grid', gap: 10 }}>
                  <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>8-Step Learning Roadmap</strong>
                  <div style={{ display: 'grid', gap: 8 }}>
                    {(data.roadmap || []).map((step) => (
                      <div
                        key={step.stepNumber}
                        style={{
                          display: 'flex',
                          gap: 10,
                          alignItems: 'flex-start',
                          padding: 10,
                          borderRadius: 8,
                          border: '1px solid var(--border-subtle)',
                        }}
                      >
                        <span className={`badge ${step.status === 'COMPLETED' ? 'badge-emerald' : step.status === 'IN_PROGRESS' ? 'badge-cyan' : ''}`}>
                          Step {step.stepNumber}
                        </span>
                        <div style={{ fontSize: 13 }}>
                          <strong>{step.title}</strong>
                          <div style={{ color: 'var(--text-secondary)', fontSize: 12, marginTop: 2 }}>{step.description}</div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Independent Practice Log */}
                <div className="rpg-card" style={{ display: 'grid', gap: 8 }}>
                  <strong style={{ color: 'var(--gold-bright)', fontSize: 14 }}>
                    Guided & Independent Practice (Attempts: {data.progress?.practiceAttempts || 0})
                  </strong>
                  <p style={{ margin: 0, fontSize: 12.5, color: 'var(--text-secondary)' }}>
                    Record what you practiced independently, mistakes discovered, or drills completed.
                  </p>
                  {!data.locked && (
                    <form onSubmit={handleSubmitPractice} style={{ display: 'grid', gap: 8 }}>
                      <textarea
                        className="textarea"
                        required
                        minLength={8}
                        placeholder="Describe your practice session (min 8 chars)..."
                        value={practiceNotes}
                        onChange={(e) => setPracticeNotes(e.target.value)}
                      />
                      <button type="submit" className="btn btn-cyan btn-sm" disabled={busy}>
                        Record Practice Session
                      </button>
                    </form>
                  )}
                </div>
              </div>
            )}

            {/* TAB 4: QUIZ, REVIEW MISTAKES & MASTERY */}
            {activeTab === 'quiz' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div className="rpg-card" style={{ display: 'grid', gap: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                    <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>
                      Skill Assessment Quiz (Required: {data.unlockRequirements?.requiredQuizScore}%+)
                    </strong>
                    {data.progress?.wrongQuestionIds?.length > 0 && (
                      <button
                        type="button"
                        className="btn btn-sm"
                        onClick={() => setShowMistakesOnly((v) => !v)}
                      >
                        {showMistakesOnly ? 'Show All Questions' : `Review Mistakes (${data.progress.wrongQuestionIds.length})`}
                      </button>
                    )}
                  </div>

                  <form onSubmit={handleSubmitQuiz} style={{ display: 'grid', gap: 12 }}>
                    {(data.quizQuestions || [])
                      .filter((q) => !showMistakesOnly || data.progress?.wrongQuestionIds?.includes(q.id))
                      .map((q, qIdx) => (
                        <div key={q.id} style={{ display: 'grid', gap: 6, paddingBottom: 10, borderBottom: '1px solid var(--border-subtle)' }}>
                          <div style={{ fontSize: 13, fontWeight: 600 }}>
                            {qIdx + 1}. {q.question}
                          </div>
                          {(q.options || []).map((opt, oIdx) => (
                            <label key={oIdx} style={{ display: 'flex', gap: 8, alignItems: 'center', fontSize: 12.5, cursor: 'pointer', color: 'var(--text-secondary)' }}>
                              <input
                                type="radio"
                                name={`quiz-${q.id}`}
                                checked={quizAnswers[q.id] === oIdx}
                                onChange={() => setQuizAnswers((prev) => ({ ...prev, [q.id]: oIdx }))}
                              />
                              <span>{opt}</span>
                            </label>
                          ))}
                        </div>
                      ))}

                    {!data.locked && (
                      <button type="submit" className="btn btn-arcane" disabled={busy}>
                        <Target size={14} /> Submit Assessment (+15 XP on First Pass)
                      </button>
                    )}
                  </form>

                  {quizResult && (
                    <div className={`alert ${quizResult.passed ? 'alert-success' : 'alert-warning'}`} style={{ margin: 0, display: 'grid', gap: 6 }}>
                      <strong>
                        Score: {quizResult.score}% ({quizResult.correct}/{quizResult.total} correct) — {quizResult.passed ? 'PASSED' : 'NEEDS REVIEW'}
                      </strong>
                      {quizResult.reviewItems?.length > 0 && (
                        <ul style={{ margin: 0, paddingLeft: 18 }}>
                          {quizResult.reviewItems.map((item) => (
                            <li key={item.id}>
                              <strong>{item.question}</strong>: {item.explanation}
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>
                  )}
                </div>

                {/* Practical Challenge & Demonstrate Mastery */}
                <div className="rpg-card" style={{ display: 'grid', gap: 8 }}>
                  <strong style={{ color: 'var(--gold-bright)', fontSize: 14 }}>
                    Practical Challenge & Mastery Verification
                  </strong>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                    <strong>Challenge:</strong> {data.practicalChallenge}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                    <strong>Criteria:</strong> {data.assessmentCriteria}
                  </div>

                  {stage === 'MASTERED' ? (
                    <div className="alert alert-success" style={{ margin: 0 }}>
                      Mastered! Evidence: {data.progress?.challengeEvidence || 'Verified'}
                    </div>
                  ) : !data.locked && (
                    <form onSubmit={handleMasterSkill} style={{ display: 'grid', gap: 8 }}>
                      <textarea
                        className="textarea"
                        required
                        minLength={8}
                        placeholder="Submit practical project/challenge evidence (notes, repo link, summary, min 8 chars)..."
                        value={masterEvidence}
                        onChange={(e) => setMasterEvidence(e.target.value)}
                      />
                      <button
                        type="submit"
                        className="btn btn-cyan"
                        disabled={busy || !data.unlockRequirements?.canMaster}
                      >
                        <ShieldCheck size={14} /> Demonstrate Mastery & Claim +{data.xpReward} XP
                      </button>
                      {!data.unlockRequirements?.canMaster && (
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                          Complete {data.unlockRequirements?.requiredLessons} lessons and score {data.unlockRequirements?.requiredQuizScore}%+ on the assessment to unlock Mastery verification.
                        </div>
                      )}
                    </form>
                  )}
                </div>
              </div>
            )}

            {/* TAB 5: RESOURCES */}
            {activeTab === 'resources' && (
              <div className="rpg-card" style={{ display: 'grid', gap: 10 }}>
                <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>Recommended Study Resources</strong>
                {(data.resources || []).map((res) => (
                  <div
                    key={res.index}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      gap: 10,
                      padding: 10,
                      borderRadius: 8,
                      border: '1px solid var(--border-subtle)',
                    }}
                  >
                    <div style={{ fontSize: 13 }}>
                      <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                        <strong>{res.title}</strong>
                        <span className="badge">{res.type}</span>
                      </div>
                      <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>{res.description}</div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 2 }}>{res.searchHint}</div>
                    </div>
                    <button
                      type="button"
                      className={`btn btn-sm ${res.completed ? 'btn-cyan' : ''}`}
                      disabled={busy}
                      onClick={() => handleToggleResource(res.index)}
                    >
                      {res.completed ? 'Studied' : 'Mark Studied'}
                    </button>
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
