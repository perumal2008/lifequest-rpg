import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  Bell,
  BellOff,
  CalendarClock,
  CheckCircle2,
  Clock,
  Dumbbell,
  Edit3,
  Flame,
  Moon,
  Pause,
  Play,
  Plus,
  RotateCcw,
  SkipForward,
  Sparkles,
  Target,
  Trash2,
  TrendingUp,
} from 'lucide-react';
import AppShell from '../components/AppShell';
import FocusModePanel from '../components/FocusModePanel';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import { useGameUi } from '../context/GameUiContext';
import { useOffline } from '../context/OfflineContext';
import { useToast } from '../context/ToastContext';
import { apiClient, extractErrorMessage } from '../services/apiClient';
import { getSnapshot, isOfflineError, saveSnapshot } from '../services/offlineDb';
import { enqueueOfflineAction } from '../services/offlineQueue';
import {
  getNotificationPermissionStatus,
  requestNotificationPermission,
  scheduleActivityNotifications,
  triggerInstantDeviceNotification,
} from '../services/notifications';

const CATEGORY_OPTIONS = [
  'WAKE_UP', 'FRESH_UP', 'MEDITATION', 'BREAK', 'LEARNING', 'PODCAST',
  'READING', 'WORKOUT', 'GOV_PREP', 'TRANSITION', 'COLLEGE', 'FLEXIBLE_DEV', 'COLLEGE_FREE_SLOT',
  'COLLEGE_STUDY', 'COLLEGE_WRITING', 'YOUTUBE', 'TECHNICAL_LEARNING', 'PROGRAMMING',
  'CYBERSECURITY', 'APTITUDE', 'PERSONAL_DEVELOPMENT', 'SKILL_DEVELOPMENT',
  'PHARMACY_WORK', 'REST', 'SLEEP', 'MEAL_HYDRATION', 'TRAVEL', 'COMMUTE',
  'WAITING', 'HYDRATION', 'MEAL', 'SNACK', 'FREE_TIME', 'RECOVERY', 'REVISION', 'CUSTOM',
];

const NO_XP_CATS = new Set([
  'BREAK', 'REST', 'SLEEP', 'TRANSITION', 'MEAL_HYDRATION', 'WAKE_UP', 'FRESH_UP',
  'TRAVEL', 'COMMUTE', 'WAITING', 'HYDRATION', 'MEAL', 'SNACK', 'FREE_TIME',
  'RECOVERY', 'COLLEGE', 'FLEXIBLE_DEV', 'COLLEGE_FREE_SLOT', 'CUSTOM',
]);
const XP_ELIGIBLE_CATS = new Set([
  'MEDITATION', 'READING', 'PODCAST', 'GOV_PREP', 'WORKOUT', 'COLLEGE_STUDY',
  'COLLEGE_WRITING', 'YOUTUBE', 'LEARNING', 'TECHNICAL_LEARNING', 'PROGRAMMING',
  'CYBERSECURITY', 'APTITUDE', 'PERSONAL_DEVELOPMENT', 'SKILL_DEVELOPMENT',
  'PHARMACY_WORK', 'REVISION',
]);
const NO_XP_TITLE = /^(?:wake(?:\s+up)?|fresh(?:en(?:\s+up|ing)?)?|bath(?:ing)?|get(?:ting)?\s+ready|short\s+break|long\s+break|break|rest|sleep|nap|meal|snack|hydration|water|travel|commut(?:e|ing)|waiting|transition|recovery|general\s+free\s+time|free\s+time)(?:\b|\s|$)/i;

const SATURDAY_FLEX_PRESETS = [
  { title: 'Government Exam Preparation', category: 'GOV_PREP', xpReward: 10 },
  { title: 'Book Reading', category: 'READING', xpReward: 5 },
  { title: 'Workout', category: 'WORKOUT', xpReward: 8 },
  { title: 'Podcast Listening', category: 'PODCAST', xpReward: 3 },
  { title: 'YouTube Script Writing', category: 'YOUTUBE', xpReward: 5 },
  { title: 'YouTube Video Creation and Editing', category: 'YOUTUBE', xpReward: 5 },
  { title: 'College Assignments and Writing', category: 'COLLEGE_WRITING', xpReward: 6 },
  { title: 'Technical Learning', category: 'TECHNICAL_LEARNING', xpReward: 8 },
  { title: 'Short Nap', category: 'REST', xpReward: 0 },
  { title: 'Rest and Meals', category: 'MEAL_HYDRATION', xpReward: 0 },
];

const COLLEGE_FREE_PRESETS = [
  { title: 'Government Job Prep (Free Period)', category: 'GOV_PREP', xpReward: 10 },
  { title: 'Book Reading (Free Period)', category: 'READING', xpReward: 5 },
  { title: 'College Writing & Assignments', category: 'COLLEGE_WRITING', xpReward: 6 },
  { title: 'Workout or Mobility Break', category: 'WORKOUT', xpReward: 8 },
  { title: 'Podcast Listening', category: 'PODCAST', xpReward: 3 },
  { title: 'YouTube Script Writing', category: 'YOUTUBE', xpReward: 5 },
  { title: 'YouTube Video Creation', category: 'YOUTUBE', xpReward: 5 },
  { title: 'Video Editing', category: 'YOUTUBE', xpReward: 5 },
  { title: 'Short Recovery Nap', category: 'REST', xpReward: 0 },
  { title: 'Quick Topic Revision', category: 'REVISION', xpReward: 6 },
];

function canEarnScheduleXp(category, title) {
  const normalizedCategory = String(category || '').toUpperCase();
  return !NO_XP_CATS.has(normalizedCategory)
    && !NO_XP_TITLE.test(String(title || '').trim())
    && XP_ELIGIBLE_CATS.has(normalizedCategory);
}

function defaultXpForCategory(category) {
  const defaults = {
    MEDITATION: 3,
    READING: 5,
    PODCAST: 3,
    GOV_PREP: 10,
    WORKOUT: 8,
    COLLEGE_STUDY: 6,
    COLLEGE_WRITING: 6,
    YOUTUBE: 5,
    LEARNING: 6,
    TECHNICAL_LEARNING: 8,
    PROGRAMMING: 8,
    CYBERSECURITY: 8,
    APTITUDE: 6,
    PERSONAL_DEVELOPMENT: 5,
    SKILL_DEVELOPMENT: 6,
    PHARMACY_WORK: 5,
    REVISION: 6,
  };
  return defaults[category] || 0;
}

function activityXpReward(activity) {
  if (activity?.trainingPlan) return 0;
  if (!canEarnScheduleXp(activity?.category, activity?.title)) return 0;
  if ((activity?.subItems || []).some((sub) => sub.enabled !== false)) return 0;
  return Math.max(0, Number(activity?.xpReward) || 0);
}

function subItemXpReward(activity, sub) {
  if (activity?.trainingPlan) return 0;
  if (!canEarnScheduleXp(activity?.category, activity?.title)
      || !canEarnScheduleXp(sub?.category, sub?.title)) return 0;
  return Math.max(0, Number(sub?.xpReward) || 0);
}

function format12h(hhmm) {
  if (!hhmm || !hhmm.includes(':')) return hhmm || '';
  const [h, m] = hhmm.split(':').map(Number);
  const ampm = h >= 12 ? 'PM' : 'AM';
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12}:${String(m).padStart(2, '0')} ${ampm}`;
}

function formatCountdown(sec) {
  if (sec == null || Number.isNaN(sec)) return '--:--:--';
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

function nowIstParts() {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Kolkata',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  }).formatToParts(new Date());
  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.hour}:${map.minute}:${map.second}`;
}

const EMPTY_FORM = {
  id: null,
  dayGroup: 'WEEKDAY',
  title: '',
  description: '',
  category: 'CUSTOM',
  startTime: '12:00',
  endTime: '12:30',
  xpReward: 0,
  enabled: true,
  flexibleSlot: false,
  notificationEnabled: true,
  notificationTitle: '',
  notificationMessage: '',
  reminderOffsetMinutes: 0,
  endNotificationEnabled: false,
  endNotificationMessage: '',
  muscleGroupHint: '',
  checklistText: '',
  subItems: [],
};

