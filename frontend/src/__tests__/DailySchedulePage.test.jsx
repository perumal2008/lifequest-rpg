import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import { apiClient } from '../services/apiClient';

function mockAuthSession() {
  localStorage.setItem('lifequest_session', JSON.stringify({
    userId: 'u1',
    email: 'test@example.com',
    playerName: 'Tester',
    onboardingCompleted: true,
    accessToken: 'fake.jwt.token',
    refreshToken: 'refresh-tok',
  }));
}

function baseGetMock(schedulePayload) {
  return (url) => {
    if (url.startsWith('/schedule?')) {
      return Promise.resolve({ data: { data: schedulePayload } });
    }
    if (url.startsWith('/schedule/progress/weekly')) {
      return Promise.resolve({ data: { data: { startDate: '2026-12-13', endDate: '2026-12-19', completedQuests: 0, xpEarned: 0, govExamStudyHours: 0, readingMinutes: 0, workoutSessions: 0, youtubeTasks: 0, collegeTasksCompleted: 0, focusSessions: 0, focusMinutes: 0, skippedOrMissed: 0, rescheduledCount: 0, reviewsSubmitted: 0, totalDistractionMinutes: 0, distractionCounts: {} } } });
    }
    if (url.startsWith('/schedule/progress/monthly')) {
      return Promise.resolve({ data: { data: { month: '2026-12', startDate: '2026-12-01', endDate: '2026-12-31', firstDayOffset: 1, totalCompleted: 2, totalSkipped: 0, totalXpEarned: 10, activeDays: 1, focusSessions: 1, focusMinutes: 25, reviewsSubmitted: 1, days: [{ date: '2026-12-21', dayOfMonth: 21, dayOfWeek: 'MON', dayGroup: 'WEEKDAY', completedCount: 2, xpEarned: 10, hasReview: true }] } } });
    }
    if (url === '/player/dashboard-bootstrap') {
      return Promise.resolve({ data: { data: { stats: { level: 1, rank: 'Beginner', totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0 }, profileView: { profile: { playerName: 'Tester', level: 1, rank: 'Beginner', avatarUrl: 'crest:vanguard' }, primaryClassDisplay: 'Balanced Specialist' }, schedule: schedulePayload } } });
    }
    if (url === '/player/profile') {
      return Promise.resolve({ data: { data: { profile: { playerName: 'Tester', level: 1, rank: 'Beginner', avatarUrl: 'crest:vanguard' }, primaryClassDisplay: 'Balanced Specialist' } } });
    }
    if (url === '/notifications') {
      return Promise.resolve({ data: { data: { unreadCount: 0, items: [] } } });
    }
    if (url === '/skills/progress') {
      return Promise.resolve({ data: { data: { totalUnlocked: 0, totalSkills: 76 } } });
    }
    if (url === '/player/attributes' || url === '/achievements') {
      return Promise.resolve({ data: { data: [] } });
    }
    return Promise.resolve({ data: { data: {} } });
  };
}

