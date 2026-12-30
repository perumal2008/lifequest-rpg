import React from 'react';
import { MemoryRouter } from 'react-router-dom';
import { render, screen, fireEvent } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import App from '../App';
import MissionCard from '../components/MissionCard';
import QuestDetailPanel from '../components/QuestDetailPanel';
import { enqueueOfflineAction, getOfflineQueue } from '../services/offlineQueue';

describe('LIFEQUEST Frontend Core & Security Checks', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('renders Welcome Screen with real-life RPG branding and zero fake user progress', () => {
    window.history.pushState({}, '', '/');
    render(<App />);
    expect(screen.getByText(/LIFEQUEST RPG/i)).toBeInTheDocument();
    expect(screen.getByText(/Your Real Actions Determine Your Level/i)).toBeInTheDocument();
  });

  it('blocks unauthenticated access to protected /dashboard route and redirects to /login', () => {
    window.history.pushState({}, '', '/dashboard');
    render(<App />);
    expect(screen.getByText(/Player Sign In/i)).toBeInTheDocument();
  });

  it('enforces concrete evidence length on MissionCard before submitting', () => {
    const onComplete = vi.fn();
    const mission = {
      id: 'm1',
      title: 'Solve Binary Search',
      category: 'DAILY',
      difficulty: 'EASY',
      status: 'ACTIVE',
      xpReward: 15,
      description: 'Write binary search',
      objective: 'Pass unit tests',
      evidenceRequirements: 'Test summary',
    };

    render(
      <MemoryRouter>
        <MissionCard mission={mission} onComplete={onComplete} />
      </MemoryRouter>
    );
    fireEvent.click(screen.getByText(/CONTINUE QUEST/i));

    const inputs = screen.getAllByRole('textbox');
    fireEvent.change(inputs[0], { target: { value: 'short' } });
    fireEvent.change(inputs[1], { target: { value: 'ok' } });
    fireEvent.click(screen.getByText(/Verify & Claim XP/i));

    expect(onComplete).not.toHaveBeenCalled();
  });

  it('queues offline mission completions with unique clientSyncId for safe backend deduplication', async () => {
    localStorage.setItem('lifequest_session', JSON.stringify({ userId: 'test-hunter-42', accessToken: 'tok-42' }));
    const item = await enqueueOfflineAction({
      type: 'COMPLETE_MISSION',
      missionId: 'mission-42',
      evidence: 'Implemented unit tests offline',
      learningOutcome: 'Verified edge cases',
    });
    const queue = await getOfflineQueue();
    expect(queue).toHaveLength(1);
    expect(queue[0].id).toBe(item.id);
    expect(queue[0].missionId).toBe('mission-42');
  });

  it('shows skill tree and skill mapping and hides completion for available quests', () => {
    render(
      <MemoryRouter>
        <MissionCard
          mission={{
            id: 'skill-mission',
            title: 'Daily: Arithmetic & Quantitative Aptitude',
            category: 'DAILY',
            difficulty: 'EASY',
            status: 'AVAILABLE',
            xpReward: 30,
            description: 'Complete a structured aptitude objective.',
            objective: 'Solve 25 timed quantitative aptitude problems',
            evidenceRequirements: 'Submit accuracy score and worked solutions',
            skillTreeCategory: 'APTITUDE',
            skillCode: 'APT_ARITHMETIC',
          }}
          onActivate={vi.fn()}
          onComplete={vi.fn()}
        />
      </MemoryRouter>
    );

    expect(screen.getAllByText(/APTITUDE/i).length).toBeGreaterThan(0);
    expect(screen.getByText(/APT_ARITHMETIC/i)).toBeInTheDocument();
    expect(screen.queryByText(/CONTINUE QUEST/i)).not.toBeInTheDocument();
    expect(screen.getByText(/START QUEST/i)).toBeInTheDocument();
  });

  it('keeps quest completion evidence behind an active quest state', () => {
    render(
      <MemoryRouter>
        <QuestDetailPanel
          mission={{
            id: 'available-detail',
            title: 'Daily: General Studies',
            category: 'DAILY',
            difficulty: 'EASY',
            status: 'AVAILABLE',
            xpReward: 25,
            description: 'Study one General Studies unit.',
            objective: 'Summarize the unit',
            completionCriteria: 'Written self-test notes',
            evidenceRequirements: 'Submit notes and score',
            skillTreeCategory: 'KNOWLEDGE',
            skillCode: 'KN_GS_FOUNDATION',
            requiredTasks: ['NCERT Foundation'],
          }}
          onActivate={vi.fn()}
          onComplete={vi.fn()}
        />
      </MemoryRouter>
    );

    expect(screen.getByText(/KN_GS_FOUNDATION/i)).toBeInTheDocument();
    expect(screen.queryByText(/Submit Completion Evidence/i)).not.toBeInTheDocument();
    expect(screen.getByText(/Accept.*Start Quest/i)).toBeInTheDocument();
  });
});
