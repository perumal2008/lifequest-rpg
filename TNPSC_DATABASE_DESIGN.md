# TNPSC Exam Centre — MongoDB Database Design

All collections are independent of existing LIFEQUEST collections and use `userId` from `UserAccount` / `AuditLogService.currentUserId()`.

## 1. `tnpsc_question_bank` (`TnpscQuestion`)
- `id` (Mongo `_id`)
- `questionId` (indexed, shared across Tamil & English translations)
- `examGroup` (`GROUP_1`, `GROUP_2`, `GROUP_2A`, `GROUP_4`, `OTHERS`) — indexed
- `subject`, `topic`, `subtopic` — indexed
- `year` (`Integer`, nullable for AI/mock practice) — indexed
- `language` (`EN`, `TA`) — indexed
- `questionText`, `options` (`List<String>` size 4), `correctAnswerIndex` (`0..3`)
- `explanation` (`String`), `optionExplanations` (`List<String>`)
- `source` (`OFFICIAL_STYLE_BANK`, `PREVIOUS_YEAR_CURATED`, `GEMINI_AI`, `RULE_BASED_FALLBACK`)
- `verificationStatus` (`VERIFIED`, `AI_PRACTICE_CACHED`, `NEEDS_REVIEW`)
- `difficulty` (`EASY`, `MEDIUM`, `HARD`), `createdAt`
- **Indexes:** `(examGroup, year, language)`, `(examGroup, subject, topic, language)`, `(questionId, language)`

## 2. `tnpsc_exam_papers` (`TnpscExamPaper`)
- `id`, `paperCode` (unique), `title`, `examGroup`, `year`, `questionCount`, `durationMinutes`, `languagesAvailable` (`List<String>`), `questionIds` (`List<String>`), `isPreviousYear`, `createdAt`
- **Indexes:** `(examGroup, year)`

## 3. `tnpsc_mock_templates` (`TnpscMockTemplate`)
- `id`, `templateCode` (unique), `title`, `examGroup`, `questionCount`, `durationMinutes`, `singleCorrect`, `optionsPerQuestion`, `subjectDistribution` (`Map<String, Integer>`), `languagesAvailable`
- **Indexes:** `(examGroup)`

## 4. `tnpsc_exam_sessions` (`TnpscExamSession`)
- `id`, `userId` (indexed), `mode` (`EXAM`, `PRACTICE`), `examGroup`, `paperId`, `templateId`, `title`, `language` (`EN`, `TA`)
- `questionIds` (`List<String>`)
- `totalQuestions`, `durationMinutes`, `startedAt`, `expiresAt` (server-authoritative deadline), `submittedAt`
- `status` (`IN_PROGRESS`, `SUBMITTED`, `AUTO_SUBMITTED`)
- `currentQuestionIndex`
- **Indexes:** `(userId, status, startedAt)`

## 5. `tnpsc_user_answers` (`TnpscUserAnswer`)
- `id`, `sessionId` (indexed), `userId` (indexed), `questionId`
- `selectedOptionIndex` (`Integer`, nullable)
- `markedForReview` (`boolean`), `visited` (`boolean`), `paletteStatus` (`NOT_VISITED`, `ANSWERED`, `NOT_ANSWERED`, `MARKED_FOR_REVIEW`, `ANSWERED_AND_MARKED`)
- `updatedAt`
- **Indexes:** unique `(sessionId, questionId)`

## 6. `tnpsc_exam_results` (`TnpscExamResult`)
- `id`, `sessionId` (unique), `userId` (indexed), `examGroup`, `title`, `mode`
- `totalQuestions`, `correctCount`, `incorrectCount`, `unansweredCount`, `totalMarks`, `accuracyPercent`, `timeSpentSeconds`
- `subjectBreakdown`, `topicBreakdown`, `reviewItems` (snapshot of question, user option, correct option, explanation, status)
- `createdAt`

## 7. `tnpsc_question_reports` (`TnpscQuestionReport`)
- `id`, `userId`, `questionId`, `sessionId`, `reason`, `details`, `status`, `createdAt`