describe('DailySchedulePage UI & Permission Checks', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('handles denied notification permission gracefully and hides Restore Defaults for non-owners', async () => {
    mockAuthSession();
    vi.stubGlobal('Notification', { permission: 'denied', requestPermission: vi.fn().mockResolvedValue('denied') });

    vi.spyOn(apiClient, 'get').mockImplementation(baseGetMock({
      schedule: { paused: false, focusSettings: { focusMinutes: 25, breakMinutes: 5, altFocusMinutes: 30 } },
      isPersonalDefaultAccount: false,
      timezone: 'Asia/Kolkata',
      todayDateIst: '2026-12-26',
      selectedDate: '2026-12-26',
      dayOfWeek: 'SATURDAY',
      dayGroup: 'SATURDAY',
      activities: [
        {
          id: 'flex1',
          dayGroup: 'SATURDAY',
          title: 'Flexible personal-development time',
          category: 'FLEXIBLE_DEV',
          startTime: '07:00',
          endTime: '17:00',
          xpReward: 0,
          enabled: true,
          notificationEnabled: true,
          checklistSteps: ['Government exam preparation', 'Technical learning'],
          subItems: [],
        },
      ],
      completions: {},
      currentActivity: null,
      nextActivity: null,
      secondsToNext: null,
      sleepDurationHours: 0,
      sleepHealthNotice: null,
      overlapWarnings: [],
      consecutiveWorkoutWarnings: [],
      dailyProgress: { questCount: 0, completedCount: 0, skippedCount: 0, completionPercent: 0, xpEarnedToday: 0 },
      notificationPref: { scheduleRemindersEnabled: true, inAppEnabled: true },
      todayReview: { topThree: {}, distractions: [] },
    }));

    window.history.pushState({}, '', '/schedule');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText('Flexible personal-development time')).toBeInTheDocument();
    }, { timeout: 3000 });
    expect(screen.getByText(/\+ Technical Learning/i)).toBeInTheDocument();
    expect(screen.getByText(/Browser notifications are blocked/i)).toBeInTheDocument();
    expect(screen.queryByText(/Restore Defaults/i)).not.toBeInTheDocument();
    expect(screen.getByText(/Level 1\+ Unlocked/i)).toBeInTheDocument();
    expect(screen.getAllByText('Schedule').length).toBeGreaterThanOrEqual(1);
    fireEvent.click(screen.getByText('Monthly View'));
    await waitFor(() => {
      expect(screen.getByText(/Monthly Schedule Overview/i)).toBeInTheDocument();
    });
  });

  it('shows gentle 6-hour sleep notice and confirms before Restore Defaults for owner account', async () => {
    mockAuthSession();
    vi.stubGlobal('Notification', { permission: 'default', requestPermission: vi.fn().mockResolvedValue('granted') });
    const postSpy = vi.spyOn(apiClient, 'post').mockResolvedValue({ data: { data: {} } });

    vi.spyOn(apiClient, 'get').mockImplementation(baseGetMock({
      schedule: { paused: false, focusSettings: { focusMinutes: 25, breakMinutes: 5, altFocusMinutes: 30 } },
      isPersonalDefaultAccount: true,
      timezone: 'Asia/Kolkata',
      todayDateIst: '2026-12-21',
      selectedDate: '2026-12-21',
      dayOfWeek: 'MONDAY',
      dayGroup: 'WEEKDAY',
      activities: [
        {
          id: 'med1',
          dayGroup: 'WEEKDAY',
          title: 'Meditation and focus training',
          category: 'MEDITATION',
          startTime: '04:30',
          endTime: '04:40',
          xpReward: 3,
          enabled: true,
          notificationEnabled: true,
          checklistSteps: ['Sit comfortably.', 'Breathe naturally.'],
          subItems: [],
        },
        {
          id: 'break1',
          dayGroup: 'WEEKDAY',
          title: 'Short Break',
          category: 'BREAK',
          startTime: '04:40',
          endTime: '05:00',
          xpReward: 99,
          enabled: true,
          notificationEnabled: true,
          checklistSteps: [],
          subItems: [],
        },
      ],
      completions: {},
      currentActivity: null,
      nextActivity: null,
      secondsToNext: 600,
      sleepDurationHours: 6.0,
      sleepHealthNotice: 'Gentle recovery note: your configured sleep window is 6.0 hours. Six hours may be insufficient for many adults.',
      overlapWarnings: [],
      consecutiveWorkoutWarnings: [],
      dailyProgress: { questCount: 1, completedCount: 0, skippedCount: 0, completionPercent: 0, xpEarnedToday: 0 },
      notificationPref: { scheduleRemindersEnabled: true, inAppEnabled: true },
      todayReview: { topThree: {}, distractions: [] },
    }));

    window.history.pushState({}, '', '/schedule');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText('Meditation and focus training')).toBeInTheDocument();
    });
    expect(screen.getByText(/Six hours may be insufficient for many adults/i)).toBeInTheDocument();
    expect(screen.getByText(/\+3 XP/i)).toBeInTheDocument();
    expect(screen.getByText('No XP')).toBeInTheDocument();
    expect(screen.queryByText(/\+99 XP/i)).not.toBeInTheDocument();

    fireEvent.click(screen.getByText(/Restore Defaults/i));
    expect(screen.getByText(/Confirm Restore Defaults/i)).toBeInTheDocument();
    expect(postSpy).not.toHaveBeenCalledWith('/schedule/restore-defaults', expect.anything());
  });
});
