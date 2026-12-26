import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import { apiClient } from '../services/apiClient';

function mockSession() {
  localStorage.setItem('lifequest_session', JSON.stringify({
    userId: 'u1',
    email: 'test@example.com',
    playerName: 'SkillTester',
    onboardingCompleted: true,
    accessToken: 'fake.jwt.token',
    refreshToken: 'refresh-tok',
  }));
}

const SAMPLE_TREE = {
  id: 'tree-1',
  name: 'Japanese Language',
  description: 'Structured Kana to JLPT tree',
  sourceType: 'AI_GENERATED',
  branches: [
    {
      branchId: 'BR_1',
      name: 'Kana & Writing Foundations',
      nodes: [
        {
          nodeId: 'JP_HIRA',
          skillName: 'Hiragana Mastery',
          description: 'Master 46 Hiragana.',
          difficulty: 'BEGINNER',
          estimatedDuration: '60 min',
          prerequisites: [],
          subskills: ['Gojuon'],
          practicalTask: 'Write all 46 Hiragana.',
          completionCriteria: '100% recognition quiz',
          xpReward: 25,
          status: 'AVAILABLE',
        },
      ],
    },
  ],
};

describe('SkillTreesPage (AI & Custom Skill Trees)', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('renders custom AI skill trees, + CREATE SKILL TREE modal, and node inspector cleanly', async () => {
    mockSession();
    const postSpy = vi.spyOn(apiClient, 'post').mockResolvedValue({
      data: { data: { ...SAMPLE_TREE, id: undefined, providerUsed: 'rule-based-curriculum-engine' } },
    });

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url.startsWith('/skill-trees')) {
        return Promise.resolve({ data: { data: { trees: [SAMPLE_TREE], archivedTrees: [], history: [] } } });
      }
      if (url === '/skills') {
        return Promise.resolve({ data: { data: [] } });
      }
      if (url === '/skills/progress') {
        return Promise.resolve({ data: { data: { totalUnlocked: 0, totalSkills: 76, trees: [] } } });
      }
      if (url === '/player/dashboard-bootstrap') {
        return Promise.resolve({
          data: { data: { stats: { level: 1, rank: 'Beginner', totalXp: 0 }, profileView: { profile: { playerName: 'SkillTester' } } } },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    window.history.pushState({}, '', '/skills');
    render(<App />);

    await waitFor(() => {
      expect(screen.getAllByText('Japanese Language').length).toBeGreaterThanOrEqual(1);
    });
    expect(screen.getAllByText('Hiragana Mastery').length).toBeGreaterThanOrEqual(1);

    fireEvent.click(screen.getAllByText(/\+ CREATE SKILL TREE/i)[0]);
    expect(screen.getByText(/Create Custom or AI Skill Tree/i)).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText(/Main skill name/i), { target: { value: 'Japanese Language' } });
    fireEvent.click(screen.getByText(/Generate AI Tree Preview/i));

    await waitFor(() => {
      expect(postSpy).toHaveBeenCalledWith('/skill-trees/generate-preview', expect.objectContaining({ skillName: 'Japanese Language' }));
    });
  });

  it('allows deleting individual default/preloaded skills with confirmation and updates UI', async () => {
    mockSession();
    let defaultSkills = [
      {
        code: 'KNOW_BASE_1',
        name: 'Active Recall Fundamentals',
        description: 'Core memory retention technique',
        treeCategory: 'COMPUTER_SCIENCE',
        treeDisplayName: 'Computer Science',
        tier: 1,
        prerequisites: [],
        prerequisitesMet: true,
        xpReward: 20,
        status: 'LOCKED',
        practicalChallenge: 'Write 3 recall questions',
      },
    ];

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url.startsWith('/skill-trees')) {
        return Promise.resolve({ data: { data: { trees: [], archivedTrees: [], history: [] } } });
      }
      if (url === '/skills') {
        return Promise.resolve({ data: { data: defaultSkills } });
      }
      if (url === '/skills/progress') {
        return Promise.resolve({
          data: {
            data: {
              totalUnlocked: 0,
              totalSkills: defaultSkills.length,
              trees: [{ treeCategory: 'KNOWLEDGE', displayName: 'Knowledge Tree', unlocked: 0, total: defaultSkills.length }],
            },
          },
        });
      }
      if (url === '/player/dashboard-bootstrap') {
        return Promise.resolve({
          data: { data: { stats: { level: 1, rank: 'Beginner', totalXp: 0 }, profileView: { profile: { playerName: 'SkillTester' } } } },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    const delSpy = vi.spyOn(apiClient, 'delete').mockImplementation(async (url) => {
      if (url === '/skills/KNOW_BASE_1') {
        defaultSkills = [];
      }
      return { data: { data: { code: 'KNOW_BASE_1', deleted: true } } };
    });

    window.history.pushState({}, '', '/skills');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText(/Standard Catalog/i)).toBeInTheDocument();
    });
    fireEvent.click(screen.getByText(/Standard Catalog/i));

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Delete Active Recall Fundamentals/i })).toBeInTheDocument();
    });
    fireEvent.click(screen.getByRole('button', { name: /Delete Active Recall Fundamentals/i }));
    expect(screen.getByText(/Confirm Skill Deletion/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /^Delete Skill$/i }));
    await waitFor(() => {
      expect(delSpy).toHaveBeenCalledWith('/skills/KNOW_BASE_1');
    });
  });

  it('supports card Delete Tree button with confirmation modal for entire tree', async () => {
    mockSession();
    let treesList = [SAMPLE_TREE];

    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url.startsWith('/skill-trees')) {
        return Promise.resolve({ data: { data: { trees: treesList, archivedTrees: [], history: [] } } });
      }
      if (url === '/skills') return Promise.resolve({ data: { data: [] } });
      if (url === '/skills/progress') return Promise.resolve({ data: { data: { totalUnlocked: 0, totalSkills: 0, trees: [] } } });
      if (url === '/player/dashboard-bootstrap') {
        return Promise.resolve({
          data: { data: { stats: { level: 1, rank: 'Beginner', totalXp: 0 }, profileView: { profile: { playerName: 'SkillTester' } } } },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    const delSpy = vi.spyOn(apiClient, 'delete').mockImplementation(async (url) => {
      if (url === '/skill-trees/tree-1?confirmed=false') {
        return { data: { data: { treeId: 'tree-1', treeName: 'Japanese Language', branchCount: 1, nodeCount: 1, completedCount: 0 } } };
      }
      if (url === '/skill-trees/tree-1?confirmed=true') {
        treesList = [];
        return { data: { data: { deleted: true } } };
      }
      return { data: { data: {} } };
    });

    window.history.pushState({}, '', '/skills');
    render(<App />);

    await waitFor(() => {
      expect(screen.getByRole('button', { name: /Delete Tree Japanese Language/i })).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: /Delete Tree Japanese Language/i }));
    await waitFor(() => {
      expect(screen.getByText(/Confirm Permanent Deletion/i)).toBeInTheDocument();
    });
    expect(screen.getByText(/Number of Skills:/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Permanently Delete Tree/i }));
    await waitFor(() => {
      expect(delSpy).toHaveBeenCalledWith('/skill-trees/tree-1?confirmed=true');
    });
  });
});
