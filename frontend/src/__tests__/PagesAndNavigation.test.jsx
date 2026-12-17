import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import { apiClient } from '../services/apiClient';

describe('LIFEQUEST Pages, Auth Guard, and Integrity UI', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders Registration, Login, and Forgot Password screens cleanly', () => {
    window.history.pushState({}, '', '/register');
    const { unmount } = render(<App />);
    expect(screen.getByText(/Forge New Account/i)).toBeInTheDocument();
    unmount();

    window.history.pushState({}, '', '/forgot-password');
    render(<App />);
    expect(screen.getByText(/Recover Access/i)).toBeInTheDocument();
  });

  it('displays UNKNOWN state on Attributes page without fake scores when authenticated', async () => {
    localStorage.setItem('lifequest_session', JSON.stringify({
      userId: 'u1',
      email: 'test@example.com',
      playerName: 'Tester',
      onboardingCompleted: true,
      accessToken: 'fake.jwt.token',
      refreshToken: 'refresh-tok',
    }));

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/player/stats') {
        return Promise.resolve({ data: { data: { level: 1, rank: 'Beginner', totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0, currentStreak: 0 } } });
      }
      if (url === '/notifications') {
        return Promise.resolve({ data: { data: { unreadCount: 0, items: [] } } });
      }
      if (url === '/player/attributes') {
        return Promise.resolve({
          data: {
            data: [
              {
                attributeKey: 'ACADEMIC_INTELLIGENCE',
                displayName: 'Academic Intelligence',
                currentScore: null,
                previousScore: null,
                status: 'UNKNOWN',
                currentWeakness: 'UNKNOWN — needs baseline evidence',
                nextMilestone: 'Submit initial assessment',
                assessmentMethod: 'UNASSESSED',
                evidence: [],
              },
            ],
          },
        });
      }
      return Promise.resolve({ data: { data: {} } });
    });

    window.history.pushState({}, '', '/attributes');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText('Academic Intelligence')).toBeInTheDocument();
    });
    expect(screen.getAllByText('UNKNOWN').length).toBeGreaterThanOrEqual(2);
  });

  it('renders medical safety guidance on Workouts screen', async () => {
    localStorage.setItem('lifequest_session', JSON.stringify({
      userId: 'u1',
      email: 'test@example.com',
      playerName: 'Tester',
      onboardingCompleted: true,
      accessToken: 'fake.jwt.token',
      refreshToken: 'refresh-tok',
    }));

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/player/stats') {
        return Promise.resolve({ data: { data: { level: 1, rank: 'Beginner', totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0, currentStreak: 0 } } });
      }
      if (url === '/notifications') {
        return Promise.resolve({ data: { data: { unreadCount: 0, items: [] } } });
      }
      if (url === '/workouts/readiness') {
        return Promise.resolve({ data: { data: null } });
      }
      if (url === '/workouts') {
        return Promise.resolve({ data: { data: [] } });
      }
      return Promise.resolve({ data: { data: {} } });
    });

    window.history.pushState({}, '', '/workouts');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText(/chest pain, dizziness, or unusual breathlessness/i)).toBeInTheDocument();
    });
  });
});
