import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import AttributesPage from '../pages/AttributesPage';
import { apiClient } from '../services/apiClient';

vi.mock('../components/AppShell', () => ({
  default: ({ children, title }) => (
    <div>
      <h1>{title}</h1>
      {children}
    </div>
  ),
}));

vi.mock('../context/ToastContext', () => ({
  useToast: () => ({ addToast: vi.fn() }),
}));

vi.mock('../context/GameUiContext', () => ({
  useGameUi: () => ({ refreshGameHud: vi.fn() }),
}));

const INITIAL_ACTIVE = [
  {
    attributeKey: 'CYBERSECURITY',
    displayName: 'Cybersecurity',
    currentScore: 72,
    previousScore: 65,
    status: 'VERIFIED',
    attributeLevel: 8,
    nextMilestone: 'Reach 82/100',
    evidence: ['Completed OWASP lab'],
  },
  {
    attributeKey: 'STRENGTH',
    displayName: 'Strength',
    currentScore: null,
    previousScore: null,
    status: 'UNKNOWN',
    attributeLevel: 1,
    nextMilestone: 'Submit initial evidence',
    evidence: [],
  },
];

const MOCK_DETAIL = {
  overview: {
    attributeKey: 'CYBERSECURITY',
    displayName: 'Cybersecurity',
    description: 'Tracks security fundamentals and defensive architecture.',
    currentScore: 72,
    status: 'VERIFIED',
    attributeLevel: 8,
    attributeRank: 'A-Rank',
    attributeXp: 120,
    xpIntoLevel: 20,
    xpForNextLevel: 100,
    progressPercent: 72,
    nextMilestone: 'Reach 82/100',
    recentActivity: [],
  },
  howScoreWorks: {
    explanation: 'Your Cybersecurity attribute improves when you complete eligible missions and Cybersecurity skills.',
    rules: ['Completed eligible missions award backend-verified attribute XP.'],
  },
  recommendedNextActions: [
    { type: 'SKILL_TREE', title: 'Continue Cybersecurity: Network Hardening', detail: 'Complete lab', route: '/skills' },
  ],
  connectedSkillTrees: [
    {
      treeId: 'CYBERSECURITY',
      treeName: 'Cybersecurity',
      isCustom: false,
      completedSkills: 2,
      totalSkills: 5,
      progressPercent: 40,
      nextAvailableSkill: 'Network Hardening',
      unlockRequirements: 'Requires: Security Basics',
      recommendedNextStep: 'Complete practical challenge (+35 XP)',
      route: '/skills',
    },
  ],
  progressionPipeline: [
    { step: 'CURRENT SCORE', detail: '72/100 · Lv.8' },
  ],
};

describe('AttributesPage Management, Restore & Detail View', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('opens attribute detail on card click, deletes with confirmation, and restores only deleted attributes', async () => {
    let activeList = [...INITIAL_ACTIVE];
    let deletedList = [];

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/player/attributes') return Promise.resolve({ data: { data: activeList } });
      if (url === '/player/attributes/deleted') return Promise.resolve({ data: { data: deletedList } });
      if (url === '/player/attributes/CYBERSECURITY/detail') return Promise.resolve({ data: { data: MOCK_DETAIL } });
      return Promise.resolve({ data: { data: [] } });
    });

    vi.spyOn(apiClient, 'delete').mockImplementation((url) => {
      if (url === '/player/attributes/CYBERSECURITY') {
        const target = activeList.find((a) => a.attributeKey === 'CYBERSECURITY');
        activeList = activeList.filter((a) => a.attributeKey !== 'CYBERSECURITY');
        if (target) deletedList = [target];
        return Promise.resolve({ data: { data: target } });
      }
      return Promise.resolve({ data: {} });
    });

    vi.spyOn(apiClient, 'post').mockImplementation((url, body) => {
      if (url === '/player/attributes/restore' && body?.attributeKey === 'CYBERSECURITY') {
        const target = deletedList.find((a) => a.attributeKey === 'CYBERSECURITY');
        deletedList = [];
        if (target) activeList = [target, ...activeList];
        return Promise.resolve({ data: { data: target } });
      }
      return Promise.resolve({ data: {} });
    });

    render(
      <MemoryRouter>
        <AttributesPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByTestId('attr-card-CYBERSECURITY')).toBeInTheDocument();
    });

    // 1. Click Add Attribute before any deletion -> empty state
    fireEvent.click(screen.getByTestId('add-attribute-btn'));
    await waitFor(() => {
      expect(screen.getByTestId('no-deleted-attributes-msg')).toHaveTextContent('No deleted attributes available to restore.');
    });
    fireEvent.click(screen.getByRole('button', { name: /Close/i }));

    // 2. Click attribute card -> opens Attribute Detail modal with score explanation & connected skill tree
    fireEvent.click(screen.getByTestId('attr-card-CYBERSECURITY'));
    await waitFor(() => {
      expect(screen.getByTestId('attribute-detail-modal')).toBeInTheDocument();
    });
    expect(screen.getByText(/Your Cybersecurity attribute improves/i)).toBeInTheDocument();
    expect(screen.getAllByText(/Network Hardening/i).length).toBeGreaterThan(0);
    fireEvent.click(screen.getByRole('button', { name: /Close/i }));

    // 3. Delete Cybersecurity with confirmation -> disappears from active list
    fireEvent.click(screen.getByTestId('delete-attr-CYBERSECURITY'));
    expect(screen.getByTestId('delete-attr-confirm-modal')).toBeInTheDocument();
    fireEvent.click(screen.getByTestId('confirm-delete-attr-btn'));

    await waitFor(() => {
      expect(screen.queryByTestId('attr-card-CYBERSECURITY')).not.toBeInTheDocument();
    });

    // 4. Open Add Attribute -> shows deleted Cybersecurity -> Restore -> returns to active list
    fireEvent.click(screen.getByTestId('add-attribute-btn'));
    await waitFor(() => {
      expect(screen.getByTestId('restore-attr-CYBERSECURITY')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('restore-attr-CYBERSECURITY'));

    await waitFor(() => {
      expect(screen.getByTestId('attr-card-CYBERSECURITY')).toBeInTheDocument();
    });
  }, 15000);
});
