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
});
