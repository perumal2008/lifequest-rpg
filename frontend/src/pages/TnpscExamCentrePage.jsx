import React, { useEffect, useMemo, useState } from 'react';
import { createPortal } from 'react-dom';
import {
  AlertTriangle,
  ArrowLeft,
  Award,
  BookOpen,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Flag,
  GraduationCap,
  Languages,
  Play,
  RotateCcw,
  Sparkles,
  Target,
  XCircle,
} from 'lucide-react';
import AppShell from '../components/AppShell';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const PALETTE_STYLE = {
  NOT_VISITED: { bg: 'rgba(148, 163, 184, 0.14)', border: 'var(--border-subtle)', color: 'var(--text-secondary)' },
  NOT_ANSWERED: { bg: 'rgba(239, 68, 68, 0.18)', border: '#EF4444', color: '#FCA5A5' },
  ANSWERED: { bg: 'rgba(16, 185, 129, 0.22)', border: '#10B981', color: '#34D399' },
  MARKED_FOR_REVIEW: { bg: 'rgba(139, 92, 246, 0.25)', border: '#8B5CF6', color: '#C4B5FD' },
  ANSWERED_AND_MARKED: { bg: 'rgba(6, 182, 212, 0.25)', border: '#06B6D4', color: '#67E8F9' },
};

function formatTimer(totalSec) {
  const s = Math.max(0, Math.floor(totalSec || 0));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const rem = s % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
}

