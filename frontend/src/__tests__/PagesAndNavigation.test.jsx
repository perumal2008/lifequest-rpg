import React from 'react';
import { MemoryRouter } from 'react-router-dom';
import { render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import AIChatWindow from '../components/AIChatWindow';
import BottomNavigation from '../components/BottomNavigation';
import { apiClient } from '../services/apiClient';

describe('LIFEQUEST RPG Game UI, Navigation, and Integrity Checks', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders Registration and Forgot Password screens cleanly', () => {
    window.history.pushState({}, '', '/register');
    const { unmount } = render(<App />);
    expect(screen.getByText(/Forge New Account/i)).toBeInTheDocument();
    unmount();

    window.history.pushState({}, '', '/forgot-password');
    render(<App />);
    expect(screen.getByText(/Recover Access/i)).toBeInTheDocument();
  });

  it('renders BottomNavigation with 6 mobile game tabs including SCHEDULE', () => {
    render(
      <MemoryRouter>
        <BottomNavigation />
      </MemoryRouter>
    );
    expect(screen.getByText('HOME')).toBeInTheDocument();
    expect(screen.getByText('SCHEDULE')).toBeInTheDocument();
    expect(screen.getByText('QUESTS')).toBeInTheDocument();
    expect(screen.getByText('SKILLS')).toBeInTheDocument();
    expect(screen.getByText('AI')).toBeInTheDocument();
    expect(screen.getByText('PROFILE')).toBeInTheDocument();
  });

  it('renders AIChatWindow holographic system status and welcome transmission', () => {
    render(<AIChatWindow messages={[]} />);
    expect(screen.getByText(/LIFEQUEST AI — THE SYSTEM/i)).toBeInTheDocument();
    expect(screen.getByText(/SYSTEM ONLINE/i)).toBeInTheDocument();
    expect(screen.getByText(/PLAYER DETECTED/i)).toBeInTheDocument();
    expect(screen.getByText(/YOUR NEXT QUEST IS WAITING/i)).toBeInTheDocument();
  });

  it('displays UNKNOWN state on Attributes page and Inventory without fake items when authenticated', async () => {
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
        return Promise.resolve({ data: { data: { level: 1, rank: 'Beginner', totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0, currentStreak: 0, completedMissions: 0, pendingMissions: 0 } } });
      }
      if (url === '/player/profile') {
        return Promise.resolve({ data: { data: { profile: { playerName: 'Tester', level: 1, rank: 'Beginner', avatarUrl: 'crest:vanguard' }, primaryClassDisplay: 'Balanced Specialist' } } });
      }
      if (url === '/notifications') {
        return Promise.resolve({ data: { data: { unreadCount: 0, items: [] } } });
      }
      if (url === '/skills' || url === '/achievements') {
        return Promise.resolve({ data: { data: [] } });
      }
      if (url === '/skills/progress') {
        return Promise.resolve({ data: { data: { totalUnlocked: 0, totalSkills: 76 } } });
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
    const { unmount } = render(<App />);
    await waitFor(() => {
      expect(screen.getAllByText('Academic Intelligence').length).toBeGreaterThanOrEqual(1);
    });
    expect(screen.getAllByText('UNKNOWN').length).toBeGreaterThanOrEqual(1);
    unmount();

    window.history.pushState({}, '', '/inventory');
    render(<App />);
    await waitFor(() => {
      expect(screen.getByText(/Honest Inventory/i)).toBeInTheDocument();
    });
    expect(screen.getByText(/No achievement relics earned yet/i)).toBeInTheDocument();
  });

  it('renders medical safety guidance on Workout Arena screen', async () => {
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
      if (url === '/player/attributes' || url === '/achievements' || url === '/workouts') {
        return Promise.resolve({ data: { data: [] } });
      }
      if (url === '/workouts/readiness') {
        return Promise.resolve({ data: { data: null } });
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
