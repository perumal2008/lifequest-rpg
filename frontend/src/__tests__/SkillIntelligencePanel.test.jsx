import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import SkillIntelligencePanel from '../components/SkillIntelligencePanel';
import { apiClient } from '../services/apiClient';

vi.mock('../context/ToastContext', () => ({
  useToast: () => ({ addToast: vi.fn() }),
}));

vi.mock('../context/GameUiContext', () => ({
  useGameUi: () => ({ refreshGameHud: vi.fn() }),
}));

const MOCK_INTEL = {
  sourceType: 'CUSTOM',
  treeId: 'tree-1',
  refId: 'node-2',
  skillKey: 'CUSTOM:tree-1:node-2',
  skillName: 'OWASP Threat Auditing',
  category: 'Cybersecurity',
  difficulty: 'INTERMEDIATE',
  estimatedDuration: '4 hours',
  description: 'Audit web endpoints for common security flaws.',
  realWorldImportance: 'Prevents data breaches and unauthorized access.',
  whyLearnIt: 'Builds defensive engineering habits.',
  practicalApplications: ['Audit authentication endpoints'],
  expectedOutcomes: ['Spot injection and access control bugs'],
  xpReward: 50,
  locked: false,
  masteryStage: 'AVAILABLE',
  masteryPercent: 0,
  prerequisites: [
    {
      codeOrNodeId: 'node-1',
      name: 'Network Security Basics',
      satisfied: true,
      sourceType: 'CUSTOM',
      treeId: 'tree-1',
    },
  ],
  knowledgeRequired: ['Network Security Basics'],
  recommendedBackground: 'Complete prerequisite nodes first.',
  modules: [
    {
      moduleId: 'mod-1',
      title: 'Module 1: Trust Boundaries',
      summary: 'Learn how trust boundaries work.',
      lessons: [
        {
          lessonId: 'lesson-1',
          title: 'Trust Boundaries & Input Validation',
          durationMinutes: 20,
          completed: false,
          subtopics: ['Boundary analysis'],
          explanation: 'Always validate untrusted inputs at server boundaries.',
          keyConcepts: ['Server-side validation'],
          definitions: [{ term: 'Trust Boundary', definition: 'Where untrusted data enters a trusted zone.' }],
          examples: ['Validate request body schema on backend'],
          practicalExercise: 'Inspect one endpoint and list its untrusted inputs.',
          knowledgeCheck: {
            question: 'Where must validation be enforced?',
            options: ['Frontend only', 'Backend server boundary'],
            correctIndex: 1,
            explanation: 'Client checks can be bypassed; server validation is mandatory.',
          },
        },
      ],
    },
  ],
  roadmap: [
    { stepNumber: 1, title: 'Understand the fundamentals', description: 'Learn basics', status: 'IN_PROGRESS' },
    { stepNumber: 2, title: 'Learn core concepts', description: 'Complete lessons', status: 'PENDING' },
    { stepNumber: 3, title: 'Study practical examples', description: 'Review examples', status: 'PENDING' },
    { stepNumber: 4, title: 'Perform guided exercises', description: 'Do exercises', status: 'PENDING' },
    { stepNumber: 5, title: 'Complete independent practice', description: 'Practice solo', status: 'PENDING' },
    { stepNumber: 6, title: 'Build a real-world project or perform a practical task', description: 'Build project', status: 'PENDING' },
    { stepNumber: 7, title: 'Take an assessment', description: 'Pass quiz', status: 'PENDING' },
    { stepNumber: 8, title: 'Demonstrate mastery', description: 'Submit evidence', status: 'PENDING' },
  ],
  practicalChallenge: 'Audit a login endpoint and document findings.',
  assessmentCriteria: 'Complete 3 lessons and score 75%+.',
  quizQuestions: [
    {
      id: 'q1',
      question: 'Which approach builds lasting security competence?',
      options: ['Skip practice', 'Combine lessons, practice, and verification'],
      correctIndex: 1,
      explanation: 'Hands-on verification proves real understanding.',
    },
  ],
  resources: [
    {
      index: 0,
      title: 'Official OWASP Cheat Sheet Series',
      type: 'Documentation',
      description: 'Reference guide for secure coding.',
      searchHint: 'Search OWASP Cheat Sheet Series',
      completed: false,
    },
  ],
  unlockRequirements: {
    missingPrerequisites: [],
    requiredLessons: 1,
    completedLessons: 0,
    requiredQuizScore: 75,
    bestQuizScore: 0,
    practicalChallengeRequired: true,
    projectCompleted: false,
    canMaster: false,
  },
  progress: {
    completedLessons: 0,
    totalLessons: 1,
    practiceAttempts: 0,
    learningMinutes: 0,
    quizAttempts: 0,
    bestQuizScore: 0,
    lastQuizScore: 0,
    wrongQuestionIds: [],
    practiceNotes: [],
  },
};

describe('SkillIntelligencePanel', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders overview, navigates prerequisite, completes lesson, and switches tabs', async () => {
    const onNavigateSkill = vi.fn();
    vi.spyOn(apiClient, 'get').mockResolvedValue({ data: MOCK_INTEL });
    vi.spyOn(apiClient, 'post').mockResolvedValue({
      data: {
        ...MOCK_INTEL,
        masteryStage: 'LEARNING',
        masteryPercent: 45,
        xpAwarded: 10,
        actionMessage: 'Lesson completed! +10 XP awarded.',
        modules: [
          {
            ...MOCK_INTEL.modules[0],
            lessons: [{ ...MOCK_INTEL.modules[0].lessons[0], completed: true }],
          },
        ],
      },
    });

    render(
      <SkillIntelligencePanel
        sourceType="CUSTOM"
        treeId="tree-1"
        refId="node-2"
        onClose={vi.fn()}
        onNavigateSkill={onNavigateSkill}
        onProgressUpdated={vi.fn()}
      />
    );

    await waitFor(() => {
      expect(screen.getByText('OWASP Threat Auditing')).toBeInTheDocument();
    });

    // Click prerequisite navigation button
    fireEvent.click(screen.getByText(/Network Security Basics/i));
    expect(onNavigateSkill).toHaveBeenCalledWith(expect.objectContaining({ codeOrNodeId: 'node-1' }));

    // Switch to Syllabus & Lessons and complete lesson
    fireEvent.click(screen.getByRole('button', { name: /Syllabus & Lessons/i }));
    expect(screen.getByText(/Always validate untrusted inputs/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Mark Lesson Complete/i }));
    await waitFor(() => {
      expect(apiClient.post).toHaveBeenCalledWith(
        '/skill-intelligence/custom/tree-1/node-2/lessons/lesson-1/complete',
        { minutesSpent: 20 }
      );
    });

    // Switch to Roadmap & Practice
    fireEvent.click(screen.getByRole('button', { name: /Roadmap & Practice/i }));
    expect(screen.getByText(/8-Step Learning Roadmap/i)).toBeInTheDocument();
    expect(screen.getByText(/Understand the fundamentals/i)).toBeInTheDocument();

    // Switch to Resources
    fireEvent.click(screen.getByRole('button', { name: /Resources/i }));
    expect(screen.getByText(/Official OWASP Cheat Sheet Series/i)).toBeInTheDocument();
  });
});