export default function TnpscExamCentrePage() {
  const { addToast } = useToast();
  const { refreshGameHud } = useGameUi();

  const [view, setView] = useState('LANDING'); // LANDING | EXAM | RESULT
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  // Landing state
  const [overview, setOverview] = useState(null);
  const [activeGroup, setActiveGroup] = useState('GROUP_4');
  const [paperLangMap, setPaperLangMap] = useState({});
  const [mockLang, setMockLang] = useState('EN');

  // Syllabus, AI & Weak Topic state
  const [syllabus, setSyllabus] = useState(null);
  const [performance, setPerformance] = useState(null);
  const [aiTopic, setAiTopic] = useState('Indus Valley Civilization');
  const [aiSubject, setAiSubject] = useState('General Studies');
  const [aiDifficulty, setAiDifficulty] = useState('MEDIUM');
  const [aiLanguage, setAiLanguage] = useState('EN');
  const [aiCount, setAiCount] = useState(10);
  const [quizGenError, setQuizGenError] = useState('');

  // Active Session state
  const [sessionData, setSessionData] = useState(null);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [remainingSeconds, setRemainingSeconds] = useState(0);
  const [practiceFeedback, setPracticeFeedback] = useState(null);
  const [showSubmitModal, setShowSubmitModal] = useState(false);
  const [showMobilePalette, setShowMobilePalette] = useState(false);

  // Result state
  const [resultData, setResultData] = useState(null);
  const [reviewFilter, setReviewFilter] = useState('ALL');

  const loadOverview = async () => {
    setLoading(true);
    setError('');
    try {
      const [examRes, sylRes, perfRes] = await Promise.all([
        apiClient.get('/tnpsc/exams'),
        apiClient.get('/tnpsc/syllabus').catch(() => ({ data: null })),
        apiClient.get('/tnpsc/performance').catch(() => ({ data: null })),
      ]);
      setOverview(examRes.data);
      if (sylRes?.data) setSyllabus(sylRes.data);
      if (perfRes?.data) setPerformance(perfRes.data);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOverview();
  }, []);

  // Lock background scroll when mobile palette or submission modal is open
  useEffect(() => {
    if (showMobilePalette || showSubmitModal) {
      const prev = document.body.style.overflow;
      document.body.style.overflow = 'hidden';
      return () => { document.body.style.overflow = prev; };
    }
    return undefined;
  }, [showMobilePalette, showSubmitModal]);

  // Countdown timer in EXAM mode
  useEffect(() => {
    if (view !== 'EXAM' || sessionData?.session?.mode !== 'EXAM' || sessionData?.session?.status !== 'IN_PROGRESS') {
      return undefined;
    }
    const id = setInterval(() => {
      setRemainingSeconds((prev) => {
        if (prev <= 1) {
          clearInterval(id);
          handleConfirmSubmit(true);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [view, sessionData?.session?.id, sessionData?.session?.mode, sessionData?.session?.status]);

  const startSession = async (payload) => {
    setBusy(true);
    try {
      const res = await apiClient.post('/tnpsc/sessions', payload);
      setSessionData(res.data);
      setCurrentIdx(res.data.session?.currentQuestionIndex || 0);
      setRemainingSeconds(res.data.remainingSeconds || 0);
      setPracticeFeedback(null);
      setShowSubmitModal(false);
      setView('EXAM');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const resumeSession = async (sessionId) => {
    setBusy(true);
    try {
      const res = await apiClient.get(`/tnpsc/sessions/${encodeURIComponent(sessionId)}`);
      if (res.data?.session?.status !== 'IN_PROGRESS') {
        await openResult(sessionId);
        return;
      }
      setSessionData(res.data);
      setCurrentIdx(res.data.session?.currentQuestionIndex || 0);
      setRemainingSeconds(res.data.remainingSeconds || 0);
      setPracticeFeedback(null);
      setView('EXAM');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const startGeneratedQuiz = async (quizMode, overrides = {}) => {
    setBusy(true);
    setQuizGenError('');
    try {
      const res = await apiClient.post('/tnpsc/quiz/generate', {
        quizMode,
        examGroup: activeGroup,
        subject: overrides.subject ?? aiSubject,
        topic: overrides.topic ?? aiTopic,
        difficulty: aiDifficulty,
        language: aiLanguage,
        count: Number(aiCount),
      });
      setSessionData(res.data);
      setCurrentIdx(res.data.session?.currentQuestionIndex || 0);
      setRemainingSeconds(res.data.remainingSeconds || 0);
      setPracticeFeedback(null);
      setShowSubmitModal(false);
      setView('EXAM');
    } catch (err) {
      const msg = extractErrorMessage(err);
      setQuizGenError(msg);
      addToast(msg, 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleGenerateAiPractice = async (e) => {
    e.preventDefault();
    await startGeneratedQuiz('AI_QUIZ');
  };

  const switchSessionLanguage = async (lang) => {
    if (!sessionData?.session?.id) return;
    setBusy(true);
    try {
      const res = await apiClient.get(`/tnpsc/sessions/${encodeURIComponent(sessionData.session.id)}?language=${lang}`);
      setSessionData(res.data);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const questions = sessionData?.questions || [];
  const answersMap = sessionData?.answers || {};
  const currentQ = questions[currentIdx];
  const currentAns = currentQ ? answersMap[currentQ.questionId] : null;

  const persistAnswer = async (questionId, selectedOptionIndex, nextIdx = currentIdx) => {
    if (!sessionData?.session?.id) return;
    try {
      const res = await apiClient.post(`/tnpsc/sessions/${encodeURIComponent(sessionData.session.id)}/answers`, {
        questionId,
        selectedOptionIndex,
        currentQuestionIndex: nextIdx,
      });
      setSessionData((prev) => ({
        ...prev,
        answers: {
          ...prev.answers,
          [questionId]: res.data.answer,
        },
      }));
      if (res.data.practiceFeedback) {
        setPracticeFeedback(res.data.practiceFeedback);
      } else if (selectedOptionIndex === null) {
        setPracticeFeedback(null);
      }
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleSelectOption = (optIdx) => {
    if (!currentQ) return;
    persistAnswer(currentQ.questionId, optIdx, currentIdx);
  };

  const handleClearResponse = () => {
    if (!currentQ) return;
    persistAnswer(currentQ.questionId, null, currentIdx);
  };

  const handleToggleReview = async () => {
    if (!currentQ || !sessionData?.session?.id) return;
    const nextMarked = !currentAns?.markedForReview;
    try {
      const res = await apiClient.post(`/tnpsc/sessions/${encodeURIComponent(sessionData.session.id)}/review`, {
        questionId: currentQ.questionId,
        markedForReview: nextMarked,
      });
      setSessionData((prev) => ({
        ...prev,
        answers: {
          ...prev.answers,
          [currentQ.questionId]: res.data.answer,
        },
      }));
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const goToQuestion = (idx) => {
    if (idx < 0 || idx >= questions.length) return;
    setCurrentIdx(idx);
    setPracticeFeedback(null);
    setShowMobilePalette(false);
    const targetQ = questions[idx];
    if (targetQ && !answersMap[targetQ.questionId]?.visited) {
      persistAnswer(targetQ.questionId, answersMap[targetQ.questionId]?.selectedOptionIndex ?? null, idx);
    }
  };

  const handleConfirmSubmit = async (auto = false) => {
    if (!sessionData?.session?.id || busy) return;
    setBusy(true);
    try {
      const res = await apiClient.post(`/tnpsc/sessions/${encodeURIComponent(sessionData.session.id)}/submit`);
      setResultData(res.data);
      setShowSubmitModal(false);
      setView('RESULT');
      refreshGameHud?.();
      loadOverview();
      addToast(auto ? 'Time expired! Examination auto-submitted.' : 'Examination submitted and scored!', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const openResult = async (id) => {
    setBusy(true);
    try {
      const res = await apiClient.get(`/tnpsc/results/${encodeURIComponent(id)}`);
      setResultData(res.data);
      setView('RESULT');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleReportQuestion = async () => {
    if (!currentQ) return;
    try {
      await apiClient.post('/tnpsc/reports', {
        questionId: currentQ.questionId,
        sessionId: sessionData?.session?.id,
        reason: 'USER_FLAGGED_FOR_REVIEW',
        details: `Reported from ${sessionData?.session?.mode || 'EXAM'} view`,
      });
      addToast('Question flagged for review. Thank you!', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const summaryCounts = useMemo(() => {
    const vals = Object.values(answersMap);
    const answered = vals.filter((a) => a.selectedOptionIndex !== null && a.selectedOptionIndex !== undefined).length;
    const marked = vals.filter((a) => a.markedForReview).length;
    const total = questions.length;
    return { total, answered, unanswered: Math.max(0, total - answered), marked };
  }, [answersMap, questions.length]);

  const filteredPapers = useMemo(() => {
    return (overview?.papers || []).filter((p) => p.examGroup === activeGroup);
  }, [overview, activeGroup]);

  const activeTemplate = useMemo(() => {
    return (overview?.templates || []).find((t) => t.examGroup === activeGroup);
  }, [overview, activeGroup]);

  if (loading && !overview) {
    return (
      <AppShell title="TNPSC Exam Centre">
        <PageLoading cards={4} />
      </AppShell>
    );
  }

  if (error && !overview) {
    return (
      <AppShell title="TNPSC Exam Centre">
        <ConnectionError message={error} onRetry={loadOverview} />
      </AppShell>
    );
  }

  return (
    <AppShell title="TNPSC Exam Centre" hideRightPanel={view === 'EXAM'}>
      {/* ==================== LANDING VIEW ==================== */}
      {view === 'LANDING' && overview && (
        <div style={{ display: 'grid', gap: 16 }}>
          <div className="rpg-card arcane-frame">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
              <div>
                <h2 className="rpg-title" style={{ margin: 0, color: 'var(--cyan-accent)', display: 'flex', alignItems: 'center', gap: 8 }}>
                  <GraduationCap size={22} /> TNPSC Exam Centre
                </h2>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 4 }}>
                  TNPSC மாதிரி தேர்வு & Previous-Year Practice Engine (Group 1, 2, 2A, 4 & Others)
                </div>
              </div>
              <span className="badge badge-cyan">Server-Authoritative Timer</span>
            </div>

            {/* Exam Group Tabs */}
            <div className="tabs" style={{ marginTop: 12 }}>
              {(overview.groups || []).map((g) => (
                <button
                  key={g.code}
                  type="button"
                  className={`tab-btn ${activeGroup === g.code ? 'active' : ''}`}
                  onClick={() => setActiveGroup(g.code)}
                >
                  {g.label}
                </button>
              ))}
            </div>

            {/* Full Mock Test Card */}
            {activeTemplate && (
              <div
                className="rpg-card"
                style={{
                  marginTop: 12,
                  border: '1px solid rgba(36, 206, 255, 0.4)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                  gap: 12,
                }}
              >
                <div style={{ display: 'grid', gap: 6 }}>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <strong style={{ fontSize: 16, color: 'var(--cyan-accent)' }}>{activeTemplate.title}</strong>
                    <span className="badge badge-gold">{activeTemplate.questionCount} Qs</span>
                    <span className="badge"><Clock size={12} /> {activeTemplate.durationMinutes} mins</span>
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>{activeTemplate.description}</div>
                </div>
                <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                  <div className="tabs" style={{ margin: 0 }}>
                    <button type="button" className={`tab-btn ${mockLang === 'TA' ? 'active' : ''}`} onClick={() => setMockLang('TA')}>தமிழ்</button>
                    <button type="button" className={`tab-btn ${mockLang === 'EN' ? 'active' : ''}`} onClick={() => setMockLang('EN')}>English</button>
                  </div>
                  <button
                    type="button"
                    className="btn btn-sm"
                    disabled={busy}
                    onClick={() => startSession({ mode: 'PRACTICE', templateId: activeTemplate.templateCode, language: mockLang })}
                  >
                    <BookOpen size={14} /> Practice
                  </button>
                  <button
                    type="button"
                    className="btn btn-cyan btn-sm"
                    disabled={busy}
                    onClick={() => startSession({ mode: 'EXAM', templateId: activeTemplate.templateCode, language: mockLang })}
                  >
                    <Play size={14} /> Start Full Mock Test
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Resumable Active Sessions */}
          {overview.activeSessions?.length > 0 && (
            <div className="rpg-card">
              <strong style={{ color: 'var(--gold-bright)', fontSize: 14 }}>Resume Interrupted Examination</strong>
              <div style={{ display: 'grid', gap: 8, marginTop: 10 }}>
                {overview.activeSessions.map((s) => (
                  <div key={s.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: 10, border: '1px solid var(--border-subtle)', borderRadius: 8 }}>
                    <div style={{ fontSize: 13 }}>
                      <strong>{s.title}</strong> ({s.mode} · {s.totalQuestions} Qs)
                    </div>
                    <button type="button" className="btn btn-sm btn-cyan" onClick={() => resumeSession(s.id)}>
                      Resume
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Previous Year Papers */}
          <div className="rpg-card">
            <div className="card-header">
              <h3 className="rpg-title" style={{ margin: 0, fontSize: 16, color: 'var(--cyan-accent)' }}>
                Previous-Year Question Papers ({filteredPapers.length} Available)
              </h3>
            </div>
            <div className="grid-2" style={{ gap: 12, marginTop: 10 }}>
              {filteredPapers.map((p) => {
                const selectedLang = paperLangMap[p.paperCode] || (p.languagesAvailable?.[0] || 'EN');
                return (
                  <div key={p.paperCode} className="rpg-card" style={{ display: 'grid', gap: 8 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                      <div>
                        <strong style={{ fontSize: 14 }}>{p.year} Previous Year Question Test</strong>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{p.titleTamil || p.title}</div>
                      </div>
                      <span className="badge badge-cyan">{p.questionCount} Qs</span>
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                      <div style={{ display: 'flex', gap: 4 }}>
                        {(p.languagesAvailable || ['EN']).map((lng) => (
                          <button
                            key={lng}
                            type="button"
                            className={`btn btn-sm ${selectedLang === lng ? 'btn-arcane' : ''}`}
                            onClick={() => setPaperLangMap((prev) => ({ ...prev, [p.paperCode]: lng }))}
                          >
                            {lng === 'TA' ? 'தமிழ்' : 'English'}
                          </button>
                        ))}
                      </div>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="btn btn-sm"
                          disabled={busy}
                          onClick={() => startSession({ mode: 'PRACTICE', paperId: p.paperCode, language: selectedLang })}
                        >
                          Practice →
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-cyan"
                          disabled={busy}
                          onClick={() => startSession({ mode: 'EXAM', paperId: p.paperCode, language: selectedLang })}
                        >
                          Test →
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Topic-Wise Practice & Gemini AI Quiz Generator */}
          <div className="rpg-card">
            <h3 className="rpg-title" style={{ margin: '0 0 8px', fontSize: 16, color: 'var(--arcane-400)', display: 'flex', alignItems: 'center', gap: 8 }}>
              <Sparkles size={17} /> Syllabus Topic Practice & AI Quiz Engine
            </h3>
            <p style={{ margin: '0 0 12px', fontSize: 12.5, color: 'var(--text-secondary)' }}>
              Select an official TNPSC syllabus topic. Every quiz enforces unique learning objectives, excludes already-seen questions, and never duplicates questions.
            </p>
            {quizGenError && (
              <div className="alert alert-warning" style={{ marginBottom: 10 }}>
                {quizGenError}
              </div>
            )}
            <form onSubmit={handleGenerateAiPractice} className="grid-3" style={{ gap: 10 }}>
              <select
                className="select"
                value={aiSubject}
                onChange={(e) => {
                  const nextSubj = e.target.value;
                  setAiSubject(nextSubj);
                  const firstTopic = syllabus?.subjects?.find((s) => s.subject === nextSubj)?.units?.[0]?.topics?.[0]?.topic;
                  if (firstTopic) setAiTopic(firstTopic);
                }}
              >
                {(syllabus?.subjects || [
                  { subject: 'General Studies' },
                  { subject: 'Aptitude and Mental Ability' },
                  { subject: 'General Tamil' },
                  { subject: 'General English' },
                ]).map((s) => (
                  <option key={s.subject} value={s.subject}>{s.subject}</option>
                ))}
              </select>

              <select className="select" value={aiTopic} onChange={(e) => setAiTopic(e.target.value)}>
                {(syllabus?.subjects?.find((s) => s.subject === aiSubject)?.units?.flatMap((u) => u.topics || []) || [
                  { topic: 'Indus Valley Civilization' },
                  { topic: 'Indian Constitution & Governance' },
                  { topic: 'Simplification & Percentage' },
                ]).map((t) => (
                  <option key={t.topic} value={t.topic}>{t.topic}</option>
                ))}
              </select>

              <select className="select" value={aiDifficulty} onChange={(e) => setAiDifficulty(e.target.value)}>
                <option value="EASY">Difficulty: Easy</option>
                <option value="MEDIUM">Difficulty: Medium</option>
                <option value="HARD">Difficulty: Hard</option>
              </select>

              <select className="select" value={aiLanguage} onChange={(e) => setAiLanguage(e.target.value)}>
                <option value="EN">Language: English</option>
                <option value="TA">Language: தமிழ் (Tamil)</option>
              </select>

              <select className="select" value={aiCount} onChange={(e) => setAiCount(e.target.value)}>
                <option value={5}>5 Distinct Questions</option>
                <option value={10}>10 Distinct Questions</option>
                <option value={15}>15 Distinct Questions</option>
                <option value={20}>20 Distinct Questions</option>
              </select>

              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn btn-cyan"
                  style={{ flex: 1 }}
                  disabled={busy}
                  onClick={() => startGeneratedQuiz('TOPIC_PRACTICE')}
                >
                  <BookOpen size={14} /> Topic Practice
                </button>
                <button type="submit" className="btn btn-arcane" style={{ flex: 1 }} disabled={busy}>
                  <Sparkles size={14} /> {busy ? 'Generating...' : 'AI Quiz'}
                </button>
              </div>
            </form>
          </div>

          {/* Weak Topic Practice Analytics */}
          {performance?.weakTopics?.length > 0 && (
            <div className="rpg-card">
              <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
                <strong style={{ color: 'var(--gold-bright)', fontSize: 14 }}>Weak Topic Radar ({performance.totalQuestionsPracticed} Questions Practiced)</strong>
                <button type="button" className="btn btn-sm btn-cyan" disabled={busy} onClick={() => startGeneratedQuiz('WEAK_TOPICS')}>
                  Practice Weakest Topic
                </button>
              </div>
              <div style={{ display: 'grid', gap: 6, marginTop: 8 }}>
                {performance.weakTopics.slice(0, 4).map((wt) => (
                  <div key={`${wt.subject}-${wt.topic}`} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12.5, padding: '6px 8px', border: '1px solid var(--border-subtle)', borderRadius: 6 }}>
                    <span><strong>{wt.topic}</strong> ({wt.subject})</span>
                    <span className="badge badge-gold">{wt.accuracyPercent}% accuracy</span>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Recent Results */}
          {overview.recentResults?.length > 0 && (
            <div className="rpg-card">
              <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>Recent Exam History</strong>
              <div style={{ display: 'grid', gap: 8, marginTop: 10 }}>
                {overview.recentResults.map((r) => (
                  <div key={r.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, padding: 10, border: '1px solid var(--border-subtle)', borderRadius: 8 }}>
                    <div style={{ fontSize: 13 }}>
                      <strong>{r.title}</strong> · {r.correctCount}/{r.totalQuestions} ({r.accuracyPercent}%) · {r.totalMarks} marks
                    </div>
                    <button type="button" className="btn btn-sm" onClick={() => openResult(r.sessionId)}>
                      View Analysis
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* ==================== EXAM / PRACTICE VIEW ==================== */}
      {view === 'EXAM' && sessionData && currentQ && (
        <div style={{ display: 'grid', gap: 14 }}>
          {/* Exam Header */}
          <div className="rpg-card tnpsc-exam-header">
            <div className="tnpsc-exam-header-left">
              <button type="button" className="btn btn-sm" onClick={() => setView('LANDING')}>
                <ArrowLeft size={14} /> Exit
              </button>
              <div style={{ minWidth: 0 }}>
                <strong style={{ fontSize: 14.5, color: 'var(--cyan-accent)', display: 'block', wordBreak: 'break-word' }}>{sessionData.session.title}</strong>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  Progress: {summaryCounts.answered}/{summaryCounts.total} Answered
                </div>
              </div>
            </div>

            <div className="tnpsc-exam-header-actions">
              {sessionData.session.mode === 'EXAM' ? (
                <span className="badge badge-gold" style={{ fontSize: 13 }} data-testid="exam-timer">
                  <Clock size={14} /> {formatTimer(remainingSeconds)}
                </span>
              ) : (
                <span className="badge badge-cyan">Untimed Practice</span>
              )}

              <button
                type="button"
                className="btn btn-sm"
                disabled={busy}
                onClick={() => switchSessionLanguage(sessionData.session.language === 'TA' ? 'EN' : 'TA')}
              >
                <Languages size={14} /> {sessionData.session.language === 'TA' ? 'English' : 'தமிழ்'}
              </button>

              <button type="button" className="btn btn-sm mobile-only" onClick={() => setShowMobilePalette(true)}>
                Palette ({summaryCounts.answered}/{summaryCounts.total})
              </button>

              <button type="button" className="btn btn-cyan btn-sm" onClick={() => setShowSubmitModal(true)}>
                {sessionData.session.mode === 'EXAM' ? 'Submit Test' : 'Finish Practice'}
              </button>
            </div>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'minmax(0, 1fr) 290px', gap: 14, alignItems: 'start' }} className="tnpsc-workspace-grid">
            {/* Question Card */}
            <div className="rpg-card" style={{ display: 'grid', gap: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <span className="badge badge-cyan">Question {currentIdx + 1} / {questions.length}</span>
                  <span className="badge">{currentQ.subject}</span>
                  <span className="badge">{currentQ.topic}</span>
                  {currentQ.questionOrigin && (
                    <span className={`badge ${currentQ.questionOrigin === 'OFFICIAL_PREVIOUS_YEAR' ? 'badge-gold' : 'badge-arcane'}`}>
                      {currentQ.questionOrigin === 'OFFICIAL_PREVIOUS_YEAR'
                        ? `Official PYQ${currentQ.year ? ` ${currentQ.year}` : ''}`
                        : currentQ.questionOrigin === 'AI_GENERATED'
                          ? 'AI Practice'
                          : 'Verified Syllabus'}
                    </span>
                  )}
                </div>
                <button type="button" className="btn btn-sm" onClick={handleReportQuestion}>
                  <Flag size={13} /> Report
                </button>
              </div>

              <div style={{ fontSize: 15.5, lineHeight: 1.55, fontWeight: 500 }}>
                {currentQ.questionText}
              </div>

              <div style={{ display: 'grid', gap: 8 }}>
                {(currentQ.options || []).map((opt, idx) => {
                  const selected = currentAns?.selectedOptionIndex === idx;
                  const isPracticeRevealed = sessionData.session.mode === 'PRACTICE' && practiceFeedback;
                  const isCorrectOpt = isPracticeRevealed && practiceFeedback.correctAnswerIndex === idx;
                  const isWrongSelected = isPracticeRevealed && selected && !practiceFeedback.isCorrect;

                  let border = selected ? '1px solid var(--cyan-accent)' : '1px solid var(--border-subtle)';
                  if (isCorrectOpt) border = '1px solid #10B981';
                  else if (isWrongSelected) border = '1px solid #EF4444';

                  return (
                    <button
                      key={idx}
                      type="button"
                      className={`btn ${selected ? 'btn-arcane' : ''}`}
                      style={{
                        justifyContent: 'flex-start',
                        textAlign: 'left',
                        padding: '12px 14px',
                        border,
                        whiteSpace: 'normal',
                      }}
                      onClick={() => handleSelectOption(idx)}
                    >
                      <strong style={{ marginRight: 8 }}>{String.fromCharCode(65 + idx)}.</strong> {opt}
                    </button>
                  );
                })}
              </div>

              {/* Practice Mode Immediate Feedback & Explanation */}
              {sessionData.session.mode === 'PRACTICE' && practiceFeedback && (
                <div className={`alert ${practiceFeedback.isCorrect ? 'alert-success' : 'alert-warning'}`} style={{ display: 'grid', gap: 8, margin: 0 }}>
                  <strong>
                    {practiceFeedback.isCorrect ? '✓ Correct Answer!' : `✗ Incorrect — Correct Answer: Option ${String.fromCharCode(65 + practiceFeedback.correctAnswerIndex)}`}
                  </strong>
                  <div style={{ fontSize: 13 }}>{practiceFeedback.explanation}</div>
                  {practiceFeedback.optionExplanations?.length > 0 && (
                    <ul style={{ margin: 0, paddingLeft: 18, fontSize: 12.5 }}>
                      {practiceFeedback.optionExplanations.map((oe, i) => (
                        <li key={i}><strong>Option {String.fromCharCode(65 + i)}:</strong> {oe}</li>
                      ))}
                    </ul>
                  )}
                </div>
              )}

              {/* Bottom Question Controls */}
              <div className="tnpsc-question-controls">
                <div className="tnpsc-question-controls-group">
                  <button type="button" className="btn btn-sm" onClick={handleClearResponse}>
                    Clear Response
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${currentAns?.markedForReview ? 'btn-arcane' : ''}`}
                    onClick={handleToggleReview}
                  >
                    {currentAns?.markedForReview ? 'Marked for Review' : 'Mark for Review'}
                  </button>
                </div>

                <div className="tnpsc-question-controls-group">
                  <button type="button" className="btn btn-sm" disabled={currentIdx === 0} onClick={() => goToQuestion(currentIdx - 1)}>
                    <ChevronLeft size={14} /> Previous
                  </button>
                  <button type="button" className="btn btn-cyan btn-sm" disabled={currentIdx >= questions.length - 1} onClick={() => goToQuestion(currentIdx + 1)}>
                    Save & Next <ChevronRight size={14} />
                  </button>
                </div>
              </div>
            </div>

            {/* Desktop Question Palette (hidden on mobile <= 900px) */}
            <div className="rpg-card tnpsc-palette-desktop" style={{ display: 'grid', gap: 12 }}>
              <strong style={{ fontSize: 14, color: 'var(--cyan-accent)' }}>Question Palette</strong>

              <div className="tnpsc-palette-grid" style={{ maxHeight: 340, overflowY: 'auto' }}>
                {questions.map((q, idx) => {
                  const st = answersMap[q.questionId]?.paletteStatus || 'NOT_VISITED';
                  const pal = PALETTE_STYLE[st] || PALETTE_STYLE.NOT_VISITED;
                  const isCurrent = idx === currentIdx;
                  return (
                    <button
                      key={q.questionId}
                      type="button"
                      onClick={() => goToQuestion(idx)}
                      className="tnpsc-palette-num-btn"
                      style={{
                        background: pal.bg,
                        border: isCurrent ? '2px solid #F59E0B' : `1px solid ${pal.border}`,
                        color: pal.color,
                      }}
                    >
                      {idx + 1}
                    </button>
                  );
                })}
              </div>

              <div className="tnpsc-palette-legend">
                <span><i style={{ background: '#10B981' }} /> Answered</span>
                <span><i style={{ background: '#EF4444' }} /> Not Answered</span>
                <span><i style={{ background: '#8B5CF6' }} /> Marked for Review</span>
                <span><i style={{ background: '#06B6D4' }} /> Answered & Marked</span>
                <span><i style={{ background: '#64748B' }} /> Not Visited</span>
              </div>
            </div>
          </div>

          {/* Mobile Question Palette Bottom Sheet (portaled to body above bottom nav) */}
          {showMobilePalette && createPortal(
            <div
              className="tnpsc-palette-sheet-backdrop"
              onClick={() => setShowMobilePalette(false)}
              role="dialog"
              aria-modal="true"
              aria-label="Question Palette"
            >
              <div className="tnpsc-palette-sheet" onClick={(e) => e.stopPropagation()}>
                <div className="tnpsc-palette-sheet-head">
                  <div>
                    <strong style={{ fontSize: 15, color: 'var(--cyan-accent)' }}>Question Palette</strong>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                      {summaryCounts.answered}/{summaryCounts.total} Answered · {summaryCounts.marked} Marked
                    </div>
                  </div>
                  <button
                    type="button"
                    className="btn btn-sm"
                    onClick={() => setShowMobilePalette(false)}
                    aria-label="Close Question Palette"
                  >
                    Close
                  </button>
                </div>

                <div className="tnpsc-palette-sheet-scroll">
                  <div className="tnpsc-palette-grid">
                    {questions.map((q, idx) => {
                      const st = answersMap[q.questionId]?.paletteStatus || 'NOT_VISITED';
                      const pal = PALETTE_STYLE[st] || PALETTE_STYLE.NOT_VISITED;
                      const isCurrent = idx === currentIdx;
                      return (
                        <button
                          key={q.questionId}
                          type="button"
                          onClick={() => goToQuestion(idx)}
                          className="tnpsc-palette-num-btn"
                          style={{
                            background: pal.bg,
                            border: isCurrent ? '2px solid #F59E0B' : `1px solid ${pal.border}`,
                            color: pal.color,
                          }}
                        >
                          {idx + 1}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="tnpsc-palette-legend" style={{ paddingTop: 10, borderTop: '1px solid var(--border-subtle)' }}>
                  <span><i style={{ background: '#10B981' }} /> Answered</span>
                  <span><i style={{ background: '#EF4444' }} /> Not Answered</span>
                  <span><i style={{ background: '#8B5CF6' }} /> Marked for Review</span>
                  <span><i style={{ background: '#06B6D4' }} /> Answered & Marked</span>
                  <span><i style={{ background: '#64748B' }} /> Not Visited</span>
                </div>
              </div>
            </div>,
            document.body
          )}
        </div>
      )}

      {/* Submission Confirmation Modal */}
      {showSubmitModal && (
        <div className="modal-backdrop" onClick={() => setShowSubmitModal(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()} style={{ maxWidth: 440 }}>
            <h3 className="rpg-title" style={{ marginTop: 0, color: 'var(--cyan-accent)' }}>
              Confirm Examination Submission
            </h3>
            <div style={{ display: 'grid', gap: 8, fontSize: 13.5, marginBottom: 14 }}>
              <div>Total Questions: <strong>{summaryCounts.total}</strong></div>
              <div>Answered: <strong style={{ color: '#34D399' }}>{summaryCounts.answered}</strong></div>
              <div>Unanswered: <strong style={{ color: '#FCA5A5' }}>{summaryCounts.unanswered}</strong></div>
              <div>Marked for Review: <strong style={{ color: '#C4B5FD' }}>{summaryCounts.marked}</strong></div>
            </div>
            <div className="alert alert-warning" style={{ fontSize: 12.5 }}>
              Once submitted, this examination is permanently locked and cannot be edited.
            </div>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 12 }}>
              <button type="button" className="btn" onClick={() => setShowSubmitModal(false)}>Continue Answering</button>
              <button type="button" className="btn btn-cyan" disabled={busy} onClick={() => handleConfirmSubmit(false)}>
                Confirm & Submit
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ==================== RESULTS & ANALYTICS VIEW ==================== */}
      {view === 'RESULT' && resultData && (
        <div style={{ display: 'grid', gap: 16 }}>
          <div className="rpg-card arcane-frame">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: 10 }}>
              <div>
                <h2 className="rpg-title" style={{ margin: 0, color: 'var(--gold-bright)', display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Award size={22} /> {resultData.title} — Results
                </h2>
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 4 }}>
                  Accuracy: {resultData.accuracyPercent}% · Time Spent: {formatTimer(resultData.timeSpentSeconds)}
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn btn-sm" onClick={() => setView('LANDING')}>
                  <ArrowLeft size={14} /> Exam Centre
                </button>
                <button
                  type="button"
                  className="btn btn-cyan btn-sm"
                  onClick={() => startSession({ mode: resultData.mode || 'EXAM', examGroup: resultData.examGroup })}
                >
                  <RotateCcw size={14} /> Retry Examination
                </button>
              </div>
            </div>

            <div className="grid-4" style={{ gap: 10, marginTop: 12 }}>
              <div className="rpg-card"><div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Total Marks</div><strong style={{ fontSize: 20, color: 'var(--cyan-accent)' }}>{resultData.totalMarks}</strong></div>
              <div className="rpg-card"><div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Correct</div><strong style={{ fontSize: 20, color: '#34D399' }}>{resultData.correctCount}</strong></div>
              <div className="rpg-card"><div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Incorrect</div><strong style={{ fontSize: 20, color: '#FCA5A5' }}>{resultData.incorrectCount}</strong></div>
              <div className="rpg-card"><div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Unanswered</div><strong style={{ fontSize: 20 }}>{resultData.unansweredCount}</strong></div>
            </div>
          </div>

          {/* Subject & Topic Performance */}
          <div className="grid-2" style={{ gap: 14 }}>
            <div className="rpg-card">
              <strong style={{ color: 'var(--cyan-accent)', fontSize: 14 }}>Subject-wise Performance</strong>
              <div style={{ display: 'grid', gap: 6, marginTop: 8, fontSize: 13 }}>
                {Object.entries(resultData.subjectBreakdown || {}).map(([subj, st]) => (
                  <div key={subj} style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span>{subj}</span>
                    <strong>{st.correct}/{st.total} ({st.accuracy}%)</strong>
                  </div>
                ))}
              </div>
            </div>

            <div className="rpg-card">
              <strong style={{ color: 'var(--arcane-400)', fontSize: 14 }}>Topic-wise Performance</strong>
              <div style={{ display: 'grid', gap: 6, marginTop: 8, fontSize: 13 }}>
                {Object.entries(resultData.topicBreakdown || {}).map(([topic, st]) => (
                  <div key={topic} style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span>{topic}</span>
                    <strong>{st.correct}/{st.total} ({st.accuracy}%)</strong>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* Question Review */}
          <div className="rpg-card">
            <div className="card-header" style={{ flexWrap: 'wrap', gap: 8 }}>
              <strong style={{ fontSize: 15, color: 'var(--cyan-accent)' }}>Answer Key & Question Review</strong>
              <div className="tabs" style={{ margin: 0 }}>
                {['ALL', 'CORRECT', 'INCORRECT', 'UNANSWERED'].map((f) => (
                  <button key={f} type="button" className={`tab-btn ${reviewFilter === f ? 'active' : ''}`} onClick={() => setReviewFilter(f)}>
                    {f}
                  </button>
                ))}
              </div>
            </div>

            <div style={{ display: 'grid', gap: 10, marginTop: 12 }}>
              {(resultData.reviewItems || [])
                .filter((item) => reviewFilter === 'ALL' || item.status === reviewFilter)
                .map((item) => (
                  <div key={item.questionId} style={{ padding: 12, borderRadius: 8, border: '1px solid var(--border-subtle)', display: 'grid', gap: 6 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                      <strong>Q{item.index}. {item.questionText}</strong>
                      <span className={`badge ${item.status === 'CORRECT' ? 'badge-emerald' : item.status === 'INCORRECT' ? 'badge-danger' : ''}`}>
                        {item.status}
                      </span>
                    </div>
                    <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                      Your Answer: <strong>{item.selectedOptionIndex !== null && item.selectedOptionIndex !== undefined ? item.options?.[item.selectedOptionIndex] : 'Not Answered'}</strong>
                      {' · '}
                      Correct Answer: <strong style={{ color: '#34D399' }}>{item.options?.[item.correctAnswerIndex]}</strong>
                    </div>
                    <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                      <strong>Explanation:</strong> {item.explanation}
                    </div>
                  </div>
                ))}
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
