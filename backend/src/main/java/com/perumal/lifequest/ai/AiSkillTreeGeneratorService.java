package com.perumal.lifequest.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiSkillTreeGeneratorService {

    private static final int MAX_BRANCHES = 6;
    private static final int MAX_TOTAL_NODES = 24;
    private static final long AI_COOLDOWN_MS = 1500L;

    private final LlmRouterService llmRouterService;
    private final ObjectMapper objectMapper;
    private final Map<String, Long> lastGenByUser = new ConcurrentHashMap<>();

    public AiSkillTreeGeneratorService(LlmRouterService llmRouterService, ObjectMapper objectMapper) {
        this.llmRouterService = llmRouterService;
        this.objectMapper = objectMapper;
    }

    public record GenerateInput(
            String skillName,
            String description,
            String learningGoal,
            String currentKnowledgeLevel,
            String targetProficiencyLevel,
            String availableLearningTime,
            String preferredLearningStyle
    ) {}

    public SkillTree generateTreePreview(String userId, GenerateInput input, boolean allowRateBypass) {
        String skill = input.skillName() == null ? "" : input.skillName().trim();
        long now = System.currentTimeMillis();
        if (!allowRateBypass && userId != null) {
            Long prev = lastGenByUser.get(userId);
            if (prev != null && (now - prev) < AI_COOLDOWN_MS) {
                // Fast deterministic fallback under rapid burst instead of hammering paid AI
                return buildAndValidate(input, buildRuleBasedPayload(input), "rate-guarded-fallback", true);
            }
            lastGenByUser.put(userId, now);
        }

        String systemPrompt = """
                You are an expert RPG Curriculum Architect. Return ONLY valid JSON (no markdown fences).
                Schema:
                {
                  "description": "string",
                  "branches": [
                    {
                      "name": "string",
                      "description": "string",
                      "nodes": [
                        {
                          "nodeId": "B1_N1",
                          "skillName": "string",
                          "description": "string",
                          "difficulty": "BEGINNER|INTERMEDIATE|ADVANCED|EXPERT",
                          "estimatedDuration": "45 min",
                          "prerequisites": ["B1_N1"],
                          "subskills": ["subskill 1", "subskill 2"],
                          "learningObjectives": ["obj 1", "obj 2"],
                          "recommendedResources": ["res 1"],
                          "practicalTask": "concrete hands-on exercise",
                          "completionCriteria": "verifiable criteria",
                          "xpReward": 25
                        }
                      ]
                    }
                  ],
                  "projects": ["project 1", "project 2"],
                  "milestones": ["milestone 1", "milestone 2"]
                }
                Rules: 3 to 5 branches, 3 to 4 nodes per branch, valid acyclic prerequisites, domain-authentic topics (never generic).
                """;

        String userPrompt = "Skill: " + skill
                + "\nGoal: " + safe(input.learningGoal(), "Master " + skill + " through practical application")
                + "\nCurrent Level: " + safe(input.currentKnowledgeLevel(), "BEGINNER")
                + "\nTarget Proficiency: " + safe(input.targetProficiencyLevel(), "INTERMEDIATE")
                + "\nAvailable Time: " + safe(input.availableLearningTime(), "45 min/day")
                + "\nPreferred Style: " + safe(input.preferredLearningStyle(), "Hands-on practice");

        AiProvider.AiResult aiRes = llmRouterService.generateResponse(
                systemPrompt, "Generating custom Skill Tree for: " + skill, userPrompt,
                Enums.AiLearningMode.GENERAL_GM, false);

        if (!aiRes.fallbackUsed() && aiRes.content() != null) {
            try {
                String json = extractJson(aiRes.content());
                JsonNode root = objectMapper.readTree(json);
                if (root != null && root.has("branches") && root.get("branches").isArray() && !root.get("branches").isEmpty()) {
                    return buildAndValidateFromJson(input, root, aiRes.providerUsed(), true);
                }
            } catch (Exception ignored) {
                // Fall back safely to domain-specific rule-based generator
            }
        }

        return buildAndValidate(input, buildRuleBasedPayload(input), "rule-based-curriculum-engine", false);
    }

    public SkillBranch regenerateSingleBranch(SkillTree tree, SkillBranch existingBranch, String userPromptHint) {
        GenerateInput input = new GenerateInput(
                tree.getName() + " — Focus: " + existingBranch.getName()
                        + (userPromptHint != null && !userPromptHint.isBlank() ? " (" + userPromptHint.trim() + ")" : ""),
                existingBranch.getDescription(),
                tree.getLearningGoal(),
                tree.getCurrentKnowledgeLevel(),
                tree.getTargetProficiencyLevel(),
                tree.getAvailableLearningTime(),
                tree.getPreferredLearningStyle()
        );
        SkillTree generated = generateTreePreview(tree.getUserId(), input, true);
        SkillBranch fresh = generated.getBranches().isEmpty() ? new SkillBranch() : generated.getBranches().get(0);
        fresh.setBranchId(existingBranch.getBranchId());
        fresh.setName(existingBranch.getName());
        fresh.setOrderIndex(existingBranch.getOrderIndex());
        for (int i = 0; i < fresh.getNodes().size(); i++) {
            SkillNode n = fresh.getNodes().get(i);
            n.setBranchId(existingBranch.getBranchId());
            n.setNodeId(existingBranch.getBranchId() + "_R" + (i + 1));
            n.setPrerequisites(i == 0 ? new ArrayList<>() : new ArrayList<>(List.of(fresh.getNodes().get(i - 1).getNodeId())));
        }
        return fresh;
    }

    private SkillTree buildAndValidateFromJson(GenerateInput input, JsonNode root, String provider, boolean aiFlag) {
        Map<String, Object> raw = objectMapper.convertValue(root, Map.class);
        return buildAndValidate(input, raw, provider, aiFlag);
    }

    @SuppressWarnings("unchecked")
    private SkillTree buildAndValidate(GenerateInput input, Map<String, Object> raw, String provider, boolean aiFlag) {
        SkillTree tree = new SkillTree();
        tree.setName(input.skillName().trim());
        tree.setDescription(safe(input.description(), str(raw.get("description"))));
        tree.setLearningGoal(safe(input.learningGoal(), "Build practical mastery in " + tree.getName()));
        tree.setCurrentKnowledgeLevel(safe(input.currentKnowledgeLevel(), "BEGINNER"));
        tree.setTargetProficiencyLevel(safe(input.targetProficiencyLevel(), "INTERMEDIATE"));
        tree.setAvailableLearningTime(safe(input.availableLearningTime(), "45 min/day"));
        tree.setPreferredLearningStyle(safe(input.preferredLearningStyle(), "Balanced practice & projects"));
        tree.setSourceType(aiFlag ? "AI_GENERATED" : "CUSTOM");
        tree.setProviderUsed(provider);
        tree.setAiGenerated(aiFlag);

        List<Map<String, Object>> rawBranches = (List<Map<String, Object>>) raw.getOrDefault("branches", List.of());
        List<SkillBranch> branches = new ArrayList<>();
        Set<String> allIds = new HashSet<>();
        int totalNodes = 0;

        for (int bIdx = 0; bIdx < Math.min(MAX_BRANCHES, rawBranches.size()); bIdx++) {
            Map<String, Object> rb = rawBranches.get(bIdx);
            SkillBranch branch = new SkillBranch();
            String branchId = "BR_" + (bIdx + 1);
            branch.setBranchId(branchId);
            branch.setName(safe(str(rb.get("name")), "Branch " + (bIdx + 1)));
            branch.setDescription(safe(str(rb.get("description")), "Core progression branch"));
            branch.setOrderIndex(bIdx);

            List<Map<String, Object>> rawNodes = (List<Map<String, Object>>) rb.getOrDefault("nodes", List.of());
            List<SkillNode> nodes = new ArrayList<>();
            for (int nIdx = 0; nIdx < rawNodes.size() && totalNodes < MAX_TOTAL_NODES; nIdx++) {
                Map<String, Object> rn = rawNodes.get(nIdx);
                SkillNode node = new SkillNode();
                String candidateId = str(rn.get("nodeId")).replaceAll("[^A-Za-z0-9_-]", "");
                if (candidateId.isEmpty() || allIds.contains(candidateId)) {
                    candidateId = branchId + "_N" + (nIdx + 1);
                }
                allIds.add(candidateId);
                node.setNodeId(candidateId);
                node.setBranchId(branchId);
                node.setSkillName(safe(str(rn.get("skillName")), "Skill " + (nIdx + 1)));
                node.setDescription(safe(str(rn.get("description")), "Master core concepts of " + node.getSkillName()));
                node.setDifficulty(normalizeDifficulty(str(rn.get("difficulty"))));
                node.setEstimatedDuration(safe(str(rn.get("estimatedDuration")), "45 min"));
                node.setPrerequisites(toStringList(rn.get("prerequisites")));
                node.setSubskills(toStringList(rn.get("subskills")));
                node.setLearningObjectives(toStringList(rn.get("learningObjectives")));
                node.setRecommendedResources(toStringList(rn.get("recommendedResources")));
                node.setPracticalTask(safe(str(rn.get("practicalTask")), "Complete a hands-on exercise for " + node.getSkillName()));
                node.setCompletionCriteria(safe(str(rn.get("completionCriteria")), "Document practical output and verify key concepts"));
                long xp = 25L;
                if (rn.get("xpReward") instanceof Number num) {
                    xp = Math.max(15L, Math.min(60L, num.longValue()));
                }
                node.setXpReward(xp);
                node.setCurrentProgress(0);
                nodes.add(node);
                totalNodes++;
            }
            branch.setNodes(nodes);
            branches.add(branch);
        }

        tree.setBranches(branches);
        tree.setProjects(toStringList(raw.get("projects")));
        tree.setMilestones(toStringList(raw.get("milestones")));

        sanitizePrerequisitesAndBreakCycles(tree);
        recomputeNodeStatuses(tree);
        return tree;
    }

    /** Ensures all prerequisite IDs exist, removes self-loops, and eliminates any cycle via DFS. */
    public void sanitizePrerequisitesAndBreakCycles(SkillTree tree) {
        Map<String, SkillNode> byId = new LinkedHashMap<>();
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                byId.put(n.getNodeId(), n);
            }
        }
        for (SkillNode n : byId.values()) {
            List<String> valid = new ArrayList<>();
            for (String p : n.getPrerequisites()) {
                if (p != null && !p.equals(n.getNodeId()) && byId.containsKey(p) && !valid.contains(p)) {
                    valid.add(p);
                }
            }
            n.setPrerequisites(valid);
            n.setParentNodeId(valid.isEmpty() ? null : valid.get(0));
        }

        // DFS cycle removal: 0 = unvisited, 1 = visiting, 2 = done
        Map<String, Integer> state = new HashMap<>();
        for (String id : byId.keySet()) {
            if (state.getOrDefault(id, 0) == 0) {
                dfsClean(id, byId, state);
            }
        }
    }

    private void dfsClean(String id, Map<String, SkillNode> byId, Map<String, Integer> state) {
        state.put(id, 1);
        SkillNode node = byId.get(id);
        if (node != null) {
            List<String> keep = new ArrayList<>();
            for (String pre : node.getPrerequisites()) {
                int st = state.getOrDefault(pre, 0);
                if (st == 1) {
                    continue; // Back-edge cycle detected — drop this prerequisite edge
                }
                keep.add(pre);
                if (st == 0) {
                    dfsClean(pre, byId, state);
                }
            }
            node.setPrerequisites(keep);
            node.setParentNodeId(keep.isEmpty() ? null : keep.get(0));
        }
        state.put(id, 2);
    }

    /** Recomputes LOCKED vs AVAILABLE statuses while preserving COMPLETED / MASTERED / IN_PROGRESS nodes. */
    public void recomputeNodeStatuses(SkillTree tree) {
        Set<String> completedIds = new HashSet<>();
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                if ("COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus())) {
                    completedIds.add(n.getNodeId());
                }
            }
        }
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                if ("COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus())) {
                    n.setCurrentProgress(100);
                    continue;
                }
                boolean prereqsMet = n.getPrerequisites().stream().allMatch(completedIds::contains);
                if (!prereqsMet) {
                    n.setStatus("LOCKED");
                } else if ("LOCKED".equals(n.getStatus()) || n.getStatus() == null) {
                    n.setStatus("AVAILABLE");
                }
            }
        }
    }

    // --- Domain-specific intelligent fallback generator ---
    private Map<String, Object> buildRuleBasedPayload(GenerateInput input) {
        String s = input.skillName().trim();
        String lower = s.toLowerCase(Locale.ROOT);

        if (lower.contains("japanese") || lower.contains("nihongo") || lower.contains("jlpt")) {
            return spec("Structured Japanese Language mastery from Kana scripts to JLPT comprehension.",
                    List.of(
                            branch("Kana & Writing Foundations", "Master phonetic reading & stroke order before kanji.", List.of(
                                    node("JP_HIRA", "Hiragana Mastery", "Read and write all 46 basic Hiragana + voiced/combo syllables.", "BEGINNER", "60 min", List.of(), List.of("Gojuon rows a-n", "Dakuten & Yoon"), "Write all 46 Hiragana from memory and read 20 basic words.", "100% Hiragana recognition quiz", 25),
                                    node("JP_KATA", "Katakana Mastery", "Read and write Katakana for loanwords and menus.", "BEGINNER", "60 min", List.of("JP_HIRA"), List.of("Katakana chart", "Long vowels & small tsu"), "Transcribe 25 loanwords into Katakana accurately.", "Pass Katakana reading drill", 25),
                                    node("JP_KANJI1", "Essential Kanji (N5)", "Learn 80 foundational Kanji radicals, stroke order, and readings.", "INTERMEDIATE", "90 min", List.of("JP_KATA"), List.of("Radicals", "On-yomi vs Kun-yomi"), "Create spaced-repetition flashcards for 30 N5 Kanji.", "Recall meaning and reading of 30 Kanji", 35)
                            )),
                            branch("Vocabulary & Core Grammar", "Build natural Japanese sentences using particles and verb conjugations.", List.of(
                                    node("JP_VOCAB", "Core Daily Vocabulary", "Acquire 300 high-frequency nouns, adjectives, and verbs.", "BEGINNER", "45 min", List.of("JP_HIRA"), List.of("Numbers & time", "i/na-adjectives"), "Build a themed vocabulary deck of 50 daily phrases.", "Recall 40/50 words in context", 25),
                                    node("JP_GRAM", "Particles & Sentence Construction", "Master wa, ga, o, ni, de, e particles and masu/te-form.", "INTERMEDIATE", "60 min", List.of("JP_VOCAB"), List.of("wa vs ga", "te-form & past tense"), "Write 15 original Japanese sentences describing your day.", "Correct particle usage across 15 sentences", 35)
                            )),
                            branch("Listening, Speaking & JLPT Prep", "Apply grammar in real comprehension and JLPT mock drills.", List.of(
                                    node("JP_LISTEN", "Listening & Shadowing", "Train ear comprehension on slow native dialogues.", "INTERMEDIATE", "40 min", List.of("JP_GRAM"), List.of("Shadowing cadence", "Polite keigo basics"), "Shadow a 3-minute beginner audio track 3 times.", "Summarize key dialogue meaning", 30),
                                    node("JP_JLPT", "Reading & JLPT Mock", "Read graded short passages and complete a timed JLPT N5/N4 section.", "ADVANCED", "75 min", List.of("JP_KANJI1", "JP_LISTEN"), List.of("Passage skimming", "Timed mock stamina"), "Complete one JLPT mock reading + listening section.", "Score >= 70% on timed mock", 45)
                            ))
                    ),
                    List.of("Handwritten Self-Introduction Essay in Japanese", "Completed Timed JLPT N5 Practice Section"),
                    List.of("Read Kana Fluently", "Construct Independent Sentences", "Pass JLPT Readiness Check")
            );
        }

        if (lower.contains("python")) {
            return spec("Progressive Python Programming tree from syntax basics to OOP and real projects.",
                    List.of(
                            branch("Syntax & Control Flow", "Master Python fundamentals cleanly.", List.of(
                                    node("PY_SYN", "Syntax, Variables & Data Types", "Master int, float, str, bool, f-strings, and input/output.", "BEGINNER", "45 min", List.of(), List.of("Dynamic typing", "String slicing"), "Write a CLI calculator & unit converter script.", "Script handles valid inputs cleanly", 20),
                                    node("PY_CTRL", "Conditions & Loops", "Build branching logic with if/elif/else, for/while, and comprehensions.", "BEGINNER", "50 min", List.of("PY_SYN"), List.of("List comprehensions", "Loop guards"), "Solve 5 loop & condition coding challenges.", "All 5 challenges pass edge tests", 25)
                            )),
                            branch("Functions & Data Structures", "Write modular code with core Python collections.", List.of(
                                    node("PY_FN", "Functions & Scope", "Define clean functions, default args, *args/**kwargs, and lambdas.", "INTERMEDIATE", "50 min", List.of("PY_CTRL"), List.of("Pure functions", "Type hints"), "Refactor a script into reusable typed functions.", "Unit tests pass for each function", 30),
                                    node("PY_DS", "Lists, Dicts, Sets & Tuples", "Choose optimal O(1)/O(n) structures for real data tasks.", "INTERMEDIATE", "60 min", List.of("PY_FN"), List.of("Dict hashing", "Set operations"), "Build a frequency analyzer for text logs.", "Explain Big-O lookup choices", 35)
                            )),
                            branch("OOP, Files & Libraries", "Structure maintainable applications and automate workflows.", List.of(
                                    node("PY_OOP", "OOP & File/Error Handling", "Design classes, inheritance, context managers (`with`), and exceptions.", "INTERMEDIATE", "70 min", List.of("PY_DS"), List.of("Dunder methods", "JSON/CSV I/O"), "Build a persistent JSON-backed CLI task tracker.", "Data persists across restarts cleanly", 40),
                                    node("PY_LIB", "Standard & Ecosystem Libraries + Project", "Use pathlib, requests/pytest, or pandas/FastAPI in a capstone project.", "ADVANCED", "90 min", List.of("PY_OOP"), List.of("venv & pip", "pytest assertions"), "Build and test a complete Python automation or API mini-project.", "Repository with passing pytest suite", 50)
                            ))
                    ),
                    List.of("JSON-Backed CLI Application", "Tested Python Automation / API Capstone"),
                    List.of("Write Clean Python Functions", "Master Core Data Structures", "Ship Tested Python Project")
            );
        }

        if (lower.contains("cyber") || lower.contains("security") || lower.contains("hacking")) {
            return spec("Ethical & defensive Cybersecurity Skill Tree with strict authorized lab boundaries.",
                    List.of(
                            branch("Networking & OS Foundations", "Understand packets, protocols, and Linux internals.", List.of(
                                    node("CY_NET", "Networking Fundamentals", "Master TCP/IP, DNS, HTTP/HTTPS, ports, and packet inspection.", "BEGINNER", "60 min", List.of(), List.of("OSI & TCP/IP", "TLS handshake"), "Capture and inspect local loopback HTTP traffic in Wireshark.", "Explain 3-way handshake & DNS lookup", 25),
                                    node("CY_LIN", "Linux & Permissions", "Navigate shell, systemd, chmod/chown, SSH hardening, and logs.", "BEGINNER", "60 min", List.of("CY_NET"), List.of("File permissions", "journalctl & auth.log"), "Audit permissions and running services on a local Linux VM.", "Produce system hardening checklist", 30)
                            )),
                            branch("Cryptography & Web Security", "Secure web apps and data against common flaws.", List.of(
                                    node("CY_CRYP", "Applied Cryptography", "Distinguish hashing (BCrypt/Argon2), symmetric (AES), and asymmetric (RSA/ECC).", "INTERMEDIATE", "55 min", List.of("CY_NET"), List.of("Salted password hashing", "JWT signing"), "Verify JWT signatures and explain why MD5 fails for passwords.", "Document 4 crypto pitfalls", 35),
                                    node("CY_WEB", "Web Security (OWASP Top 10)", "Understand SQLi, XSS, CSRF, SSRF, and broken access control.", "INTERMEDIATE", "75 min", List.of("CY_LIN", "CY_CRYP"), List.of("Parameterized queries", "CSP & CORS"), "Complete an authorized OWASP Juice Shop / local sandbox exercise.", "Write root-cause & code fix for 2 vulnerabilities", 40)
                            )),
                            branch("Authorized Labs & Defense", "Apply ethical hacking & blue-team detection safely.", List.of(
                                    node("CY_ETH", "Authorized Security Labs", "Conduct structured enumeration & defense strictly in authorized sandboxes.", "ADVANCED", "80 min", List.of("CY_WEB"), List.of("Scope verification", "Safe reporting"), "Complete 2 TryHackMe / local lab boxes with written notes.", "Submitted lab walkthrough & mitigations", 45),
                                    node("CY_DEF", "Defensive Security & Incident Response", "Detect anomalies, harden endpoints, and triage alerts.", "ADVANCED", "90 min", List.of("CY_ETH"), List.of("SIEM alert triage", "Least privilege"), "Analyze sample auth logs to spot brute-force & fix rules.", "Verified incident response summary", 50)
                            ))
                    ),
                    List.of("Local Linux VM Hardening Report", "Authorized OWASP Mitigation Lab"),
                    List.of("Master Network & Linux Basics", "Mitigate OWASP Top 10", "Complete Authorized Defense Capstone")
            );
        }

        if (lower.contains("tnpsc") || lower.contains("govt") || lower.contains("government") || lower.contains("upsc") || lower.contains("ssc")) {
            return spec("Structured Government Examination mastery tree tuned for syllabus, aptitude, and accuracy.",
                    List.of(
                            branch("Syllabus & General Studies", "Master official notification scope and core Polity/History/Economy.", List.of(
                                    node("GOV_SYL", "Syllabus Mapping & Study Plan", "Break down official exam units, weightage, and standard books.", "BEGINNER", "45 min", List.of(), List.of("Unit weightage", "Previous cutoff trends"), "Map every syllabus unit with target completion dates.", "Completed syllabus tracker sheet", 20),
                                    node("GOV_GS", "Core Polity & TN/Indian History", "Master Constitution articles, freedom struggle, and Unit-8/9 highlights.", "INTERMEDIATE", "75 min", List.of("GOV_SYL"), List.of("Fundamental Rights", "TN socio-economic reforms"), "Summarize 2 Samacheer Kalvi chapters with 20 key facts.", "Recall 15/20 facts without notes", 30)
                            )),
                            branch("Quantitative Aptitude & Reasoning", "Build speed and accuracy on high-scoring math & reasoning.", List.of(
                                    node("GOV_APT", "Percentage, Ratio & Profit/Loss", "Master foundational arithmetic shortcuts cleanly.", "INTERMEDIATE", "60 min", List.of("GOV_SYL"), List.of("Percentage-fraction table", "Ratio scaling"), "Solve 25 timed aptitude questions and log errors.", "Score >= 80% accuracy on drill", 35),
                                    node("GOV_RSN", "Logical Reasoning & DI", "Solve coding-decoding, series, syllogism, and data interpretation.", "INTERMEDIATE", "55 min", List.of("GOV_APT"), List.of("Pattern recognition", "Elimination checks"), "Complete 20 reasoning questions under 20 minutes.", "Log time-per-question improvement", 35)
                            )),
                            branch("PYQs & Full Mock Mastery", "Convert knowledge into exam-day rank performance.", List.of(
                                    node("GOV_PYQ", "Previous-Year Question Analysis", "Solve and dissect 3 years of official PYQs.", "ADVANCED", "75 min", List.of("GOV_GS", "GOV_RSN"), List.of("Trap option detection", "Repeat topic patterns"), "Complete 50 PYQs with an error-log notebook.", "Written analysis of top 10 recurring traps", 40),
                                    node("GOV_MOCK", "Full Timed Mock Examination", "Simulate real OMR/CBT exam conditions with zero distractions.", "ADVANCED", "120 min", List.of("GOV_PYQ"), List.of("Time allocation", "Negative-mark control"), "Finish 1 full-length mock test and review every wrong answer.", "Recorded score, accuracy %, and weak units", 50)
                            ))
                    ),
                    List.of("Complete PYQ Error-Log Dossier", "Timed Full Mock Review"),
                    List.of("Lock Official Syllabus", "Master Aptitude Speed", "Clear Full Mock Benchmark")
            );
        }

        // Dynamic bespoke synthesis for ANY arbitrary skill (Data Science, Rust, Video Editing, Finance, Chess, etc.)
        return spec("Custom structured progression tree for " + s + " tailored to " + safe(input.targetProficiencyLevel(), "INTERMEDIATE") + " mastery.",
                List.of(
                        branch("Foundations of " + s, "Core terminology, setup, and mental models in " + s + ".", List.of(
                                node("BR1_N1", s + " Fundamentals & Setup", "Understand core principles, tools, and workspace setup for " + s + ".", "BEGINNER", "45 min", List.of(), List.of("Core vocabulary", "Environment/tool setup"), "Set up your practice environment and summarize 5 core principles of " + s + ".", "Written 5-point summary + working setup", 20),
                                node("BR1_N2", "Core Mechanics of " + s, "Practice the essential building blocks and foundational rules of " + s + ".", "BEGINNER", "50 min", List.of("BR1_N1"), List.of("Foundational drills", "Common beginner mistakes"), "Complete 3 starter drills in " + s + " without copying solutions.", "Verified completion of 3 starter exercises", 25)
                        )),
                        branch("Applied Techniques in " + s, "Turn foundational knowledge of " + s + " into repeatable skill.", List.of(
                                node("BR2_N1", "Structured " + s + " Workflows", "Combine basic mechanics into repeatable workflows and patterns.", "INTERMEDIATE", "60 min", List.of("BR1_N2"), List.of("Pattern selection", "Error debugging"), "Execute a guided 45-minute focused practice block on " + s + ".", "Document workflow steps and self-corrections", 30),
                                node("BR2_N2", "Problem Solving & Critique", "Diagnose weak spots and solve intermediate scenarios in " + s + ".", "INTERMEDIATE", "65 min", List.of("BR2_N1"), List.of("Speed & accuracy", "Edge-case handling"), "Solve 5 intermediate scenarios/problems in " + s + ".", "At least 4/5 verified with reflection notes", 35)
                        )),
                        branch("Mastery & Capstone in " + s, "Synthesize everything into real-world deliverables.", List.of(
                                node("BR3_N1", "Independent " + s + " Mini-Project", "Design and complete an independent practical artifact in " + s + ".", "ADVANCED", "90 min", List.of("BR2_N2"), List.of("End-to-end execution", "Quality review"), "Build and test a complete real-world mini-project demonstrating " + s + ".", "Working deliverable + self-assessment log", 45),
                                node("BR3_N2", s + " Practical Assessment & Mastery", "Verify deep retention, teach-back clarity, and next-tier readiness.", "ADVANCED", "60 min", List.of("BR3_N1"), List.of("Blind recall", "Portfolio documentation"), "Complete a timed practical challenge or teach-back summary in " + s + ".", "Verified mastery checklist + evidence note", 50)
                        ))
                ),
                List.of("Starter Practice Portfolio in " + s, "End-to-End " + s + " Capstone Deliverable"),
                List.of("Establish " + s + " Foundations", "Demonstrate Applied Fluency", "Ship " + s + " Capstone")
        );
    }

    private Map<String, Object> spec(String desc, List<Map<String, Object>> branches, List<String> projects, List<String> milestones) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("description", desc);
        m.put("branches", branches);
        m.put("projects", projects);
        m.put("milestones", milestones);
        return m;
    }

    private Map<String, Object> branch(String name, String desc, List<Map<String, Object>> nodes) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("name", name);
        b.put("description", desc);
        b.put("nodes", nodes);
        return b;
    }

    private Map<String, Object> node(String id, String name, String desc, String diff, String dur,
                                     List<String> prereqs, List<String> subs, String task, String criteria, long xp) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("nodeId", id);
        n.put("skillName", name);
        n.put("description", desc);
        n.put("difficulty", diff);
        n.put("estimatedDuration", dur);
        n.put("prerequisites", prereqs);
        n.put("subskills", subs);
        n.put("learningObjectives", List.of("Understand " + name, "Apply " + name + " in practical exercises"));
        n.put("recommendedResources", List.of("Official documentation & structured practice notes for " + name));
        n.put("practicalTask", task);
        n.put("completionCriteria", criteria);
        n.put("xpReward", xp);
        return n;
    }

    private String extractJson(String raw) {
        String s = raw.trim();
        if (s.startsWith("```")) {
            int firstNl = s.indexOf('\n');
            int lastFence = s.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                s = s.substring(firstNl + 1, lastFence).trim();
            }
        }
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return s.substring(start, end + 1);
        }
        return s;
    }

    private String normalizeDifficulty(String d) {
        String u = d == null ? "" : d.trim().toUpperCase(Locale.ROOT);
        return switch (u) {
            case "BEGINNER", "INTERMEDIATE", "ADVANCED", "EXPERT" -> u;
            default -> "BEGINNER";
        };
    }

    private List<String> toStringList(Object val) {
        if (!(val instanceof List<?> rawList)) return new ArrayList<>();
        List<String> out = new ArrayList<>();
        for (Object o : rawList) {
            if (o != null && !o.toString().isBlank()) out.add(o.toString().trim());
        }
        return out;
    }

    private String str(Object o) {
        return o == null ? "" : o.toString().trim();
    }

    private String safe(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