export default function DailySchedulePage() {
  const navigate = useNavigate();
  const { addToast } = useToast();
  const { setHudStats, refreshGameHud, showReward } = useGameUi();

  const [tab, setTab] = useState('TIMELINE');
  const [dayGroup, setDayGroup] = useState(null);
  const [selectedDate, setSelectedDate] = useState('');
  const [view, setView] = useState(null);
  const [weekly, setWeekly] = useState(null);
  const [monthly, setMonthly] = useState(null);
  const [monthKey, setMonthKey] = useState(() =>
    new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit' }).format(new Date()).slice(0, 7)
  );
  const [monthlyLoading, setMonthlyLoading] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [loading, setLoading] = useState(true);
  const [isCachedView, setIsCachedView] = useState(false);
  const { isOnline, refreshQueueCount } = useOffline();
  const [busyId, setBusyId] = useState(null);
  const [istClock, setIstClock] = useState(nowIstParts());
  const [countdown, setCountdown] = useState(null);
  const [permStatus, setPermStatus] = useState(getNotificationPermissionStatus());
  const [notifSyncNote, setNotifSyncNote] = useState('');
  const firedAlertKeysRef = useRef(new Set());

  // Editor / Completion modal state
  const [editor, setEditor] = useState(null);
  const [completeModal, setCompleteModal] = useState(null);
  const [rescheduleModal, setRescheduleModal] = useState(null);
  const [confirmRestoreOpen, setConfirmRestoreOpen] = useState(false);

  // Review / Top 3 / Distraction state
  const [reviewForm, setReviewForm] = useState({
    govExamTask: '', academicOrTechTask: '', personalDevTask: '',
    govDone: false, academicDone: false, personalDone: false,
    completedSummary: '', learnedSummary: '', distractedBySummary: '',
    improveTomorrow: '', tomorrowTopTask: '',
  });
  const [distractionForm, setDistractionForm] = useState({ type: 'PHONE', minutes: 10, note: '' });

  const loadSchedule = useCallback(async (dateOverride = selectedDate, dgOverride = dayGroup) => {
    setLoading(true);
    setLoadError('');
    try {
      const qs = new URLSearchParams();
      if (dateOverride) qs.set('date', dateOverride);
      if (dgOverride) qs.set('dayGroup', dgOverride);
      const res = await apiClient.get(`/schedule?${qs.toString()}`);
      const d = res.data?.data;
      setView(d);
      setIsCachedView(false);
      setSelectedDate(d.selectedDate);
      setDayGroup(d.dayGroup);
      setCountdown(d.secondsToNext);
      if (d.stats) setHudStats(d.stats);
      await saveSnapshot(`schedule:${d.selectedDate}:${d.dayGroup}`, d);
      await saveSnapshot('schedule:latest', d);
      const r = d.todayReview || {};
      const tt = r.topThree || {};
      setReviewForm({
        govExamTask: tt.govExamTask || '',
        academicOrTechTask: tt.academicOrTechTask || '',
        personalDevTask: tt.personalDevTask || '',
        govDone: Boolean(tt.govDone),
        academicDone: Boolean(tt.academicDone),
        personalDone: Boolean(tt.personalDone),
        completedSummary: r.completedSummary || '',
        learnedSummary: r.learnedSummary || '',
        distractedBySummary: r.distractedBySummary || '',
        improveTomorrow: r.improveTomorrow || '',
        tomorrowTopTask: r.tomorrowTopTask || '',
      });
      const sync = await scheduleActivityNotifications(d.activities || [], d.dayGroup, d.notificationPref);
      setNotifSyncNote(sync.note || '');
    } catch (err) {
      const cacheKey = `schedule:${dateOverride || 'today'}:${dgOverride || 'AUTO'}`;
      const cached = (await getSnapshot(cacheKey)) || (await getSnapshot('schedule:latest'));
      if (cached?.data) {
        const d = cached.data;
        setView(d);
        setIsCachedView(true);
        setLoadError('');
        setSelectedDate(d.selectedDate);
        setDayGroup(d.dayGroup);
        setCountdown(d.secondsToNext);
      } else {
        const msg = extractErrorMessage(err);
        setLoadError(msg);
        if (!isOfflineError(err)) addToast(msg, 'error');
      }
    } finally {
      setLoading(false);
    }
  }, [addToast, dayGroup, selectedDate, setHudStats]);

  const loadWeekly = useCallback(async () => {
    try {
      const res = await apiClient.get('/schedule/progress/weekly');
      setWeekly(res.data?.data || null);
    } catch {
      // non-fatal
    }
  }, []);

  const loadMonthly = useCallback(async (targetMonth = monthKey) => {
    setMonthlyLoading(true);
    try {
      const res = await apiClient.get(`/schedule/progress/monthly?month=${encodeURIComponent(targetMonth)}`);
      setMonthly(res.data?.data || null);
      setMonthKey(res.data?.data?.month || targetMonth);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    } finally {
      setMonthlyLoading(false);
    }
  }, [addToast, monthKey]);

  const shiftMonth = (delta) => {
    const [y, m] = monthKey.split('-').map(Number);
    const dt = new Date(Date.UTC(y, (m - 1) + delta, 1));
    const nextKey = `${dt.getUTCFullYear()}-${String(dt.getUTCMonth() + 1).padStart(2, '0')}`;
    setMonthKey(nextKey);
    loadMonthly(nextKey);
  };

  useEffect(() => {
    loadSchedule('', null);
    loadWeekly();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (tab === 'MONTHLY' && !monthly) {
      loadMonthly(monthKey);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab]);

  // Live Asia/Kolkata clock + countdown + foreground activity start notifications
  useEffect(() => {
    const id = setInterval(() => {
      const nowStr = nowIstParts();
      setIstClock(nowStr);
      setCountdown((c) => (c != null && c > 0 ? c - 1 : c));

      if (!view?.activities || view?.schedule?.paused || view?.notificationPref?.scheduleRemindersEnabled === false) return;
      if (view.selectedDate !== view.todayDateIst) return;
      const todayDowIst = new Intl.DateTimeFormat('en-US', { timeZone: 'Asia/Kolkata', weekday: 'short' }).format(new Date());
      const todayGroupIst = todayDowIst === 'Sat' ? 'SATURDAY' : todayDowIst === 'Sun' ? 'SUNDAY' : 'WEEKDAY';
      if (view.dayGroup !== todayGroupIst) return;
      const hm = nowStr.slice(0, 5);
      const [nh, nm] = hm.split(':').map(Number);
      const nowMin = nh * 60 + nm;
      view.activities.forEach((a) => {
        if (!a.enabled || !a.notificationEnabled || !a.startTime) return;
        const [ah, am] = a.startTime.split(':').map(Number);
        const targetMin = ((ah * 60 + am + Number(a.reminderOffsetMinutes || 0)) % 1440 + 1440) % 1440;
        const alertKey = `${view.todayDateIst}:${a.id}:${targetMin}`;
        if (nowMin === targetMin && !firedAlertKeysRef.current.has(alertKey)) {
          firedAlertKeysRef.current.add(alertKey);
          const title = a.notificationTitle || a.title;
          const body = a.notificationMessage || `${a.title} has started.`;
          if (view.notificationPref?.inAppEnabled !== false) addToast(`${title}: ${body}`, 'info');
          triggerInstantDeviceNotification(title, body);
        }
      });
    }, 1000);
    return () => clearInterval(id);
  }, [view, addToast]);

  const handleStart = async (act) => {
    setBusyId(act.id);
    const queueOfflineStart = async () => {
      await enqueueOfflineAction({
        type: 'SCHEDULE_START',
        activityId: act.id,
        payload: { date: view.selectedDate },
      });
      await refreshQueueCount();
      addToast(`Offline: "${act.title}" start queued for sync.`, 'info');
    };
    if (!isOnline) {
      await queueOfflineStart();
      setBusyId(null);
      return;
    }
    try {
      await apiClient.post(`/schedule/activities/${act.id}/start`, { date: view.selectedDate });
      addToast(`Started "${act.title}" (0 XP until verified completion).`, 'info');
      await loadSchedule(view.selectedDate, view.dayGroup);
    } catch (err) {
      if (isOfflineError(err)) {
        await queueOfflineStart();
      } else {
        const msg = extractErrorMessage(err);
        setLoadError(msg);
        addToast(msg, 'error');
      }
    } finally {
      setBusyId(null);
    }
  };

  const handleConfirmComplete = async () => {
    if (!completeModal) return;
    const { activity, subKey, notes, durationMinutes, breakMinutesTaken, practiceQuestionsSolved, syllabusTopicsText, muscleGroup } = completeModal;
    const sub = (activity.subItems || []).find((item) => item.key === subKey);
    const rewardXp = subKey ? subItemXpReward(activity, sub) : activityXpReward(activity);
    if (rewardXp > 0 && notes.trim().length < 8) {
      addToast('Describe what you completed in at least 8 characters before claiming XP.', 'error');
      return;
    }
    setBusyId(activity.id);
    const payload = {
      date: view.selectedDate,
      notes: notes.trim(),
      durationMinutes: durationMinutes ? Number(durationMinutes) : undefined,
      breakMinutesTaken: breakMinutesTaken !== '' ? Number(breakMinutesTaken) : undefined,
      practiceQuestionsSolved: practiceQuestionsSolved !== '' ? Number(practiceQuestionsSolved) : undefined,
      syllabusTopics: syllabusTopicsText ? syllabusTopicsText.split(',').map((s) => s.trim()).filter(Boolean) : undefined,
      muscleGroup: muscleGroup?.trim() || undefined,
      subKey: subKey || undefined,
    };
    const queueOfflineCompletion = async () => {
      await enqueueOfflineAction({
        type: 'SCHEDULE_COMPLETE',
        activityId: activity.id,
        payload,
      });
      setView((prev) => {
        if (!prev) return prev;
        const nextCompletions = { ...(prev.completions || {}), [activity.id]: { status: 'COMPLETED', pendingSync: true } };
        const updated = { ...prev, completions: nextCompletions };
        saveSnapshot(`schedule:${prev.selectedDate}:${prev.dayGroup}`, updated);
        saveSnapshot('schedule:latest', updated);
        return updated;
      });
      await refreshQueueCount();
      setCompleteModal(null);
      addToast(`Offline: "${activity.title}" completion queued for sync.`, 'info');
    };
    if (!isOnline) {
      await queueOfflineCompletion();
      setBusyId(null);
      return;
    }
    try {
      const res = await apiClient.post(`/schedule/activities/${activity.id}/complete`, payload);
      const data = res.data?.data || {};
      if (data.stats) setHudStats(data.stats);
      refreshGameHud();
      if (data.xpAwarded > 0) {
        showReward({
          cyan: true,
          badge: `SCHEDULE QUEST! +${data.xpAwarded} XP`,
          title: subKey ? `${activity.title} (${subKey})` : activity.title,
          subtitle: `Verified on ${view.selectedDate} · Character XP updated immediately.`,
          xp: data.xpAwarded,
        });
      } else {
        addToast(`Recorded "${activity.title}" (rest/buffer = 0 XP).`, 'success');
      }
      setCompleteModal(null);
      await loadSchedule(view.selectedDate, view.dayGroup);
      loadWeekly();
    } catch (err) {
      if (isOfflineError(err)) {
        await queueOfflineCompletion();
      } else {
        const msg = extractErrorMessage(err);
        setLoadError(msg);
        addToast(msg, 'error');
      }
    } finally {
      setBusyId(null);
    }
  };

  const handleSkip = async (act) => {
    setBusyId(act.id);
    const payload = { date: view.selectedDate, reason: 'Skipped by user' };
    const queueOfflineSkip = async () => {
      await enqueueOfflineAction({ type: 'SCHEDULE_SKIP', activityId: act.id, payload });
      setView((prev) => {
        if (!prev) return prev;
        const nextCompletions = { ...(prev.completions || {}), [act.id]: { status: 'SKIPPED', pendingSync: true } };
        return { ...prev, completions: nextCompletions };
      });
      await refreshQueueCount();
      addToast(`Offline: "${act.title}" skip queued for sync.`, 'info');
    };
    if (!isOnline) {
      await queueOfflineSkip();
      setBusyId(null);
      return;
    }
    try {
      await apiClient.post(`/schedule/activities/${act.id}/skip`, payload);
      addToast(`Skipped "${act.title}" (0 XP, no penalty).`, 'info');
      await loadSchedule(view.selectedDate, view.dayGroup);
      loadWeekly();
    } catch (err) {
      if (isOfflineError(err)) {
        await queueOfflineSkip();
      } else {
        const msg = extractErrorMessage(err);
        setLoadError(msg);
        addToast(msg, 'error');
      }
    } finally {
      setBusyId(null);
    }
  };

  const handleSaveEditor = async () => {
    if (!editor?.title?.trim()) {
      addToast('Activity title is required.', 'error');
      return;
    }
    try {
      const body = {
        dayGroup: editor.dayGroup,
        title: editor.title.trim(),
        description: editor.description,
        category: editor.category,
        startTime: editor.startTime,
        endTime: editor.endTime,
        xpReward: canEarnScheduleXp(editor.category, editor.title)
          && !(editor.subItems || []).some((sub) => sub.enabled !== false)
          ? Number(editor.xpReward) || 0
          : 0,
        enabled: editor.enabled !== false,
        flexibleSlot: Boolean(editor.flexibleSlot),
        notificationEnabled: Boolean(editor.notificationEnabled),
        notificationTitle: editor.notificationTitle || editor.title.trim(),
        notificationMessage: editor.notificationMessage || `${editor.title.trim()} has started.`,
        reminderOffsetMinutes: Number(editor.reminderOffsetMinutes) || 0,
        endNotificationEnabled: Boolean(editor.endNotificationEnabled),
        endNotificationMessage: editor.endNotificationMessage || '',
        muscleGroupHint: editor.muscleGroupHint || '',
        checklistSteps: editor.checklistText ? editor.checklistText.split('\n').map((s) => s.trim()).filter(Boolean) : [],
        subItems: (editor.subItems || []).map((sub) => ({
          ...sub,
          xpReward: canEarnScheduleXp(editor.category, editor.title)
            ? subItemXpReward(editor, sub)
            : 0,
        })),
      };
      const res = editor.id
        ? await apiClient.put(`/schedule/activities/${editor.id}`, body)
        : await apiClient.post('/schedule/activities', body);
      const warns = res.data?.data?.overlapWarnings || [];
      if (warns.length > 0) addToast(warns[0], 'info');
      else addToast(editor.id ? 'Activity updated.' : 'Activity added.', 'success');
      setEditor(null);
      await loadSchedule(view.selectedDate, editor.dayGroup);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleDelete = async (act) => {
    try {
      await apiClient.delete(`/schedule/activities/${act.id}`);
      addToast(`Deleted "${act.title}".`, 'info');
      await loadSchedule(view.selectedDate, view.dayGroup);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRescheduleSave = async () => {
    if (!rescheduleModal) return;
    try {
      const res = await apiClient.post(`/schedule/activities/${rescheduleModal.activity.id}/reschedule`, {
        startTime: rescheduleModal.startTime,
        endTime: rescheduleModal.endTime,
        dayGroup: rescheduleModal.dayGroup,
        date: view.selectedDate,
      });
      const warns = res.data?.data?.overlapWarnings || [];
      addToast(warns.length ? warns[0] : 'Activity rescheduled.', warns.length ? 'info' : 'success');
      setRescheduleModal(null);
      await loadSchedule(view.selectedDate, rescheduleModal.dayGroup);
      loadWeekly();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleToggleActivityBell = async (act) => {
    try {
      await apiClient.put(`/schedule/activities/${act.id}`, { notificationEnabled: !act.notificationEnabled });
      await loadSchedule(view.selectedDate, view.dayGroup);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleToggleActivityEnabled = async (act) => {
    try {
      await apiClient.put(`/schedule/activities/${act.id}`, { enabled: !act.enabled });
      addToast(act.enabled ? `Paused "${act.title}" (notifications disabled).` : `Resumed "${act.title}".`, 'info');
      await loadSchedule(view.selectedDate, view.dayGroup);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handlePauseToggle = async () => {
    try {
      await apiClient.post('/schedule/pause', { paused: !view.schedule.paused });
      addToast(view.schedule.paused ? 'Schedule resumed.' : 'Schedule paused.', 'info');
      await loadSchedule(view.selectedDate, view.dayGroup);
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRestoreDefaults = async () => {
    try {
      await apiClient.post('/schedule/restore-defaults', { confirmed: true });
      setConfirmRestoreOpen(false);
      addToast('Personal default timetable restored (custom activities preserved).', 'success');
      await loadSchedule('', 'WEEKDAY');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRequestNotifPerm = async () => {
    const granted = await requestNotificationPermission();
    const status = granted ? 'granted' : getNotificationPermissionStatus();
    setPermStatus(status);
    try {
      await apiClient.put('/schedule/notifications/preferences', {
        browserNotificationsEnabled: granted,
        permissionStatus: status,
      });
      await loadSchedule(view?.selectedDate, view?.dayGroup);
      addToast(granted ? 'Notifications enabled.' : 'Permission denied/unsupported — in-app reminders remain active.', granted ? 'success' : 'info');
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleSaveReview = async () => {
    try {
      await apiClient.put('/schedule/review', {
        reviewDate: view.selectedDate,
        topThree: {
          govExamTask: reviewForm.govExamTask,
          academicOrTechTask: reviewForm.academicOrTechTask,
          personalDevTask: reviewForm.personalDevTask,
          govDone: reviewForm.govDone,
          academicDone: reviewForm.academicDone,
          personalDone: reviewForm.personalDone,
        },
        completedSummary: reviewForm.completedSummary,
        learnedSummary: reviewForm.learnedSummary,
        distractedBySummary: reviewForm.distractedBySummary,
        improveTomorrow: reviewForm.improveTomorrow,
        tomorrowTopTask: reviewForm.tomorrowTopTask,
      });
      addToast('Saved to your personal daily history.', 'success');
      loadSchedule(view.selectedDate, view.dayGroup);
      loadWeekly();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAddDistraction = async () => {
    try {
      await apiClient.post('/schedule/review/distraction', {
        reviewDate: view.selectedDate,
        ...distractionForm,
        minutes: Number(distractionForm.minutes) || 10,
      });
      addToast('Distraction logged for awareness (no penalty).', 'info');
      setDistractionForm({ type: 'PHONE', minutes: 10, note: '' });
      loadSchedule(view.selectedDate, view.dayGroup);
      loadWeekly();
    } catch (err) {
      addToast(extractErrorMessage(err), 'error');
    }
  };

  const openEditModal = (act) => {
    setEditor({
      id: act.id,
      dayGroup: act.dayGroup,
      title: act.title || '',
      description: act.description || '',
      category: act.category || 'CUSTOM',
      startTime: act.startTime || '12:00',
      endTime: act.endTime || '12:30',
      xpReward: activityXpReward(act),
      enabled: act.enabled !== false,
      flexibleSlot: Boolean(act.flexibleSlot),
      notificationEnabled: act.notificationEnabled !== false,
      notificationTitle: act.notificationTitle || '',
      notificationMessage: act.notificationMessage || '',
      reminderOffsetMinutes: act.reminderOffsetMinutes || 0,
      endNotificationEnabled: Boolean(act.endNotificationEnabled),
      endNotificationMessage: act.endNotificationMessage || '',
      muscleGroupHint: act.muscleGroupHint || '',
      checklistText: (act.checklistSteps || []).join('\n'),
      subItems: (act.subItems || []).map((s) => ({ ...s })),
    });
  };

  const upcomingReminders = useMemo(
    () => (view?.activities || []).filter((a) => a.enabled && a.notificationEnabled).slice(0, 6),
    [view],
  );

  const dp = view?.dailyProgress || {};
  const activities = view?.activities || [];
  const completions = view?.completions || {};
  const editorXpEnabled = Boolean(editor
    && canEarnScheduleXp(editor.category, editor.title)
    && !(editor.subItems || []).some((sub) => sub.enabled !== false));

  return (
    <AppShell title="Daily Schedule & Smart Focus">
      {isCachedView && (
        <div className="lq-cached-banner" role="status" style={{ marginBottom: 10 }}>
          <span>Cached offline view</span>
          <span>· Changes made offline will sync automatically when connected</span>
        </div>
      )}
      <div style={{ display: 'grid', gap: 16 }}>
        {loadError && !view && (
          <ConnectionError
            message={loadError}
            onRetry={() => loadSchedule(selectedDate, dayGroup)}
            retrying={loading}
          />
        )}
        {loading && !view && (
          <PageLoading
            title="Loading Personal Timetable…"
            subtitle="Fetching your daily activities, focus quests, and completion history."
            cards={3}
            compact
          />
        )}
        {/* Header Hero Summary */}
        <div className="rpg-card blue-frame">
          <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, alignItems: 'flex-start' }}>
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--cyan-accent)', fontSize: 12, fontWeight: 700, letterSpacing: '0.08em' }}>
                <CalendarClock size={15} /> ASIA/KOLKATA · {istClock} IST
              </div>
              <h2 className="rpg-title" style={{ fontSize: 22, color: 'var(--text-primary)', margin: '4px 0' }}>
                {view?.dayOfWeek || 'TODAY'} — {view?.selectedDate || ''}
              </h2>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 6 }}>
                <span className="badge badge-cyan">XP Today: +{dp.xpEarnedToday || 0}</span>
                <span className="badge badge-emerald">Completed: {dp.completedCount || 0}/{dp.questCount || 0} ({dp.completionPercent || 0}%)</span>
                {view?.schedule?.paused && <span className="badge badge-crimson">PAUSED</span>}
                <span className="badge badge-arcane">Level 1+ Unlocked</span>
              </div>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button type="button" className="btn btn-sm btn-cyan" onClick={() => setEditor({ ...EMPTY_FORM, dayGroup: view?.dayGroup || 'WEEKDAY' })}>
                <Plus size={14} /> Add Activity
              </button>
              <button type="button" className="btn btn-sm" onClick={handlePauseToggle}>
                {view?.schedule?.paused ? <><Play size={13} /> Resume</> : <><Pause size={13} /> Pause</>}
              </button>
              {view?.isPersonalDefaultAccount && (
                <button type="button" className="btn btn-sm" onClick={() => setConfirmRestoreOpen(true)}>
                  <RotateCcw size={13} /> Restore Defaults
                </button>
              )}
            </div>
          </div>

          <div className="progress-track" style={{ marginTop: 12, height: 8 }}>
            <div className="progress-fill" style={{ width: `${dp.completionPercent || 0}%`, background: 'linear-gradient(90deg, #087DFF, #24CEFF, #38E5A9)' }} />
          </div>

          {/* Current / Next / Countdown */}
          <div className="grid-3" style={{ gap: 10, marginTop: 12 }}>
            <div style={{ padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)', border: '1px solid rgba(36, 206, 255, 0.35)' }}>
              <div style={{ fontSize: 11, color: 'var(--text-accent-cyan)', fontWeight: 700 }}>CURRENT ACTIVITY</div>
              <div style={{ fontSize: 14, color: 'var(--text-primary)', fontWeight: 700, marginTop: 3 }}>
                {view?.currentActivity ? view.currentActivity.title : 'Open / Flexible Time'}
              </div>
              <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                {view?.currentActivity ? `${format12h(view.currentActivity.startTime)} – ${format12h(view.currentActivity.endTime)}` : 'No active block right now'}
              </div>
            </div>
            <div style={{ padding: '10px 12px', borderRadius: 10, background: 'var(--glass-secondary)', border: '1px solid rgba(163, 78, 255, 0.35)' }}>
              <div style={{ fontSize: 11, color: 'var(--text-accent-purple)', fontWeight: 700 }}>NEXT ACTIVITY</div>
              <div style={{ fontSize: 14, color: 'var(--text-primary)', fontWeight: 700, marginTop: 3 }}>
                {view?.nextActivity ? view.nextActivity.title : 'None scheduled'}
              </div>
              <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                {view?.nextActivity ? `${format12h(view.nextActivity.startTime)} – ${format12h(view.nextActivity.endTime)}` : 'Add activities anytime'}
              </div>
            </div>
            <div style={{ padding: '10px 12px', borderRadius: 10, background: 'var(--glass-l1-bg)', border: '1px solid var(--glass-l2-border)' }}>
              <div style={{ fontSize: 11, color: 'var(--color-warning)', fontWeight: 700 }}>COUNTDOWN TO NEXT</div>
              <div className="mono" style={{ fontSize: 22, color: 'var(--color-warning)', fontWeight: 800, marginTop: 2 }}>
                {formatCountdown(countdown)}
              </div>
            </div>
          </div>
        </div>

        {/* Healthy Sleep & Overlap Notices (Gentle, non-shaming) */}
        {view?.sleepHealthNotice && (
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', padding: '10px 14px', borderRadius: 10, background: 'var(--glass-l2-bg)', border: '1px solid var(--glass-l3-border)', fontSize: 12.5, color: 'var(--text-primary)', backdropFilter: 'blur(var(--glass-l2-blur))' }}>
            <Moon size={18} color="var(--primary-purple)" style={{ flexShrink: 0 }} />
            <span>{view.sleepHealthNotice}</span>
          </div>
        )}
        {(view?.overlapWarnings || []).map((w, i) => (
          <div key={i} className="alert alert-info" style={{ fontSize: 12.5 }}>
            <AlertTriangle size={15} /> {w}
          </div>
        ))}
        {(view?.consecutiveWorkoutWarnings || []).map((w, i) => (
          <div key={`cw-${i}`} className="alert alert-info" style={{ fontSize: 12.5 }}>
            <AlertTriangle size={15} /> {w}
          </div>
        ))}

        {/* Notification Status Banner */}
        {permStatus !== 'granted' && permStatus !== 'native' && (
          <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, alignItems: 'center', padding: '10px 14px', borderRadius: 10, background: 'rgba(0, 32, 72, 0.72)', border: '1px solid rgba(36, 206, 255, 0.38)', fontSize: 12.5, color: 'var(--text-secondary)' }}>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
              <Bell size={16} color="#24CEFF" />
              {permStatus === 'denied'
                ? 'Browser notifications are blocked. In-app reminders still work while LIFEQUEST is open.'
                : 'Enable notifications for start alerts when activities begin (foreground web / native Android local alarms).'}
            </span>
            {permStatus !== 'unsupported' && permStatus !== 'denied' && (
              <button type="button" className="btn btn-sm btn-cyan" onClick={handleRequestNotifPerm}>
                Enable Alerts
              </button>
            )}
          </div>
        )}

        {/* Section Tabs */}
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {[
            ['TIMELINE', 'Hour-by-Hour Timeline'],
            ['FOCUS', 'Top 3, Focus & Distractions'],
            ['REVIEW', 'End-of-Day Review'],
            ['WEEKLY', 'Weekly View'],
            ['MONTHLY', 'Monthly View'],
            ['NOTIFICATIONS', 'Notifications & Timezone'],
          ].map(([k, lbl]) => (
            <button key={k} type="button" className={`btn btn-sm ${tab === k ? 'btn-cyan' : ''}`} onClick={() => setTab(k)}>
              {lbl}
            </button>
          ))}
        </div>

        {/* TAB 1: TIMELINE */}
        {tab === 'TIMELINE' && (
          <div style={{ display: 'grid', gap: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10, alignItems: 'center' }}>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {[
                  ['WEEKDAY', 'Mon–Fri (College Day)'],
                  ['SATURDAY', 'Saturday (Weekend)'],
                  ['SUNDAY', 'Sunday (Pharmacy)'],
                ].map(([dg, label]) => (
                  <button
                    key={dg}
                    type="button"
                    className={`btn btn-sm ${view?.dayGroup === dg ? 'btn-primary' : ''}`}
                    onClick={() => loadSchedule(view?.selectedDate, dg)}
                  >
                    {label}
                  </button>
                ))}
              </div>
              <div className="schedule-date-wrap">
                <input
                  type="date"
                  aria-label="Select schedule date"
                  className="input schedule-date-input"
                  value={selectedDate}
                  onChange={(e) => loadSchedule(e.target.value, null)}
                />
                <CalendarClock size={15} className="schedule-date-icon" aria-hidden="true" />
              </div>
            </div>

            {loading && <div className="rpg-card">Loading schedule...</div>}

            {!loading && activities.length === 0 && (
              <div className="rpg-card blue-frame" style={{ textAlign: 'center', padding: 26 }}>
                <Sparkles size={26} color="#24CEFF" />
                <h3 className="rpg-title" style={{ marginTop: 8, color: 'var(--text-primary)' }}>
                  {view?.dayGroup === 'SATURDAY' ? 'Saturday Weekend Schedule Is Open' : 'Your Schedule Is Ready to Customize'}
                </h3>
                <p style={{ fontSize: 13, color: 'var(--text-muted)', maxWidth: 520, margin: '6px auto 14px' }}>
                  {view?.dayGroup === 'SATURDAY'
                    ? 'Saturday is intentionally separate from your Monday–Friday timetable. Add full-time work, study blocks, YouTube tasks, or recovery whenever you are ready.'
                    : 'This account starts with its own independent blank timetable. Click Add Activity to build your day hour by hour.'}
                </p>
                <button type="button" className="btn btn-cyan" onClick={() => setEditor({ ...EMPTY_FORM, dayGroup: view?.dayGroup || 'WEEKDAY' })}>
                  <Plus size={15} /> Add First Activity
                </button>
              </div>
            )}

            {!loading && activities.map((act) => {
              const comp = completions[act.id];
              const status = comp?.status || 'PENDING';
              const activityXp = activityXpReward(act);
              const isCurrent = view?.currentActivity?.id === act.id;
              return (
                <div
                  key={act.id}
                  className={`rpg-card ${status === 'COMPLETED' ? 'emerald-frame' : isCurrent ? 'blue-frame' : ''}`}
                  style={{ opacity: act.enabled ? 1 : 0.6 }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 10 }}>
                    <div style={{ minWidth: 220, flex: 1 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                        <span className="mono" style={{ fontSize: 12.5, color: '#66DFFF', fontWeight: 700 }}>
                          {format12h(act.startTime)} – {format12h(act.endTime)}
                        </span>
                        <span className="badge">{act.category}</span>
                        {act.trainingPlan && <span className="badge badge-arcane">Planned Workout</span>}
                        {activityXp > 0 ? (
                          <span className="badge badge-gold">+{activityXp} XP</span>
                        ) : (
                          <span className="badge">No XP</span>
                        )}
                        {status === 'COMPLETED' && <span className="badge badge-emerald"><CheckCircle2 size={11} /> Completed</span>}
                        {status === 'IN_PROGRESS' && <span className="badge badge-cyan">In Progress</span>}
                        {status === 'SKIPPED' && <span className="badge">Skipped (0 XP)</span>}
                        {isCurrent && <span className="badge badge-arcane">NOW</span>}
                      </div>
                      <h4 style={{ fontSize: 16, color: 'var(--text-primary)', margin: '6px 0 3px' }}>{act.title}</h4>
                      {act.description && <p style={{ fontSize: 12.5, color: 'var(--text-secondary)', margin: 0 }}>{act.description}</p>}

                      {(act.checklistSteps || []).length > 0 && (
                        <ul style={{ margin: '8px 0 0', paddingLeft: 18, fontSize: 12, color: '#9FC0E3' }}>
                          {act.checklistSteps.map((st, idx) => <li key={idx}>{st}</li>)}
                        </ul>
                      )}

                      {/* Sub-items for 5:00–6:00 AM Learning Hour */}
                      {(act.subItems || []).length > 0 && (
                        <div style={{ display: 'grid', gap: 6, marginTop: 10 }}>
                          {act.subItems.filter((s) => s.enabled !== false).map((sub) => {
                            const subDone = (comp?.completedSubKeys || []).includes(sub.key);
                            return (
                              <div key={sub.key} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, padding: '6px 10px', borderRadius: 8, background: 'rgba(0, 18, 46, 0.72)', border: '1px solid rgba(36, 206, 255, 0.25)' }}>
                                <span style={{ fontSize: 12.5, color: '#EAF6FF' }}>
                                  <strong>{sub.title}</strong> · {sub.durationMinutes} min · {subItemXpReward(act, sub) > 0 ? `+${subItemXpReward(act, sub)} XP` : 'No XP'}
                                </span>
                                {subDone ? (
                                  <span className="badge badge-emerald">Done</span>
                                ) : (
                                  <button
                                    type="button"
                                    className="btn btn-sm btn-cyan"
                                    disabled={busyId === act.id}
                                    onClick={() => setCompleteModal({
                                      activity: act, subKey: sub.key, notes: '', durationMinutes: String(sub.durationMinutes),
                                      breakMinutesTaken: '', practiceQuestionsSolved: '', syllabusTopicsText: '', muscleGroup: '',
                                    })}
                                  >
                                    Complete {subItemXpReward(act, sub) > 0 ? `+${subItemXpReward(act, sub)} XP` : ''}
                                  </button>
                                )}
                              </div>
                            );
                          })}
                        </div>
                      )}

                      {/* Flexible Free-Period quick-add presets for College block */}
                      {act.category === 'COLLEGE' && (
                        <div style={{ marginTop: 10 }}>
                          <div style={{ fontSize: 11.5, color: 'var(--text-accent-cyan)', marginBottom: 6 }}>Add a flexible activity during an actual free period (does not overwrite class):</div>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {COLLEGE_FREE_PRESETS.map((pr) => (
                              <button
                                key={pr.title}
                                type="button"
                                className="btn btn-sm"
                                style={{ fontSize: 11 }}
                                onClick={() => setEditor({
                                  ...EMPTY_FORM,
                                  dayGroup: act.dayGroup,
                                  title: pr.title,
                                  category: pr.category,
                                  xpReward: pr.xpReward,
                                  startTime: '12:00',
                                  endTime: '12:30',
                                  flexibleSlot: true,
                                })}
                              >
                                + {pr.title.replace(' (Free Period)', '')}
                              </button>
                            ))}
                          </div>
                        </div>
                      )}
                      {/* Flexible Saturday personal-development quick-add presets */}
                      {act.category === 'FLEXIBLE_DEV' && (
                        <div style={{ marginTop: 10 }}>
                          <div style={{ fontSize: 11.5, color: 'var(--text-accent-purple)', marginBottom: 6 }}>Add custom blocks inside this open weekend window:</div>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                            {SATURDAY_FLEX_PRESETS.map((pr) => (
                              <button
                                key={pr.title}
                                type="button"
                                className="btn btn-sm"
                                style={{ fontSize: 11 }}
                                onClick={() => setEditor({
                                  ...EMPTY_FORM,
                                  dayGroup: act.dayGroup,
                                  title: pr.title,
                                  category: pr.category,
                                  xpReward: pr.xpReward,
                                  startTime: '09:00',
                                  endTime: '10:00',
                                  flexibleSlot: true,
                                })}
                              >
                                + {pr.title}
                              </button>
                            ))}
                          </div>
                        </div>
                      )}
                    </div>

                    {/* Action Controls */}
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 6, alignItems: 'flex-end', minWidth: 150 }}>
                      {act.trainingPlan ? (
                        <button type="button" className="btn btn-sm btn-cyan" onClick={() => navigate('/physical')}>
                          <Dumbbell size={12} /> Open Strength Training
                        </button>
                      ) : (
                        <>
                          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                            {status !== 'COMPLETED' && act.enabled && (
                              <>
                                <button type="button" className="btn btn-sm" onClick={() => handleStart(act)} disabled={busyId === act.id}>
                                  <Play size={12} /> Start
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-sm btn-cyan"
                                  disabled={busyId === act.id}
                                  onClick={() => setCompleteModal({
                                    activity: act, subKey: null, notes: '', durationMinutes: '',
                                    breakMinutesTaken: '', practiceQuestionsSolved: '', syllabusTopicsText: '', muscleGroup: act.muscleGroupHint || '',
                                  })}
                                >
                                  <CheckCircle2 size={12} /> Complete
                                </button>
                                <button type="button" className="btn btn-sm" onClick={() => handleSkip(act)} disabled={busyId === act.id}>
                                  <SkipForward size={12} /> Skip
                                </button>
                              </>
                            )}
                          </div>
                          <div style={{ display: 'flex', gap: 5, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                            <button type="button" className="btn btn-sm" title={act.enabled ? 'Pause activity' : 'Resume activity'} onClick={() => handleToggleActivityEnabled(act)}>
                              {act.enabled ? <Pause size={12} color="#FFD36A" /> : <Play size={12} color="#38E5A9" />}
                            </button>
                            <button type="button" className="btn btn-sm" title="Toggle reminder" onClick={() => handleToggleActivityBell(act)}>
                              {act.notificationEnabled ? <Bell size={12} color="#24CEFF" /> : <BellOff size={12} color="#91AAC8" />}
                            </button>
                            <button type="button" className="btn btn-sm" title="Reschedule" onClick={() => setRescheduleModal({ activity: act, startTime: act.startTime, endTime: act.endTime, dayGroup: act.dayGroup })}>
                              <Clock size={12} />
                            </button>
                            <button type="button" className="btn btn-sm" title="Edit" onClick={() => openEditModal(act)}>
                              <Edit3 size={12} />
                            </button>
                            <button type="button" className="btn btn-sm" title="Delete" onClick={() => handleDelete(act)}>
                              <Trash2 size={12} color="#FF659D" />
                            </button>
                          </div>
                        </>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}

            {/* Upcoming Reminders panel */}
            <div className="rpg-card">
              <strong className="rpg-title" style={{ fontSize: 14.5, color: 'var(--text-primary)' }}>Upcoming Reminders ({upcomingReminders.length})</strong>
              <div style={{ display: 'grid', gap: 6, marginTop: 8, fontSize: 12.5 }}>
                {upcomingReminders.map((a) => (
                  <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)' }}>
                    <span>{format12h(a.startTime)} — {a.title}</span>
                    <span style={{ color: 'var(--text-muted)' }}>offset {a.reminderOffsetMinutes || 0}m</span>
                  </div>
                ))}
                {upcomingReminders.length === 0 && <span style={{ color: 'var(--text-muted)' }}>No reminders enabled for this day.</span>}
              </div>
            </div>
          </div>
        )}

        {/* TAB 2: TOP 3, FOCUS MODE & DISTRACTIONS */}
        {tab === 'FOCUS' && (
          <div style={{ display: 'grid', gap: 16 }}>
        {loadError && !view && (
          <ConnectionError
            message={loadError}
            onRetry={() => loadSchedule(selectedDate, dayGroup)}
            retrying={loading}
          />
        )}
        {loading && !view && (
          <PageLoading
            title="Loading Personal Timetable…"
            subtitle="Fetching your daily activities, focus quests, and completion history."
            cards={3}
            compact
          />
        )}
            <div className="rpg-card blue-frame">
              <div className="card-header" style={{ marginBottom: 8 }}>
                <h3 className="rpg-title" style={{ fontSize: 16.5, display: 'flex', alignItems: 'center', gap: 8, color: '#FFD36A' }}>
                  <Target size={18} color="#FFD36A" /> Daily Top Three Goals ({view?.selectedDate})
                </h3>
                <button type="button" className="btn btn-sm btn-cyan" onClick={handleSaveReview}>Save Top 3</button>
              </div>
              <div style={{ display: 'grid', gap: 10 }}>
                {[
                  ['govExamTask', 'govDone', '1. Most important government exam task'],
                  ['academicOrTechTask', 'academicDone', '2. Most important academic or technical task'],
                  ['personalDevTask', 'personalDone', '3. Most important personal development task'],
                ].map(([tk, dk, placeholder]) => (
                  <div key={tk} style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <input type="checkbox" checked={reviewForm[dk]} onChange={(e) => setReviewForm((f) => ({ ...f, [dk]: e.target.checked }))} />
                    <input
                      className="form-control"
                      placeholder={placeholder}
                      value={reviewForm[tk]}
                      onChange={(e) => setReviewForm((f) => ({ ...f, [tk]: e.target.value }))}
                    />
                  </div>
                ))}
              </div>
            </div>

            <FocusModePanel
              focusSettings={view?.schedule?.focusSettings}
              onSettingsSaved={() => loadSchedule(view?.selectedDate, view?.dayGroup)}
              onSessionCompleted={loadWeekly}
            />

            <div className="rpg-card">
              <div className="card-header" style={{ marginBottom: 8 }}>
                <strong className="rpg-title" style={{ fontSize: 15, color: 'var(--text-primary)' }}>Distraction Tracker (Awareness, No Penalty)</strong>
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 10 }}>
                <select className="form-control" style={{ width: 190 }} value={distractionForm.type} onChange={(e) => setDistractionForm((f) => ({ ...f, type: e.target.value }))}>
                  <option value="PHONE">Phone distraction</option>
                  <option value="SOCIAL_MEDIA">Social media distraction</option>
                  <option value="BROWSING">Unnecessary browsing</option>
                  <option value="INTERRUPTION">Unplanned interruption</option>
                </select>
                <input type="number" min={1} max={480} className="form-control" style={{ width: 90 }} value={distractionForm.minutes} onChange={(e) => setDistractionForm((f) => ({ ...f, minutes: e.target.value }))} />
                <input className="form-control" style={{ flex: 1, minWidth: 160 }} placeholder="Optional note" value={distractionForm.note} onChange={(e) => setDistractionForm((f) => ({ ...f, note: e.target.value }))} />
                <button type="button" className="btn btn-sm btn-cyan" onClick={handleAddDistraction}>Log</button>
              </div>
              {(view?.todayReview?.distractions || []).length === 0 ? (
                <p style={{ fontSize: 12.5, color: 'var(--text-muted)', margin: 0 }}>No distractions logged today.</p>
              ) : (
                <div style={{ display: 'grid', gap: 6, fontSize: 12.5 }}>
                  {view.todayReview.distractions.map((d) => (
                    <div key={d.id} style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--text-secondary)' }}>
                      <span>{d.type} — {d.minutes}m{d.note ? ` · ${d.note}` : ''}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {/* TAB 3: END-OF-DAY REVIEW */}
        {tab === 'REVIEW' && (
          <div className="rpg-card blue-frame" style={{ display: 'grid', gap: 12 }}>
            <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--text-primary)', margin: 0 }}>
              End-of-Day Review ({view?.selectedDate})
            </h3>
            {[
              ['completedSummary', 'What did I complete?'],
              ['learnedSummary', 'What did I learn?'],
              ['distractedBySummary', 'What distracted me?'],
              ['improveTomorrow', 'What should I improve tomorrow?'],
              ['tomorrowTopTask', "What is tomorrow's most important task?"],
            ].map(([field, label]) => (
              <div key={field}>
                <label style={{ display: 'block', fontSize: 12.5, color: 'var(--text-secondary)', marginBottom: 4 }}>{label}</label>
                <textarea
                  className="form-control"
                  rows={2}
                  value={reviewForm[field]}
                  onChange={(e) => setReviewForm((f) => ({ ...f, [field]: e.target.value }))}
                />
              </div>
            ))}
            <div>
              <button type="button" className="btn btn-cyan" onClick={handleSaveReview}>Save Daily Review</button>
            </div>
          </div>
        )}

        {/* TAB 4: WEEKLY PROGRESS */}
        {tab === 'WEEKLY' && (
          <div className="rpg-card blue-frame" style={{ display: 'grid', gap: 12 }}>
            <div className="card-header" style={{ marginBottom: 4 }}>
              <h3 className="rpg-title" style={{ fontSize: 17, display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-primary)' }}>
                <TrendingUp size={18} color="#24CEFF" /> Weekly Progress ({weekly?.startDate || '...'} → {weekly?.endDate || '...'})
              </h3>
              <button type="button" className="btn btn-sm" onClick={loadWeekly}>Refresh</button>
            </div>
            {weekly ? (
              <>
                <div className="grid-4" style={{ gap: 10 }}>
                  {[
                    ['Completed Quests', weekly.completedQuests],
                    ['Schedule/Focus XP', `+${weekly.xpEarned}`],
                    ['Gov Exam Study', `${weekly.govExamStudyHours} hrs`],
                    ['Reading Time', `${weekly.readingMinutes} min`],
                    ['Workout Sessions', weekly.workoutSessions],
                    ['YouTube Tasks', weekly.youtubeTasks],
                    ['College Tasks', weekly.collegeTasksCompleted],
                    ['Focus Sessions', `${weekly.focusSessions} (${weekly.focusMinutes}m)`],
                    ['Skipped / Missed', weekly.skippedOrMissed],
                    ['Rescheduled', weekly.rescheduledCount],
                    ['Daily Reviews', weekly.reviewsSubmitted],
                    ['Distraction Time', `${weekly.totalDistractionMinutes} min`],
                  ].map(([lbl, val]) => (
                    <div key={lbl} style={{ padding: '10px 12px', borderRadius: 10, background: 'rgba(0, 18, 46, 0.78)', border: '1px solid rgba(55, 170, 255, 0.3)' }}>
                      <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{lbl}</div>
                      <div className="mono" style={{ fontSize: 18, fontWeight: 800, color: 'var(--text-primary)', marginTop: 2 }}>{val}</div>
                    </div>
                  ))}
                </div>
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                  <strong>Weekly Distraction Pattern (gentle awareness):</strong>{' '}
                  Phone: {weekly.distractionCounts?.PHONE || 0} · Social Media: {weekly.distractionCounts?.SOCIAL_MEDIA || 0} · Browsing: {weekly.distractionCounts?.BROWSING || 0} · Interruptions: {weekly.distractionCounts?.INTERRUPTION || 0}
                </div>
              </>
            ) : <p style={{ color: 'var(--text-muted)' }}>Loading weekly summary...</p>}
          </div>
        )}

        {/* TAB 4B: MONTHLY VIEW */}
        {tab === 'MONTHLY' && (
          <div className="rpg-card blue-frame" style={{ display: 'grid', gap: 12 }}>
            <div className="card-header" style={{ marginBottom: 4, flexWrap: 'wrap', gap: 8 }}>
              <h3 className="rpg-title" style={{ fontSize: 17, display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-primary)', margin: 0 }}>
                <CalendarClock size={18} color="#24CEFF" /> Monthly Schedule Overview ({monthly?.month || monthKey})
              </h3>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                <button type="button" className="btn btn-sm" onClick={() => shiftMonth(-1)}>Prev</button>
                <button type="button" className="btn btn-sm" onClick={() => loadMonthly(monthKey)}>Refresh</button>
                <button type="button" className="btn btn-sm" onClick={() => shiftMonth(1)}>Next</button>
              </div>
            </div>

            {monthlyLoading && !monthly ? (
              <div style={{ padding: 24, textAlign: 'center', color: 'var(--text-accent-cyan)' }}>Loading monthly progress...</div>
            ) : monthly ? (
              <>
                <div className="grid-4" style={{ gap: 10 }}>
                  {[
                    ['Active Days', monthly.activeDays ?? 0],
                    ['Completed Quests', monthly.totalCompleted ?? 0],
                    ['Month XP Earned', `+${monthly.totalXpEarned ?? 0}`],
                    ['Focus Sessions', `${monthly.focusSessions ?? 0} (${monthly.focusMinutes ?? 0}m)`],
                    ['Daily Reviews', monthly.reviewsSubmitted ?? 0],
                    ['Skipped (No Penalty)', monthly.totalSkipped ?? 0],
                  ].map(([lbl, val]) => (
                    <div key={lbl} style={{ padding: '10px 12px', borderRadius: 10, background: 'rgba(0, 18, 46, 0.78)', border: '1px solid rgba(55, 170, 255, 0.3)' }}>
                      <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{lbl}</div>
                      <div className="mono" style={{ fontSize: 18, fontWeight: 800, color: 'var(--text-primary)', marginTop: 2 }}>{val}</div>
                    </div>
                  ))}
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: 6, fontSize: 11, color: 'var(--text-muted)', textAlign: 'center', fontWeight: 700 }}>
                  {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((d) => <div key={d}>{d}</div>)}
                </div>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: 6 }}>
                  {Array.from({ length: monthly.firstDayOffset || 0 }).map((_, i) => (
                    <div key={`pad-${i}`} style={{ minHeight: 54 }} />
                  ))}
                  {(monthly.days || []).map((cell) => {
                    const isToday = cell.date === view?.todayDateIst;
                    const active = cell.completedCount > 0 || cell.xpEarned > 0;
                    const bg = isToday
                      ? 'rgba(36, 206, 255, 0.22)'
                      : active
                        ? 'rgba(56, 229, 169, 0.14)'
                        : cell.dayGroup === 'SUNDAY'
                          ? 'rgba(163, 78, 255, 0.1)'
                          : 'rgba(0, 18, 46, 0.62)';
                    const border = isToday
                      ? '1px solid #24CEFF'
                      : active
                        ? '1px solid rgba(56, 229, 169, 0.5)'
                        : '1px solid rgba(55, 170, 255, 0.22)';
                    return (
                      <button
                        key={cell.date}
                        type="button"
                        onClick={() => {
                          setSelectedDate(cell.date);
                          setDayGroup(cell.dayGroup);
                          loadSchedule(cell.date, cell.dayGroup);
                          setTab('TIMELINE');
                        }}
                        style={{
                          minHeight: 58,
                          padding: '6px 4px',
                          borderRadius: 8,
                          background: bg,
                          border,
                          color: 'var(--text-primary)',
                          cursor: 'pointer',
                          textAlign: 'left',
                          display: 'flex',
                          flexDirection: 'column',
                          justifyContent: 'space-between',
                        }}
                        title={`${cell.date} (${cell.dayGroup}) — click to open daily timeline`}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, fontWeight: 700 }}>
                          <span>{cell.dayOfMonth}</span>
                          {cell.dayGroup === 'SATURDAY' && <span style={{ color: 'var(--text-accent-cyan)', fontSize: 9 }}>DEV</span>}
                          {cell.dayGroup === 'SUNDAY' && <span style={{ color: 'var(--text-accent-purple)', fontSize: 9 }}>FT</span>}
                        </div>
                        <div style={{ fontSize: 10, color: cell.xpEarned > 0 ? '#FFD36A' : '#7EA2C6' }}>
                          {cell.xpEarned > 0 ? `+${cell.xpEarned} XP` : cell.completedCount > 0 ? `${cell.completedCount} done` : '—'}
                        </div>
                      </button>
                    );
                  })}
                </div>
                <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>
                  Click any calendar day to inspect or edit its schedule. Mon–Fri: College routine · Saturday (DEV): Personal development · Sunday (FT): Full-time pharmacy work.
                </div>
              </>
            ) : (
              <p style={{ color: 'var(--text-muted)' }}>No monthly data yet. Complete any scheduled activity to track monthly progress.</p>
            )}
          </div>
        )}

        {/* TAB 5: NOTIFICATIONS */}
        {tab === 'NOTIFICATIONS' && (
          <div className="rpg-card blue-frame" style={{ display: 'grid', gap: 12 }}>
            <div className="card-header">
              <h3 className="rpg-title" style={{ fontSize: 17, color: 'var(--text-primary)' }}>Notification & Timezone Settings</h3>
              <button type="button" className="btn btn-sm btn-cyan" onClick={handleRequestNotifPerm}>Request Permission</button>
            </div>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
              Timezone: <strong>Asia/Kolkata (IST)</strong> · Permission status: <strong>{permStatus}</strong>
              {notifSyncNote && <div style={{ color: 'var(--text-accent-cyan)', marginTop: 4 }}>{notifSyncNote}</div>}
            </div>
            <div className="alert alert-info" style={{ fontSize: 12 }}>
              <Flame size={14} /> Platform reality: Desktop/mobile browsers & PWAs can show notifications while open or supported by OS push; closed-tab background alarms are guaranteed only inside the Android Capacitor APK via local notifications.
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button
                type="button"
                className="btn btn-sm"
                onClick={() => triggerInstantDeviceNotification('LIFEQUEST Test Reminder', 'Schedule notifications are working on this device.')}
              >
                Send Test Reminder
              </button>
            </div>
          </div>
        )}
      </div>

      {/* ADD / EDIT ACTIVITY MODAL */}
      {editor && (
        <div className="modal-backdrop" onClick={() => setEditor(null)}>
          <div className="modal-panel" style={{ maxWidth: 560, width: '95%' }} onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ marginTop: 0 }}>{editor.id ? 'Edit Activity' : 'Add Activity'}</h3>
            <div style={{ display: 'grid', gap: 10 }}>
              <input className="form-control" placeholder="Activity title" value={editor.title} onChange={(e) => {
                const title = e.target.value;
                setEditor({
                  ...editor,
                  title,
                  xpReward: canEarnScheduleXp(editor.category, title) ? editor.xpReward : 0,
                });
              }} />
              <div className="grid-2" style={{ gap: 8 }}>
                <select className="form-control" value={editor.dayGroup} onChange={(e) => setEditor({ ...editor, dayGroup: e.target.value })}>
                  <option value="WEEKDAY">Mon–Fri (Weekday)</option>
                  <option value="SATURDAY">Saturday</option>
                  <option value="SUNDAY">Sunday</option>
                </select>
                <select className="form-control" value={editor.category} onChange={(e) => {
                  const category = e.target.value;
                  setEditor({
                    ...editor,
                    category,
                    xpReward: canEarnScheduleXp(category, editor.title)
                      ? editor.xpReward || defaultXpForCategory(category)
                      : 0,
                  });
                }}>
                  {CATEGORY_OPTIONS.map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div className="grid-3" style={{ gap: 8 }}>
                <input type="time" className="form-control" value={editor.startTime} onChange={(e) => setEditor({ ...editor, startTime: e.target.value })} />
                <input type="time" className="form-control" value={editor.endTime} onChange={(e) => setEditor({ ...editor, endTime: e.target.value })} />
                <input type="number" min={0} max={50} className="form-control" placeholder="XP"
                  value={editorXpEnabled ? editor.xpReward : 0}
                  disabled={!editorXpEnabled}
                  onChange={(e) => setEditor({ ...editor, xpReward: e.target.value })} />
              </div>
              <textarea className="form-control" rows={2} placeholder="Description" value={editor.description} onChange={(e) => setEditor({ ...editor, description: e.target.value })} />
              <textarea className="form-control" rows={3} placeholder="Checklist steps (one per line)" value={editor.checklistText} onChange={(e) => setEditor({ ...editor, checklistText: e.target.value })} />
              <div className="grid-2" style={{ gap: 8 }}>
                <input className="form-control" placeholder="Notification message" value={editor.notificationMessage} onChange={(e) => setEditor({ ...editor, notificationMessage: e.target.value })} />
                <input type="number" min={-60} max={30} className="form-control" placeholder="Offset min (e.g. -5)" value={editor.reminderOffsetMinutes} onChange={(e) => setEditor({ ...editor, reminderOffsetMinutes: e.target.value })} />
              </div>
              <input className="form-control" placeholder="Muscle group hint for workouts (optional, e.g. Chest)" value={editor.muscleGroupHint} onChange={(e) => setEditor({ ...editor, muscleGroupHint: e.target.value })} />
              <label style={{ fontSize: 12.5, display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" checked={editor.enabled !== false} onChange={(e) => setEditor({ ...editor, enabled: e.target.checked })} />
                Activity enabled (uncheck to pause activity & alerts)
              </label>
              <label style={{ fontSize: 12.5, display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" checked={editor.notificationEnabled} onChange={(e) => setEditor({ ...editor, notificationEnabled: e.target.checked })} />
                Enable start notification
              </label>

              {/* Editable Sub-items (e.g. 5:00–6:00 AM Learning Hour) */}
              {editor.subItems?.length > 0 && (
                <div style={{ display: 'grid', gap: 6, padding: 10, borderRadius: 8, background: 'rgba(0,18,46,0.6)' }}>
                  <strong style={{ fontSize: 12 }}>Sub-block durations (minutes) & XP:</strong>
                  {editor.subItems.map((si, idx) => (
                    <div key={si.key || idx} style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                      <input className="form-control" value={si.title} onChange={(e) => {
                        const next = [...editor.subItems]; next[idx] = { ...si, title: e.target.value }; setEditor({ ...editor, subItems: next });
                      }} />
                      <input type="number" min={1} max={180} className="form-control" style={{ width: 68 }} value={si.durationMinutes} onChange={(e) => {
                        const next = [...editor.subItems]; next[idx] = { ...si, durationMinutes: Number(e.target.value) || 10 }; setEditor({ ...editor, subItems: next });
                      }} />
                      <input type="number" min={0} max={20} className="form-control" style={{ width: 60 }} value={si.xpReward} onChange={(e) => {
                        const next = [...editor.subItems]; next[idx] = { ...si, xpReward: Number(e.target.value) || 0 }; setEditor({ ...editor, subItems: next });
                      }} />
                    </div>
                  ))}
                </div>
              )}

              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
                <button type="button" className="btn" onClick={() => setEditor(null)}>Cancel</button>
                <button type="button" className="btn btn-cyan" onClick={handleSaveEditor}>Save Activity</button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* COMPLETE ACTIVITY MODAL */}
      {completeModal && (
        <div className="modal-backdrop" onClick={() => setCompleteModal(null)}>
          <div className="modal-panel" style={{ maxWidth: 460, width: '95%' }} onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ marginTop: 0 }}>Confirm Completion</h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              <strong>{completeModal.activity.title}</strong>{completeModal.subKey ? ` → ${completeModal.subKey}` : ''} ({view?.selectedDate})
            </p>
            <div style={{ display: 'grid', gap: 8 }}>
              <textarea className="form-control" rows={2} placeholder="Notes / what did you complete?" value={completeModal.notes} onChange={(e) => setCompleteModal({ ...completeModal, notes: e.target.value })} />
              <div className="grid-2" style={{ gap: 8 }}>
                <input type="number" min={1} className="form-control" placeholder="Duration (min)" value={completeModal.durationMinutes} onChange={(e) => setCompleteModal({ ...completeModal, durationMinutes: e.target.value })} />
                {completeModal.activity.category === 'PHARMACY_WORK' && (
                  <input type="number" min={0} className="form-control" placeholder="Breaks taken (min)" value={completeModal.breakMinutesTaken} onChange={(e) => setCompleteModal({ ...completeModal, breakMinutesTaken: e.target.value })} />
                )}
                {completeModal.activity.category === 'GOV_PREP' && (
                  <input type="number" min={0} className="form-control" placeholder="Questions solved" value={completeModal.practiceQuestionsSolved} onChange={(e) => setCompleteModal({ ...completeModal, practiceQuestionsSolved: e.target.value })} />
                )}
                {completeModal.activity.category === 'WORKOUT' && (
                  <input className="form-control" placeholder="Muscle group (e.g. Push)" value={completeModal.muscleGroup} onChange={(e) => setCompleteModal({ ...completeModal, muscleGroup: e.target.value })} />
                )}
              </div>
              {completeModal.activity.category === 'GOV_PREP' && (
                <input className="form-control" placeholder="Syllabus topics (comma separated)" value={completeModal.syllabusTopicsText} onChange={(e) => setCompleteModal({ ...completeModal, syllabusTopicsText: e.target.value })} />
              )}
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end', marginTop: 6 }}>
                <button type="button" className="btn" onClick={() => setCompleteModal(null)}>Cancel</button>
                <button type="button" className="btn btn-cyan" disabled={busyId === completeModal.activity.id} onClick={handleConfirmComplete}>
                  Confirm & Claim XP
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* RESCHEDULE MODAL */}
      {rescheduleModal && (
        <div className="modal-backdrop" onClick={() => setRescheduleModal(null)}>
          <div className="modal-panel" style={{ maxWidth: 400, width: '95%' }} onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ marginTop: 0 }}>Reschedule: {rescheduleModal.activity.title}</h3>
            <div style={{ display: 'grid', gap: 8 }}>
              <select className="form-control" value={rescheduleModal.dayGroup} onChange={(e) => setRescheduleModal({ ...rescheduleModal, dayGroup: e.target.value })}>
                <option value="WEEKDAY">Mon–Fri</option>
                <option value="SATURDAY">Saturday</option>
                <option value="SUNDAY">Sunday</option>
              </select>
              <div className="grid-2" style={{ gap: 8 }}>
                <input type="time" className="form-control" value={rescheduleModal.startTime} onChange={(e) => setRescheduleModal({ ...rescheduleModal, startTime: e.target.value })} />
                <input type="time" className="form-control" value={rescheduleModal.endTime} onChange={(e) => setRescheduleModal({ ...rescheduleModal, endTime: e.target.value })} />
              </div>
              <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end', marginTop: 6 }}>
                <button type="button" className="btn" onClick={() => setRescheduleModal(null)}>Cancel</button>
                <button type="button" className="btn btn-cyan" onClick={handleRescheduleSave}>Move Activity</button>
              </div>
            </div>
          </div>
        </div>
      )}
      {/* CONFIRM RESTORE DEFAULTS MODAL */}
      {confirmRestoreOpen && (
        <div className="modal-backdrop" onClick={() => setConfirmRestoreOpen(false)}>
          <div className="modal-panel" style={{ maxWidth: 440, width: '95%' }} onClick={(e) => e.stopPropagation()}>
            <h3 className="rpg-title" style={{ marginTop: 0 }}>Confirm Restore Defaults</h3>
            <p style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              Restore your personal Mon–Fri, Saturday, and Sunday default timetable blocks? Edited default seeded items will be reset, while custom activities you added manually will be preserved.
            </p>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end', marginTop: 10 }}>
              <button type="button" className="btn" onClick={() => setConfirmRestoreOpen(false)}>Cancel</button>
              <button type="button" className="btn btn-cyan" onClick={handleRestoreDefaults}>Confirm Restore</button>
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
