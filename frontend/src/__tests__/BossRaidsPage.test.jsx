import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import { apiClient } from '../services/apiClient';

function mockSession() {
  localStorage.setItem('lifequest_session', JSON.stringify({
    userId: 'u1',
    email: 'test@example.com',
    playerName: 'RaidTester',
    onboardingCompleted: true,
    accessToken: 'fake.jwt.token',
    refreshToken: 'refresh-tok',
  }));
}

const SAMPLE_RAID = {
  id: 'raid-1',
  templateCode: 'CYBER_DAILY',
  category: 'CYBERSECURITY',
  cadence: 'DAILY',
  cycleKey: '2026-12-20',
  title: 'Zero-Trust Gate Trial',
  bossName: 'Firewall Sovereign',
  subtitle: 'Security Trial',
  description: 'Test defensive mastery via authorized labs.',
  rankLabel: 'E-Rank',
  artUrl: '/art/bosses/boss-cybersecurity.jpg',
  difficultyLevel: 1,
  maxHp: 300,
  currentHp: 300,
  rewardXp: 50,
  rewardTitle: 'Phantom Warden Emblem',
  status: 'AVAILABLE',
  objectives: [
    { key: 'sec_module', title: 'Complete Security Module', description: 'Study one control.', damage: 150, completed: false },
    { key: 'auth_lab', title: 'Authorized Practice Lab', description: 'Finish sandboxed lab.', damage: 150, completed: false },
  ],
};

describe('BossRaidsPage', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders Boss Raids chamber, reward preview before accept, and handles accept + strike flow', async () => {
    mockSession();
    const postSpy = vi.spyOn(apiClient, 'post').mockImplementation((url) => {
      if (url === '/boss-raids/raid-1/accept') {
        return Promise.resolve({ data: { data: { ...SAMPLE_RAID, status: 'ACTIVE' } } });
      }
      if (url.includes('/objectives/sec_module/complete')) {
        return Promise.resolve({
          data: {
            data: {
              raid: {
                ...SAMPLE_RAID,
                status: 'ACTIVE',
                currentHp: 150,
                objectives: [
                  { ...SAMPLE_RAID.objectives[0], completed: true, evidence: 'Studied OWASP Top 10 A01' },
                  SAMPLE_RAID.objectives[1],
                ],
              },
              damageDealt: 150,
              remainingHp: 150,
              bossDefeated: false,
              xpAwarded: 0,
              stats: { level: 1, totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0 },
            },
          },
        });
      }
      return Promise.resolve({ data: { data: {} } });
    });

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/boss-raids') {
        return Promise.resolve({
          data: {
            data: {
              raids: [SAMPLE_RAID],
              dailyRaids: [SAMPLE_RAID],
              weeklyRaids: [],
              activeRaids: [],
              summary: { playerLevel: 1, currentRank: 'E-Rank', dailyCycle: '2026-12-20', weeklyCycle: '2026-W51', activeCount: 0, totalDefeated: 0 },
              stats: { level: 1, rank: 'Beginner', totalXp: 0, currentLevelXp: 0, xpForNextLevel: 500, levelProgressPercentage: 0 },
            },
          },
        });
      }
      if (url === '/player/dashboard-bootstrap') {
        return Promise.resolve({
          data: { data: { stats: { level: 1, rank: 'Beginner', totalXp: 0 }, profileView: { profile: { playerName: 'RaidTester' } } } },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    window.history.pushState({}, '', '/boss-raids');
    render(<App />);

    await waitFor(() => {
      expect(screen.getAllByText('Firewall Sovereign').length).toBeGreaterThanOrEqual(1);
    });
    expect(screen.getByText('Boss Raids')).toBeInTheDocument();
    expect(screen.getByText(/Reward Preview/i)).toBeInTheDocument();
    expect(screen.getByText(/\+50 Verified XP/i)).toBeInTheDocument();
    expect(screen.getByText('300 / 300 HP (100%)')).toBeInTheDocument();

    fireEvent.click(screen.getByText(/Accept Raid Challenge/i));
    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith('/boss-raids/raid-1/accept');
    });

    const strikeButtons = await screen.findAllByRole('button', { name: /Strike/i });
    fireEvent.click(strikeButtons[0]);
    fireEvent.change(screen.getByPlaceholderText(/Solved 10 aptitude/i), {
      target: { value: 'Studied OWASP Top 10 A01 notes' },
    });
    fireEvent.click(screen.getByRole('button', { name: /Confirm Verified Strike/i }));

    await waitFor(() => {
      expect(screen.getByText('150 / 300 HP (50%)')).toBeInTheDocument();
    });
  });
});
