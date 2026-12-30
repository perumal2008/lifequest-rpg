import React from 'react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { ThemeProvider } from '../context/ThemeContext';
import { AuthProvider } from '../context/AuthContext';
import { ConnectionProvider } from '../context/ConnectionContext';
import { OfflineProvider } from '../context/OfflineContext';
import { GameUiProvider } from '../context/GameUiContext';
import { ToastProvider } from '../context/ToastContext';
import ThemeToggle from '../components/ThemeToggle';
import DesktopSidebar from '../components/DesktopSidebar';
import HomeDashboardPage from '../pages/HomeDashboardPage';
import { apiClient } from '../services/apiClient';

describe('LIFEQUEST Dual-Theme RPG Interface (Shadow Awakening & Sky Glass Awakening)', () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.removeAttribute('data-theme');
    vi.restoreAllMocks();
  });

  it('toggles between Shadow Awakening (dark) and Sky Glass Awakening (light) and persists choice', () => {
    render(
      <ThemeProvider>
        <ThemeToggle />
      </ThemeProvider>
    );

    const toggle = screen.getByTestId('theme-toggle');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
    expect(toggle).toHaveAttribute('title', 'Switch to Light Mode');
    expect(toggle).toHaveAttribute('aria-pressed', 'false');

    fireEvent.click(toggle);
    expect(document.documentElement.getAttribute('data-theme')).toBe('light');
    expect(localStorage.getItem('lifequest_theme')).toBe('light');
    expect(toggle).toHaveAttribute('title', 'Switch to Dark Mode');
    expect(toggle).toHaveAttribute('aria-pressed', 'true');

    fireEvent.click(toggle);
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
    expect(localStorage.getItem('lifequest_theme')).toBe('dark');

    fireEvent.click(screen.getByTestId('theme-btn-green'));
    expect(document.documentElement.getAttribute('data-theme')).toBe('green');
    expect(localStorage.getItem('lifequest_theme')).toBe('green');

    fireEvent.click(screen.getByTestId('theme-btn-fire'));
    expect(document.documentElement.getAttribute('data-theme')).toBe('fire');
    expect(localStorage.getItem('lifequest_theme')).toBe('fire');

    fireEvent.click(screen.getByTestId('theme-btn-light'));
    expect(document.documentElement.getAttribute('data-theme')).toBe('light');
    expect(localStorage.getItem('lifequest_theme')).toBe('light');
  });

  it('renders redesigned DesktopSidebar navigation items and quote card', () => {
    const onLogout = vi.fn();
    render(
      <MemoryRouter>
        <DesktopSidebar collapsed={false} onToggleCollapse={() => {}} onLogout={onLogout} />
      </MemoryRouter>
    );

    const expectedItems = [
      'Dashboard',
      'Schedule',
      'AI Mentor',
      'Quests',
      'Skill Trees',
      'Physical Training',
      'Achievements',
      'Jobs & Career',
      'Settings',
      'Logout',
    ];
    expectedItems.forEach((label) => {
      expect(screen.getByText(label)).toBeInTheDocument();
    });
    expect(screen.getByText(/Your journey to greatness continues/i)).toBeInTheDocument();

    fireEvent.click(screen.getByText('Logout'));
    expect(onLogout).toHaveBeenCalledTimes(1);
  });

  it('renders dual-theme HomeDashboardPage cards with real backend data', async () => {
    localStorage.setItem(
      'lifequest_session',
      JSON.stringify({
        userId: 'u1',
        email: 'hunter@example.com',
        playerName: 'Arjun',
        onboardingCompleted: true,
        accessToken: 'jwt-token',
      })
    );

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/player/dashboard-bootstrap') {
        return Promise.resolve({
          data: {
            data: {
              stats: {
                playerName: 'Arjun',
                level: 24,
                rank: 'Advanced',
                currentLevelXp: 2350,
                xpForNextLevel: 4000,
                levelProgressPercentage: 59,
                currentStreak: 12,
                completedMissions: 12,
              },
              profileView: { profile: { playerName: 'Arjun' } },
              schedule: { dailyProgress: { completedCount: 3, questCount: 5, missedCount: 1, completionPercent: 60 } },
            },
          },
        });
      }
      if (url === '/player/attributes') {
        return Promise.resolve({
          data: {
            data: [
              { attributeKey: 'STRENGTH', displayName: 'Strength', currentScore: 78 },
              { attributeKey: 'ACADEMIC_INTELLIGENCE', displayName: 'Intelligence', currentScore: 85 },
            ],
          },
        });
      }
      if (url === '/missions?size=80') {
        return Promise.resolve({
          data: {
            data: [
              { id: 'm1', title: 'Cybersecurity Challenge', category: 'Technical', difficulty: 'HARD', xpReward: 300, status: 'AVAILABLE' },
            ],
          },
        });
      }
      if (url === '/skill-trees?includeArchived=false') {
        return Promise.resolve({
          data: {
            data: {
              trees: [
                {
                  id: 't1',
                  name: 'Cybersecurity',
                  branches: [{ nodes: [{ status: 'COMPLETED' }, { status: 'AVAILABLE' }] }],
                },
              ],
            },
          },
        });
      }
      if (url === '/reports/analytics') {
        return Promise.resolve({ data: { data: { xpTrend14Days: [{ xp: 100 }, { xp: 250 }] } } });
      }
      if (url === '/reports/weekly') {
        return Promise.resolve({ data: { data: { xpEarned: 3200, missionsCompleted: 12, workoutsCompleted: 5, completionRate: 87 } } });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    render(
      <ThemeProvider>
        <AuthProvider>
          <ConnectionProvider autoCheck={false}>
            <OfflineProvider>
              <GameUiProvider>
                <ToastProvider>
                  <MemoryRouter>
                    <HomeDashboardPage />
                  </MemoryRouter>
                </ToastProvider>
              </GameUiProvider>
            </OfflineProvider>
          </ConnectionProvider>
        </AuthProvider>
      </ThemeProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('Lv. 24')).toBeInTheDocument();
    });

    expect(screen.getByLabelText('Hunter Character Showcase')).toBeInTheDocument();
    expect(screen.getByText('Character Level')).toBeInTheDocument();
    expect(screen.getByText('Attributes')).toBeInTheDocument();
    expect(screen.getByText("Today's Progress")).toBeInTheDocument();
    expect(screen.getByText('Daily Intelligence Report')).toBeInTheDocument();
    expect(screen.getByText('Recommended Missions')).toBeInTheDocument();
    expect(screen.getAllByText('Cybersecurity Challenge').length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText('Skill Tree Progress')).toBeInTheDocument();
    expect(screen.getByText('Weekly Stats')).toBeInTheDocument();
    expect(screen.getByText('Quick Access')).toBeInTheDocument();
    expect(screen.getByText('Welcome back, Arjun!')).toBeInTheDocument();
    expect(screen.getByText('12 Day Streak')).toBeInTheDocument();
  });
});
