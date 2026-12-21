import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import TodayTrainingSection from '../components/TodayTrainingSection';
import { apiClient } from '../services/apiClient';

vi.mock('../context/GameUiContext', () => ({
  useGameUi: () => ({ refreshGameHud: vi.fn(), setHudStats: vi.fn(), showReward: vi.fn() }),
}));

vi.mock('../context/ToastContext', () => ({
  useToast: () => ({ addToast: vi.fn() }),
}));

const createDashboard = (status = 'NOT_STARTED') => ({
  todaySession: {
    id: 'training-session-1',
    sessionDate: '2026-12-21',
    dayOfWeek: 'MONDAY',
    sessionTitle: 'Upper Body Push Strength',
    focusType: 'PUSH',
    selectedSector: 'PUSH',
    trainingStage: 'BEGINNER',
    difficultyTier: 'BEGINNER',
    estimatedMinutes: 30,
    xpReward: 20,
    totalXpEarned: 0,
    status,
    muscleGroups: ['Chest', 'Shoulders'],
    warmupSteps: ['March in place'],
    warmupCompleted: false,
    exercises: [],
    cooldownSteps: [],
  },
  progressState: { trainingStage: 'BEGINNER', selectedStrengthSector: 'PUSH' },
  weeklyCalendar: [],
  ladders: {},
  personalRecords: [],
  impossibleChallengeUnlocked: false,
  weeklyWorkoutCount: 0,
  monthlyWorkoutCount: 0,
  totalWorkoutXp: 0,
});

describe('TodayTrainingSection sector selection', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('saves a selected sector and current difficulty to the authenticated API', async () => {
    vi.spyOn(apiClient, 'get').mockImplementation((url) => Promise.resolve({
      data: { data: url === '/training/dashboard' ? createDashboard() : [] },
    }));
    const put = vi.spyOn(apiClient, 'put').mockResolvedValue({ data: { data: {} } });

    render(<TodayTrainingSection />);
    const pull = await screen.findByRole('button', { name: 'PULL' });
    fireEvent.click(pull);

    await waitFor(() => {
      expect(put).toHaveBeenCalledWith('/training/today/selection', {
        sector: 'PULL',
        difficultyTier: 'BEGINNER',
      });
    });
  });

  it('locks sector changes once the session has started', async () => {
    vi.spyOn(apiClient, 'get').mockImplementation((url) => Promise.resolve({
      data: { data: url === '/training/dashboard' ? createDashboard('IN_PROGRESS') : [] },
    }));
    const put = vi.spyOn(apiClient, 'put').mockResolvedValue({ data: { data: {} } });

    render(<TodayTrainingSection />);
    expect(await screen.findByRole('button', { name: 'PULL' })).toBeDisabled();
    expect(put).not.toHaveBeenCalled();
  });
});
