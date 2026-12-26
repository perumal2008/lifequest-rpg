# TNPSC Exam Centre — Feature Mapping

| Reference Feature (`tnexammaster.in/mock`) | LIFEQUEST Implementation |
|---|---|
| Top-level Mock Test entry | Sidebar & route `/tnpsc` (`TNPSC Exam Centre`, `GraduationCap` / `BookOpenCheck` icon) |
| Exam Group Tabs (`Group 4`, `Group 1`, `Group 2/2A`, `Others`) | Group tabs: `Group 1`, `Group 2`, `Group 2A`, `Group 4`, `Others` |
| Previous Year Paper Cards (2025–2012) | Data-driven `tnpsc_exam_papers` cards with Year, Title, Question Count, Tamil/English availability toggle, `Practice`, and `Test` buttons |
| Full Mock Test Card (Group 4: 200 Qs, 180 mins) | `tnpsc_mock_templates` Group 4 Full Mock (200 questions, 180 min server-authoritative deadline) + other group templates |
| Examination Interface Header | Exam title, server-synced countdown timer, `Answered / Total` progress, Bilingual `EN / தமிழ்` switcher, `Submit Test` button |
| Question Area Controls | Option A–D selection, `Clear Response`, `Mark for Review`, `Previous`, `Save & Next` |
| Question Palette | 5-state palette: `Not Visited`, `Answered`, `Not Answered`, `Marked for Review`, `Answered & Marked for Review` |
| Submission Confirmation Modal | Displays Total, Answered, Unanswered, Marked for Review; permanently locks session on confirm |
| Practice Mode | Untimed mode: submit answer -> instant correctness + correct option + explanation + why other options are wrong + topic history + Gemini AI generation |
| Results & Analytics | Marks, accuracy %, time spent, subject/topic breakdown, full question-by-question review, attempt history, retry |
| Question Reporting | `tnpsc_question_reports` endpoint & UI action to flag ambiguous/incorrect questions |
