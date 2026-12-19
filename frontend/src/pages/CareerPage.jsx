import React, { useEffect, useState } from 'react';
import { Award, BookOpen, Briefcase, GraduationCap, MessageSquare, Plus, ShieldCheck, Target, Trash2 } from 'lucide-react';
import AppShell from '../components/AppShell';
import ReadingQuestsSection from '../components/ReadingQuestsSection';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';

const EXAM_PRESETS = [
  'TNPSC Group I', 'TNPSC Group II / IIA', 'TNPSC Group IV',
  'TNUSRB SI', 'TNUSRB Constable', 'SSC CGL', 'SSC CHSL', 'UPSC', 'RRB', 'Banking',
];

export default function CareerPage() {
  const { addToast } = useToast();
  const [tab, setTab] = useState('JOBS');
  const [profile, setProfile] = useState(null);
  const [attributes, setAttributes] = useState([]);
  const [govJobs, setGovJobs] = useState([]);
  const [govExams, setGovExams] = useState([]);
  const [academic, setAcademic] = useState({ university: 'Anna University', degree: 'B.E.', subjects: [] });

  const [jobForm, setJobForm] = useState({
    recruitmentName: '', department: '', region: 'TAMIL_NADU', board: 'TNPSC',
    applicationStartDate: '', applicationEndDate: '', qualification: '', ageLimit: '',
    vacancies: '', salary: '', officialNotificationUrl: '', eligibilityStatus: 'CHECK_REQUIRED',
    applicationStatus: 'NOT_APPLIED', verifiedOfficial: false, notes: '',
  });
  const [examForm, setExamForm] = useState({
    examName: 'TNPSC Group II / IIA', targetYear: '2026', totalTopics: 100, topicsCompleted: 0,
    revisionCount: 0, practiceQuestions: 0, correctAnswers: 0, incorrectAnswers: 0,
    mockTestCount: 0, latestMockScore: '', bestMockScore: '', mockTestRank: '',
    pyqCompleted: 0, currentAffairsCount: 0, weakAreas: '',
  });
  const [subjectDraft, setSubjectDraft] = useState({ code: '', name: '', totalUnits: 5, completedUnits: 0, internalMarks: '', semesterMarks: '' });

  const [interviewPrompt, setInterviewPrompt] = useState('');
  const [answerDraft, setAnswerDraft] = useState('');
  const [evaluation, setEvaluation] = useState('');
  const [busy, setBusy] = useState(false);

  const loadAll = async () => {
    try {
      const [pRes, aRes, jRes, eRes, acRes] = await Promise.all([
        apiClient.get('/player/profile'),
        apiClient.get('/player/attributes'),
        apiClient.get('/rpg-status/gov-jobs'),
        apiClient.get('/rpg-status/gov-exams'),
        apiClient.get('/rpg-status/academic'),
      ]);
      setProfile(pRes.data?.data?.profile);
      setAttributes(aRes.data?.data || []);
      setGovJobs(jRes.data?.data || []);
      setGovExams(eRes.data?.data || []);
      setAcademic(acRes.data?.data || { university: 'Anna University', degree: 'B.E.', subjects: [] });
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  useEffect(() => { loadAll(); }, []);

  const addGovJob = async (e) => {
    e.preventDefault();
    const nameKey = (jobForm.recruitmentName || '').trim().toLowerCase();
    const boardKey = (jobForm.board || '').trim().toLowerCase();
    const duplicateJob = govJobs.some(
      (j) => (j.recruitmentName || '').trim().toLowerCase() === nameKey
        && (j.board || '').trim().toLowerCase() === boardKey
    );
    if (duplicateJob) {
      addToast(`"${jobForm.recruitmentName.trim()}" is already added.`, 'error');
      return;
    }
    try {
      await apiClient.post('/rpg-status/gov-jobs', jobForm);
      addToast('Government recruitment tracked!', 'success');
      setJobForm({
        recruitmentName: '', department: '', region: 'TAMIL_NADU', board: 'TNPSC',
        applicationStartDate: '', applicationEndDate: '', qualification: '', ageLimit: '',
        vacancies: '', salary: '', officialNotificationUrl: '', eligibilityStatus: 'CHECK_REQUIRED',
        applicationStatus: 'NOT_APPLIED', verifiedOfficial: false, notes: '',
      });
      loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const deleteGovJob = async (id) => {
    try {
      await apiClient.delete(`/rpg-status/gov-jobs/${id}`);
      loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const addGovExam = async (e) => {
    e.preventDefault();
    const nameKey = (examForm.examName || '').trim().toLowerCase();
    const yearKey = (examForm.targetYear || '').trim().toLowerCase();
    const duplicateExam = govExams.some(
      (ex) => (ex.examName || '').trim().toLowerCase() === nameKey
        && (ex.targetYear || '').trim().toLowerCase() === yearKey
    );
    if (duplicateExam) {
      addToast(`"${examForm.examName.trim()}"${examForm.targetYear ? ` (${examForm.targetYear.trim()})` : ''} target is already added.`, 'error');
      return;
    }
    try {
      await apiClient.post('/rpg-status/gov-exams', {
        ...examForm,
        totalTopics: Number(examForm.totalTopics || 0),
        topicsCompleted: Number(examForm.topicsCompleted || 0),
        revisionCount: Number(examForm.revisionCount || 0),
        practiceQuestions: Number(examForm.practiceQuestions || 0),
        correctAnswers: Number(examForm.correctAnswers || 0),
        incorrectAnswers: Number(examForm.incorrectAnswers || 0),
        mockTestCount: Number(examForm.mockTestCount || 0),
        latestMockScore: examForm.latestMockScore ? Number(examForm.latestMockScore) : null,
        bestMockScore: examForm.bestMockScore ? Number(examForm.bestMockScore) : null,
        mockTestRank: examForm.mockTestRank ? Number(examForm.mockTestRank) : null,
        pyqCompleted: Number(examForm.pyqCompleted || 0),
        currentAffairsCount: Number(examForm.currentAffairsCount || 0),
      });
      addToast('Government exam target saved!', 'success');
      loadAll();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const saveAcademic = async (e) => {
    e.preventDefault();
    try {
      const res = await apiClient.put('/rpg-status/academic', {
        ...academic,
        cgpa: academic.cgpa ? Number(academic.cgpa) : null,
        backlogs: academic.backlogs !== '' && academic.backlogs !== undefined && academic.backlogs !== null ? Number(academic.backlogs) : null,
        attendancePercent: academic.attendancePercent ? Number(academic.attendancePercent) : null,
      });
      setAcademic(res.data?.data || academic);
      addToast('Anna University academic record saved!', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const addAcademicSubject = async () => {
    if (!subjectDraft.name.trim()) return;
    const nextSubjects = [
      ...(academic.subjects || []),
      {
        ...subjectDraft,
        totalUnits: Number(subjectDraft.totalUnits || 5),
        completedUnits: Number(subjectDraft.completedUnits || 0),
        internalMarks: subjectDraft.internalMarks ? Number(subjectDraft.internalMarks) : null,
        semesterMarks: subjectDraft.semesterMarks ? Number(subjectDraft.semesterMarks) : null,
      },
    ];
    try {
      const res = await apiClient.put('/rpg-status/academic', { ...academic, subjects: nextSubjects });
      setAcademic(res.data?.data || { ...academic, subjects: nextSubjects });
      setSubjectDraft({ code: '', name: '', totalUnits: 5, completedUnits: 0, internalMarks: '', semesterMarks: '' });
      addToast('Subject added to B.E. tracker.', 'success');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const generateMockInterview = async () => {
    setBusy(true);
    try {
      const res = await apiClient.post('/ai/generate-challenge', {
        learningMode: 'CAREER',
        topic: profile?.careerSpecialization !== 'UNKNOWN' ? profile?.careerSpecialization : 'TNPSC / Technical & HR Interview',
        difficulty: 'MEDIUM',
        hintsOnly: false,
      });
      setInterviewPrompt(res.data.data.challenge);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const evaluateInterview = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await apiClient.post('/ai/evaluate-answer', {
        learningMode: 'CAREER',
        promptOrProblem: interviewPrompt || 'Career & Gov Exam Interview',
        userSubmission: answerDraft,
        hintsOnly: false,
      });
      setEvaluation(res.data.data.evaluation);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const sortedJobs = [...govJobs].sort((a, b) => (a.region === 'TAMIL_NADU' && b.region !== 'TAMIL_NADU' ? -1 : 0));

  return (
    <AppShell title="Government Career, Exams & Anna University Hub">
      <div className="tabs" style={{ marginBottom: 14 }}>
        <button className={`tab-btn ${tab === 'JOBS' ? 'active' : ''}`} onClick={() => setTab('JOBS')}>
          <Briefcase size={14} /> Gov Jobs (TN Priority)
        </button>
        <button className={`tab-btn ${tab === 'EXAMS' ? 'active' : ''}`} onClick={() => setTab('EXAMS')}>
          <BookOpen size={14} /> Gov Exam Prep
        </button>
        <button className={`tab-btn ${tab === 'READING' ? 'active' : ''}`} onClick={() => setTab('READING')}>
          <Award size={14} /> Reading Quests (+XP)
        </button>
        <button className={`tab-btn ${tab === 'ACADEMIC' ? 'active' : ''}`} onClick={() => setTab('ACADEMIC')}>
          <GraduationCap size={14} /> Anna University B.E.
        </button>
        <button className={`tab-btn ${tab === 'INTERVIEW' ? 'active' : ''}`} onClick={() => setTab('INTERVIEW')}>
          <MessageSquare size={14} /> AI Career Mentor
        </button>
      </div>

      {tab === 'READING' && <ReadingQuestsSection />}

      {tab === 'JOBS' && (
        <div className="grid-2">
          <form className="rpg-card blue-frame" onSubmit={addGovJob}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)' }}>
                Track India / Tamil Nadu Gov Recruitment
              </h3>
              <span className="badge badge-cyan">TN Priority</span>
            </div>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field"><label>Recruitment Name</label><input className="input" required value={jobForm.recruitmentName} onChange={(e) => setJobForm({ ...jobForm, recruitmentName: e.target.value })} placeholder="e.g. TNPSC Group II / IIA 2026" /></div>
              <div className="form-field"><label>Department</label><input className="input" value={jobForm.department} onChange={(e) => setJobForm({ ...jobForm, department: e.target.value })} placeholder="e.g. Revenue / Police / PWD" /></div>
              <div className="form-field">
                <label>Priority Region</label>
                <select className="input" value={jobForm.region} onChange={(e) => setJobForm({ ...jobForm, region: e.target.value })}>
                  <option value="TAMIL_NADU">Tamil Nadu (Priority)</option>
                  <option value="CENTRAL_INDIA">Central Government (India)</option>
                </select>
              </div>
              <div className="form-field">
                <label>Recruitment Board</label>
                <select className="input" value={jobForm.board} onChange={(e) => setJobForm({ ...jobForm, board: e.target.value })}>
                  {['TNPSC', 'TNUSRB', 'TRB', 'MRB', 'UPSC', 'SSC', 'RRB', 'BANKING', 'OTHER'].map((b) => <option key={b} value={b}>{b}</option>)}
                </select>
              </div>
              <div className="form-field"><label>Application Start</label><input className="input" value={jobForm.applicationStartDate} onChange={(e) => setJobForm({ ...jobForm, applicationStartDate: e.target.value })} placeholder="YYYY-MM-DD" /></div>
              <div className="form-field"><label>Application Last Date</label><input className="input" value={jobForm.applicationEndDate} onChange={(e) => setJobForm({ ...jobForm, applicationEndDate: e.target.value })} placeholder="YYYY-MM-DD" /></div>
              <div className="form-field"><label>Qualification</label><input className="input" value={jobForm.qualification} onChange={(e) => setJobForm({ ...jobForm, qualification: e.target.value })} placeholder="e.g. B.E. / Any Degree" /></div>
              <div className="form-field"><label>Vacancies & Salary</label><input className="input" value={jobForm.vacancies} onChange={(e) => setJobForm({ ...jobForm, vacancies: e.target.value })} placeholder="e.g. 2327 posts · Level 18" /></div>
              <div className="form-field">
                <label>Eligibility Status</label>
                <select className="input" value={jobForm.eligibilityStatus} onChange={(e) => setJobForm({ ...jobForm, eligibilityStatus: e.target.value })}>
                  <option value="CHECK_REQUIRED">Check Required</option>
                  <option value="ELIGIBLE">Eligible</option>
                  <option value="NOT_ELIGIBLE">Not Eligible</option>
                </select>
              </div>
              <div className="form-field">
                <label>Application Status</label>
                <select className="input" value={jobForm.applicationStatus} onChange={(e) => setJobForm({ ...jobForm, applicationStatus: e.target.value })}>
                  <option value="NOT_APPLIED">Not Applied</option>
                  <option value="APPLIED">Applied</option>
                  <option value="ADMIT_CARD">Admit Card</option>
                  <option value="EXAM_COMPLETED">Exam Completed</option>
                  <option value="SHORTLISTED">Shortlisted</option>
                </select>
              </div>
            </div>
            <div className="form-field"><label>Official Notification URL</label><input className="input" value={jobForm.officialNotificationUrl} onChange={(e) => setJobForm({ ...jobForm, officialNotificationUrl: e.target.value })} placeholder="https://www.tnpsc.gov.in/..." /></div>
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 12.5, marginBottom: 12 }}>
              <input type="checkbox" checked={jobForm.verifiedOfficial} onChange={(e) => setJobForm({ ...jobForm, verifiedOfficial: e.target.checked })} />
              Verified against official notification PDF
            </label>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>
              <Plus size={14} /> Add Recruitment Entry
            </button>
          </form>

          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 12 }}>
              Active Government Recruitment Panels ({sortedJobs.length})
            </h3>
            {sortedJobs.length === 0 ? (
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                No recruitments tracked yet. Add TNPSC, TNUSRB, TRB, MRB, UPSC, SSC, RRB, or Banking notices on the left — official vs user-entered status stays clearly labelled.
              </p>
            ) : (
              <div style={{ display: 'grid', gap: 10 }}>
                {sortedJobs.map((j) => (
                  <div key={j.id} className="rpg-card" style={{ padding: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 8 }}>
                      <div>
                        <strong>{j.recruitmentName}</strong>
                        <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{j.board} · {j.region === 'TAMIL_NADU' ? 'Tamil Nadu Priority' : 'Central India'} {j.department ? `· ${j.department}` : ''}</div>
                      </div>
                      <button className="btn btn-sm" onClick={() => deleteGovJob(j.id)} aria-label="Remove job"><Trash2 size={13} /></button>
                    </div>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 8 }}>
                      <span className={`badge ${j.verifiedOfficial ? 'badge-emerald' : 'badge-gold'}`}>
                        <ShieldCheck size={11} /> {j.verifiedOfficial ? 'Verified Official' : 'User-Entered'}
                      </span>
                      <span className="badge badge-cyan">{j.eligibilityStatus}</span>
                      <span className="badge badge-arcane">{j.applicationStatus}</span>
                    </div>
                    {j.officialNotificationUrl && (
                      <div style={{ marginTop: 6, fontSize: 12 }}>
                        <a href={j.officialNotificationUrl} target="_blank" rel="noreferrer">Official Notification Link</a>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {tab === 'EXAMS' && (
        <div className="grid-2">
          <form className="rpg-card arcane-frame" onSubmit={addGovExam}>
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--purple)', marginBottom: 12 }}>
              Log Government Exam Preparation Track
            </h3>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field">
                <label>Target Exam</label>
                <select className="input" value={examForm.examName} onChange={(e) => setExamForm({ ...examForm, examName: e.target.value })}>
                  {EXAM_PRESETS.map((ex) => <option key={ex} value={ex}>{ex}</option>)}
                </select>
              </div>
              <div className="form-field"><label>Target Year</label><input className="input" value={examForm.targetYear} onChange={(e) => setExamForm({ ...examForm, targetYear: e.target.value })} /></div>
              <div className="form-field"><label>Total Syllabus Topics</label><input className="input" type="number" value={examForm.totalTopics} onChange={(e) => setExamForm({ ...examForm, totalTopics: e.target.value })} /></div>
              <div className="form-field"><label>Topics Completed</label><input className="input" type="number" value={examForm.topicsCompleted} onChange={(e) => setExamForm({ ...examForm, topicsCompleted: e.target.value })} /></div>
              <div className="form-field"><label>Correct Answers</label><input className="input" type="number" value={examForm.correctAnswers} onChange={(e) => setExamForm({ ...examForm, correctAnswers: e.target.value })} /></div>
              <div className="form-field"><label>Incorrect Answers</label><input className="input" type="number" value={examForm.incorrectAnswers} onChange={(e) => setExamForm({ ...examForm, incorrectAnswers: e.target.value })} /></div>
              <div className="form-field"><label>Mock Tests Completed</label><input className="input" type="number" value={examForm.mockTestCount} onChange={(e) => setExamForm({ ...examForm, mockTestCount: e.target.value })} /></div>
              <div className="form-field"><label>Latest Mock Score</label><input className="input" type="number" step="0.1" value={examForm.latestMockScore} onChange={(e) => setExamForm({ ...examForm, latestMockScore: e.target.value })} /></div>
              <div className="form-field"><label>Revision Count</label><input className="input" type="number" value={examForm.revisionCount} onChange={(e) => setExamForm({ ...examForm, revisionCount: e.target.value })} /></div>
              <div className="form-field"><label>PYQs Completed</label><input className="input" type="number" value={examForm.pyqCompleted} onChange={(e) => setExamForm({ ...examForm, pyqCompleted: e.target.value })} /></div>
            </div>
            <div className="form-field"><label>Weak Areas</label><input className="input" value={examForm.weakAreas} onChange={(e) => setExamForm({ ...examForm, weakAreas: e.target.value })} placeholder="e.g. Modern History, Mensuration, Tamil Ilakkanam" /></div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>
              <Plus size={14} /> Save Exam Progress
            </button>
          </form>

          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--blue)', marginBottom: 10 }}>
              Exam Readiness Status (Internal Preparation Indicator)
            </h3>
            {govExams.length === 0 ? (
              <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>No exam tracks added yet. Log TNPSC, TNUSRB, SSC, UPSC, RRB, or Banking progress on the left.</p>
            ) : (
              <div style={{ display: 'grid', gap: 10 }}>
                {govExams.map((ex) => (
                  <div key={ex.id} className="rpg-card" style={{ padding: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <strong>{ex.examName} ({ex.targetYear})</strong>
                      <span className="badge badge-gold">Readiness: {ex.readinessIndicator}%</span>
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 6 }}>
                      Syllabus: {ex.topicsCompleted}/{ex.totalTopics} ({ex.syllabusPercent}%) · Accuracy: {ex.accuracyPercent}% · Mocks: {ex.mockTestCount} · PYQs: {ex.pyqCompleted}
                    </div>
                    {ex.weakAreas && <div style={{ fontSize: 11.5, color: 'var(--gold)', marginTop: 4 }}>Weak Areas: {ex.weakAreas}</div>}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {tab === 'ACADEMIC' && (
        <div className="grid-2">
          <form className="rpg-card gold-frame" onSubmit={saveAcademic}>
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--gold-bright)', marginBottom: 12 }}>
              Anna University B.E. Progression
            </h3>
            <div className="grid-2" style={{ gap: 10 }}>
              <div className="form-field"><label>University</label><input className="input" value={academic.university || ''} onChange={(e) => setAcademic({ ...academic, university: e.target.value })} /></div>
              <div className="form-field"><label>Degree</label><input className="input" value={academic.degree || ''} onChange={(e) => setAcademic({ ...academic, degree: e.target.value })} /></div>
              <div className="form-field"><label>Department</label><input className="input" value={academic.department || ''} onChange={(e) => setAcademic({ ...academic, department: e.target.value })} placeholder="e.g. CSE / ECE / EEE" /></div>
              <div className="form-field"><label>Current Semester</label><input className="input" value={academic.currentSemester || ''} onChange={(e) => setAcademic({ ...academic, currentSemester: e.target.value })} /></div>
              <div className="form-field"><label>CGPA</label><input className="input" type="number" step="0.01" value={academic.cgpa ?? ''} onChange={(e) => setAcademic({ ...academic, cgpa: e.target.value })} /></div>
              <div className="form-field"><label>Backlogs</label><input className="input" type="number" value={academic.backlogs ?? ''} onChange={(e) => setAcademic({ ...academic, backlogs: e.target.value })} /></div>
              <div className="form-field"><label>Attendance (%)</label><input className="input" type="number" step="0.1" value={academic.attendancePercent ?? ''} onChange={(e) => setAcademic({ ...academic, attendancePercent: e.target.value })} /></div>
            </div>
            <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>Save Academic Profile</button>
          </form>

          <div className="rpg-card">
            <h3 className="rpg-title" style={{ fontSize: 16, color: 'var(--emerald)', marginBottom: 12 }}>
              Subjects & Unit Completion ({academic.subjects?.length || 0})
            </h3>
            <div className="grid-2" style={{ gap: 8, marginBottom: 10 }}>
              <input className="input" placeholder="Code (e.g. CS3491)" value={subjectDraft.code} onChange={(e) => setSubjectDraft({ ...subjectDraft, code: e.target.value })} />
              <input className="input" placeholder="Subject Name" value={subjectDraft.name} onChange={(e) => setSubjectDraft({ ...subjectDraft, name: e.target.value })} />
              <input className="input" type="number" placeholder="Completed Units" value={subjectDraft.completedUnits} onChange={(e) => setSubjectDraft({ ...subjectDraft, completedUnits: e.target.value })} />
              <input className="input" type="number" placeholder="Internal Marks" value={subjectDraft.internalMarks} onChange={(e) => setSubjectDraft({ ...subjectDraft, internalMarks: e.target.value })} />
            </div>
            <button type="button" className="btn btn-cyan btn-sm" onClick={addAcademicSubject} style={{ marginBottom: 12 }}>
              <Plus size={14} /> Add Subject
            </button>
            <div style={{ display: 'grid', gap: 8 }}>
              {(academic.subjects || []).map((s, i) => (
                <div key={s.id || i} className="rpg-card" style={{ padding: 10 }}>
                  <strong>{s.code ? `${s.code} · ` : ''}{s.name}</strong>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                    Units: {s.completedUnits ?? 0}/{s.totalUnits ?? 5} {s.internalMarks != null ? `· Internal: ${s.internalMarks}` : ''}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {tab === 'INTERVIEW' && (
        <div className="grid-2">
          <div className="rpg-card gold-frame">
            <h3 style={{ fontSize: 16, marginBottom: 10, display: 'flex', alignItems: 'center', gap: 8 }}>
              <Award size={18} color="var(--gold)" /> Career & Interview Simulation
            </h3>
            <div style={{ fontSize: 13.5, display: 'grid', gap: 6, marginBottom: 12 }}>
              <div><strong>Class:</strong> {profile?.primaryClass}</div>
              <div><strong>Specialization:</strong> {profile?.careerSpecialization || 'UNKNOWN'}</div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 12 }}>
              <button
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  try {
                    await apiClient.post('/ai/generate-missions', { learningMode: 'CAREER', count: 2, saveToBoard: true });
                    addToast('Added 2 Career Readiness quests to Mission Board.', 'success');
                  } catch (err) {
                    addToast(extractErrorMessage(err), 'error');
                  }
                }}
              >
                <Target size={14} /> Generate Career Quests
              </button>
              <button className="btn btn-cyan btn-sm" onClick={generateMockInterview} disabled={busy}>
                <MessageSquare size={14} /> Generate Mock Prompt
              </button>
            </div>
            {interviewPrompt && <div className="alert alert-info" style={{ whiteSpace: 'pre-wrap' }}>{interviewPrompt}</div>}
            <form onSubmit={evaluateInterview}>
              <div className="form-field">
                <label>Your Practice Answer</label>
                <textarea className="textarea" value={answerDraft} onChange={(e) => setAnswerDraft(e.target.value)} required placeholder="Write your structured answer..." />
              </div>
              <button className="btn btn-primary" disabled={busy} style={{ width: '100%' }}>Evaluate Answer</button>
            </form>
            {evaluation && <div className="alert alert-success" style={{ marginTop: 12, whiteSpace: 'pre-wrap' }}>{evaluation}</div>}
          </div>

          <div className="rpg-card">
            <h3 style={{ fontSize: 16, marginBottom: 10 }}>Key Career & Exam Attributes</h3>
            <div style={{ display: 'grid', gap: 8 }}>
              {attributes.slice(0, 10).map((a) => (
                <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13 }}>
                  <span>{a.displayName}</span>
                  <strong className="mono">{a.currentScore ?? 'UNKNOWN'}</strong>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
