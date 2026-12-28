import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import TnpscExamCentrePage from '../pages/TnpscExamCentrePage';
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

const MOCK_OVERVIEW = {
  groups: [
    { code: 'GROUP_4', label: 'Group 4', questionCount: 200, durationMinutes: 180 },
    { code: 'GROUP_1', label: 'Group 1', questionCount: 200, durationMinutes: 180 },
  ],
  templates: [
    {
      templateCode: 'MOCK_GROUP_4',
      title: 'TNPSC Group 4 Full Mock Test',
      description: '200 questions simulation',
      examGroup: 'GROUP_4',
      questionCount: 200,
      durationMinutes: 180,
    },
  ],
  papers: [
    {
      paperCode: 'PYQ_GROUP_4_2025',
      title: 'TNPSC Group 4 — 2025 Previous Year Paper',
      titleTamil: 'TNPSC குரூப் 4 — 2025',
      examGroup: 'GROUP_4',
      year: 2025,
      questionCount: 200,
      languagesAvailable: ['TA', 'EN'],
    },
  ],
  activeSessions: [],
  recentResults: [],
};

const MOCK_SESSION = {
  session: {
    id: 'sess-1',
    mode: 'EXAM',
    title: 'TNPSC Group 4 Full Mock Test',
    language: 'EN',
    totalQuestions: 2,
    durationMinutes: 180,
    status: 'IN_PROGRESS',
    currentQuestionIndex: 0,
  },
  remainingSeconds: 10800,
  questions: [
    {
      index: 0,
      questionId: 'Q1',
      subject: 'Indian Polity',
      topic: 'Fundamental Rights',
      questionOrigin: 'OFFICIAL_PREVIOUS_YEAR',
      year: 2024,
      questionText: 'Which Article abolishes Untouchability?',
      options: ['Article 15', 'Article 16', 'Article 17', 'Article 18'],
    },
    {
      index: 1,
      questionId: 'Q2',
      subject: 'General Tamil',
      topic: 'Thirukkural',
      questionOrigin: 'VERIFIED_REFERENCE_QUESTION',
      questionText: 'How many chapters are in Thirukkural?',
      options: ['108', '133', '144', '120'],
    },
  ],
  answers: {
    Q1: { questionId: 'Q1', visited: true, selectedOptionIndex: null, markedForReview: false, paletteStatus: 'NOT_ANSWERED' },
    Q2: { questionId: 'Q2', visited: false, selectedOptionIndex: null, markedForReview: false, paletteStatus: 'NOT_VISITED' },
  },
};

describe('TnpscExamCentrePage', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders exam groups, launches full mock test, saves answer, and submits exam', async () => {
    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/tnpsc/syllabus') {
        return Promise.resolve({
          data: {
            subjects: [
              {
                subject: 'General Studies',
                units: [
                  {
                    unit: 'Unit VI: Indian Polity',
                    topics: [{ topic: 'Indian Polity', subtopics: ['Fundamental Rights'] }],
                  },
                ],
              },
            ],
          },
        });
      }
      if (url === '/tnpsc/performance') {
        return Promise.resolve({
          data: {
            totalQuestionsPracticed: 10,
            weakTopics: [{ subject: 'Indian Polity', topic: 'Fundamental Rights', accuracyPercent: 40 }],
          },
        });
      }
      return Promise.resolve({ data: MOCK_OVERVIEW });
    });
    vi.spyOn(apiClient, 'post').mockImplementation((url) => {
      if (url === '/tnpsc/sessions') {
        return Promise.resolve({ data: MOCK_SESSION });
      }
      if (url.endsWith('/answers')) {
        return Promise.resolve({
          data: {
            answer: { questionId: 'Q1', visited: true, selectedOptionIndex: 2, markedForReview: false, paletteStatus: 'ANSWERED' },
          },
        });
      }
      if (url.endsWith('/submit')) {
        return Promise.resolve({
          data: {
            sessionId: 'sess-1',
            title: 'TNPSC Group 4 Full Mock Test',
            mode: 'EXAM',
            examGroup: 'GROUP_4',
            totalQuestions: 2,
            correctCount: 1,
            incorrectCount: 0,
            unansweredCount: 1,
            totalMarks: 1.5,
            accuracyPercent: 50,
            timeSpentSeconds: 120,
            subjectBreakdown: { 'Indian Polity': { total: 1, correct: 1, incorrect: 0, accuracy: 100 } },
            topicBreakdown: { 'Fundamental Rights': { total: 1, correct: 1, incorrect: 0, accuracy: 100 } },
            reviewItems: [
              {
                index: 1,
                questionId: 'Q1',
                questionText: 'Which Article abolishes Untouchability?',
                options: ['Article 15', 'Article 16', 'Article 17', 'Article 18'],
                selectedOptionIndex: 2,
                correctAnswerIndex: 2,
                explanation: 'Article 17 abolishes Untouchability.',
                status: 'CORRECT',
              },
            ],
          },
        });
      }
      return Promise.resolve({ data: {} });
    });

    render(
      <MemoryRouter>
        <TnpscExamCentrePage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText('TNPSC Group 4 Full Mock Test')).toBeInTheDocument();
    });
    expect(screen.getByText(/2025 Previous Year Question Test/i)).toBeInTheDocument();
    expect(screen.getByText(/Syllabus Topic Practice & AI Quiz Engine/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Topic Practice/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /AI Quiz/i })).toBeInTheDocument();
    expect(screen.getByText(/Weak Topic Radar/i)).toBeInTheDocument();

    // Start Full Mock Test
    fireEvent.click(screen.getByRole('button', { name: /Start Full Mock Test/i }));
    await waitFor(() => {
      expect(screen.getByText('Which Article abolishes Untouchability?')).toBeInTheDocument();
    });
    expect(screen.getByText(/Official PYQ 2024/i)).toBeInTheDocument();
    expect(screen.getByTestId('exam-timer')).toHaveTextContent('03:00:00');

    // Select Option C
    fireEvent.click(screen.getByRole('button', { name: /Article 17/i }));
    await waitFor(() => {
      expect(apiClient.post).toHaveBeenCalledWith(
        '/tnpsc/sessions/sess-1/answers',
        expect.objectContaining({ questionId: 'Q1', selectedOptionIndex: 2 })
      );
    });

    // Open Submission Modal & Confirm
    fireEvent.click(screen.getByRole('button', { name: /Submit Test/i }));
    expect(screen.getByText(/Confirm Examination Submission/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Confirm & Submit/i }));

    await waitFor(() => {
      expect(screen.getByText(/Answer Key & Question Review/i)).toBeInTheDocument();
    });
    expect(screen.getByText(/Article 17 abolishes Untouchability\./i)).toBeInTheDocument();
  }, 15000);
});
