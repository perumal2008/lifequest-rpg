package com.perumal.lifequest.ai;

import com.perumal.lifequest.model.Enums;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class RuleBasedAiProvider {

    public String respond(String contextSummary, String userPrompt, Enums.AiLearningMode mode, boolean hintsOnly) {
        String lower = userPrompt.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        sb.append("[LIFEQUEST AI — Rule-Based Strategy Engine | Mode: ").append(mode.name()).append("]\n\n");

        if (lower.contains("weakness") || lower.contains("analyse") || lower.contains("analyze")) {
            sb.append("Based strictly on your persisted profile and attribute ledger:\n")
              .append(contextSummary)
              .append("\n\nAction Plan:\n")
              .append("1. Convert UNKNOWN attributes into verified scores by completing practical assessments.\n")
              .append("2. Focus 60% of daily time on your lowest-scored or highest-leverage career attribute.\n")
              .append("3. Submit concrete learning outcomes on every mission—passive watching yields 0 XP.");
            return sb.toString();
        }

        return switch (mode) {
            case PROGRAMMING -> {
                sb.append(hintsOnly
                        ? "Hints-First Programming Guidance (full solution withheld by design):\n"
                        : "Structured Programming Mentorship:\n");
                sb.append("Prompt: ").append(userPrompt).append("\n\n")
                  .append("Step-by-step approach:\n")
                  .append("1. State inputs, outputs, constraints, and edge cases (empty, single item, duplicates).\n")
                  .append("2. Choose the optimal data structure (HashMap/Set for O(1) lookup, Two Pointers/Sliding Window, or BFS/DFS).\n")
                  .append("3. Write a minimal brute-force correctness check first, then optimize time & space complexity.\n")
                  .append("4. Verify with 3 unit tests before logging mission evidence.\n\n")
                  .append("Account Snapshot:\n").append(contextSummary);
                yield sb.toString();
            }
            case CYBERSECURITY -> sb.append("Defensive & Authorized Lab Guidance (controlled environments only):\n\n")
                    .append("Topic: ").append(userPrompt).append("\n")
                    .append("1. Stay strictly within authorized local sandboxes, DVWA/Juice Shop, or approved CTF labs.\n")
                    .append("2. Map the attack surface: authentication, authorization (BOLA/IDOR), input validation, and logging.\n")
                    .append("3. Practice both detection (audit logs/network inspection) and secure remediation.\n\n")
                    .append("Current Standing:\n").append(contextSummary).toString();
            case ACADEMIC -> sb.append("Academic Mastery Coach:\n\n")
                    .append("Query: ").append(userPrompt).append("\n")
                    .append("1. Active Recall Rule: close notes and explain the core concept in 5 bullet points.\n")
                    .append("2. Solve 3 practice questions under timed conditions and mark errors.\n")
                    .append("3. Convert mistakes into spaced-repetition flashcards for revision in 48 hours.\n\n")
                    .append("Current Standing:\n").append(contextSummary).toString();
            case AI_ML -> sb.append("AI/ML & LLM Engineering Mentor:\n\n")
                    .append("Focus: ").append(userPrompt).append("\n")
                    .append("1. Start with clean data splitting (prevent train/validation leakage).\n")
                    .append("2. Establish a simple baseline metric (accuracy/F1/RMSE or retrieval recall@k) before tuning.\n")
                    .append("3. For LLM apps: enforce schema validation, grounding citations, and deterministic fallback.\n\n")
                    .append("Current Standing:\n").append(contextSummary).toString();
            case CAREER -> sb.append("Career & Placement Advisor:\n\n")
                    .append("Focus: ").append(userPrompt).append("\n")
                    .append("1. Quantify project impact in your resume (architecture, metrics, tests, deployment).\n")
                    .append("2. Practice STAR behavioral answers + live trade-off explanations.\n")
                    .append("3. Target one verifiable portfolio/mock-interview milestone this week.\n\n")
                    .append("Current Standing:\n").append(contextSummary).toString();
            case PERSONAL_GROWTH -> sb.append("Habit, Focus & Financial Discipline Coach:\n\n")
                    .append("Focus: ").append(userPrompt).append("\n")
                    .append("1. Shrink the activation threshold: start with a minimum-viable 25-minute deep-work block.\n")
                    .append("2. Track habits and spending honestly—never fabricate streaks.\n")
                    .append("3. Protect sleep and scheduled physical recovery.\n\n")
                    .append("Current Standing:\n").append(contextSummary).toString();
            default -> sb.append("LIFEQUEST Game Master Guidance:\n\n")
                    .append("Request: ").append(userPrompt).append("\n\n")
                    .append("Verified Player Context:\n").append(contextSummary).append("\n\n")
                    .append("Recommended Commands: Try `START DAY`, `WEAKNESS`, `NEXT QUEST`, `BOSS BATTLE`, `WEEKLY REPORT`, or switch into one of the 6 AI Learning Modes.").toString();
        };
    }
}
