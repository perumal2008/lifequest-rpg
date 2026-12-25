package com.perumal.lifequest.service;

import com.perumal.lifequest.ai.AiSkillTreeGeneratorService;
import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.SkillBranch;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.model.SkillNode;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.model.SkillTreeHistory;
import com.perumal.lifequest.model.UserSkill;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import com.perumal.lifequest.repository.SkillTreeHistoryRepository;
import com.perumal.lifequest.repository.SkillTreeRepository;
import com.perumal.lifequest.repository.UserSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class SkillTreeManagementService {

    private final SkillTreeRepository treeRepository;
    private final SkillTreeHistoryRepository historyRepository;
    private final SkillCatalogRepository skillCatalogRepository;
    private final UserSkillRepository userSkillRepository;
    private final AiSkillTreeGeneratorService generatorService;
    private final XpLedgerService xpLedgerService;
    private final MissionEngineService missionEngineService;
    private final AchievementService achievementService;
    private final PlayerProfileService playerProfileService;
    private final AuditLogService auditLogService;

    public SkillTreeManagementService(SkillTreeRepository treeRepository,
                                      SkillTreeHistoryRepository historyRepository,
                                      SkillCatalogRepository skillCatalogRepository,
                                      UserSkillRepository userSkillRepository,
                                      AiSkillTreeGeneratorService generatorService,
                                      XpLedgerService xpLedgerService,
                                      MissionEngineService missionEngineService,
                                      AchievementService achievementService,
                                      PlayerProfileService playerProfileService,
                                      AuditLogService auditLogService) {
        this.treeRepository = treeRepository;
        this.historyRepository = historyRepository;
        this.skillCatalogRepository = skillCatalogRepository;
        this.userSkillRepository = userSkillRepository;
        this.generatorService = generatorService;
        this.xpLedgerService = xpLedgerService;
        this.missionEngineService = missionEngineService;
        this.achievementService = achievementService;
        this.playerProfileService = playerProfileService;
        this.auditLogService = auditLogService;
    }

    public Map<String, Object> listForUser(String userId, boolean includeArchived) {
        List<SkillTree> active = treeRepository.findByUserIdAndArchivedOrderByUpdatedAtDesc(userId, false);
        List<SkillTree> archived = includeArchived
                ? treeRepository.findByUserIdAndArchivedOrderByUpdatedAtDesc(userId, true)
                : List.of();
        List<SkillTreeHistory> history = historyRepository.findByUserIdOrderByRecordedAtDesc(userId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("trees", active);
        out.put("archivedTrees", archived);
        out.put("history", history.stream().limit(25).toList());
        return out;
    }

    public SkillTree getTree(String userId, String treeId) {
        return treeRepository.findByIdAndUserId(treeId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Skill tree not found"));
    }

    public SkillTree generatePreview(String userId, Map<String, Object> req) {
        String skillName = str(req.get("skillName"));
        if (skillName.length() < 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Enter a skill name (at least 2 characters).");
        }
        AiSkillTreeGeneratorService.GenerateInput input = new AiSkillTreeGeneratorService.GenerateInput(
                skillName,
                str(req.get("description")),
                str(req.get("learningGoal")),
                str(req.get("currentKnowledgeLevel")),
                str(req.get("targetProficiencyLevel")),
                str(req.get("availableLearningTime")),
                str(req.get("preferredLearningStyle"))
        );
        return generatorService.generateTreePreview(userId, input, false);
    }

    @SuppressWarnings("unchecked")
    public SkillTree createTree(String userId, Map<String, Object> req) {
        String name = str(req.get("name"));
        if (name.isEmpty()) name = str(req.get("skillName"));
        if (name.length() < 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Skill tree name must be at least 2 characters.");
        }

        Instant now = Instant.now();
        SkillTree tree = new SkillTree();
        tree.setUserId(userId);
        tree.setName(name);
        tree.setDescription(str(req.get("description")).isEmpty()
                ? "Custom skill tree for " + name : str(req.get("description")));
        tree.setLearningGoal(str(req.get("learningGoal")));
        tree.setCurrentKnowledgeLevel(def(str(req.get("currentKnowledgeLevel")), "BEGINNER"));
        tree.setTargetProficiencyLevel(def(str(req.get("targetProficiencyLevel")), "INTERMEDIATE"));
        tree.setAvailableLearningTime(def(str(req.get("availableLearningTime")), "45 min/day"));
        tree.setPreferredLearningStyle(str(req.get("preferredLearningStyle")));
        tree.setAiGenerated(Boolean.TRUE.equals(req.get("aiGenerated")));
        tree.setSourceType(tree.isAiGenerated() ? "AI_GENERATED" : "CUSTOM");
        tree.setProviderUsed(def(str(req.get("providerUsed")), "manual"));
        tree.setProjects(toStringList(req.get("projects")));
        tree.setMilestones(toStringList(req.get("milestones")));

        List<SkillBranch> branches = new ArrayList<>();
        if (req.get("branches") instanceof List<?> rawBranches && !rawBranches.isEmpty()) {
            int bIdx = 0;
            for (Object bo : rawBranches) {
                if (bo instanceof SkillBranch sb) {
                    if (sb.getBranchId() == null || sb.getBranchId().isBlank()) sb.setBranchId("BR_" + (bIdx + 1));
                    sb.setOrderIndex(bIdx++);
                    for (int ni = 0; ni < sb.getNodes().size(); ni++) {
                        SkillNode sn = sb.getNodes().get(ni);
                        sn.setBranchId(sb.getBranchId());
                        if (sn.getNodeId() == null || sn.getNodeId().isBlank()) {
                            sn.setNodeId(sb.getBranchId() + "_N" + (ni + 1));
                        }
                    }
                    branches.add(sb);
                } else if (bo instanceof Map<?, ?> bm) {
                    SkillBranch br = new SkillBranch();
                    String brId = def(str(bm.get("branchId")), "BR_" + (bIdx + 1));
                    br.setBranchId(brId);
                    br.setName(def(str(bm.get("name")), "Branch " + (bIdx + 1)));
                    br.setDescription(str(bm.get("description")));
                    br.setOrderIndex(bIdx++);
                    List<SkillNode> nodes = new ArrayList<>();
                    if (bm.get("nodes") instanceof List<?> rawNodes) {
                        int nIdx = 0;
                        for (Object no : rawNodes) {
                            if (!(no instanceof Map<?, ?> nm)) continue;
                            SkillNode sn = mapToNode((Map<String, Object>) nm, brId, nIdx++);
                            nodes.add(sn);
                        }
                    }
                    br.setNodes(nodes);
                    branches.add(br);
                }
            }
        } else {
            SkillBranch starter = new SkillBranch();
            starter.setBranchId("BR_1");
            starter.setName("Core Foundations");
            starter.setDescription("Initial learning branch for " + name);
            starter.setOrderIndex(0);
            branches.add(starter);
        }

        tree.setBranches(branches);
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setCreatedAt(now);
        tree.setUpdatedAt(now);

        SkillTree saved = treeRepository.save(tree);
        auditLogService.record(userId, "SKILL_TREE_CREATED", "skill_trees", saved.getId(),
                "Created skill tree: " + saved.getName());
        return saved;
    }

    public SkillTree importPredefinedTree(String userId, String categoryName) {
        Enums.SkillTreeCategory cat;
        try {
            cat = Enums.SkillTreeCategory.valueOf(categoryName.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Unknown standard tree category: " + categoryName);
        }

        List<SkillCatalog> catalog = skillCatalogRepository.findAllByOrderByTreeCategoryAscTierAsc()
                .stream().filter(s -> s.getTreeCategory() == cat).toList();
        if (catalog.isEmpty()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "No skills found in category: " + categoryName);
        }
        Map<String, UserSkill> unlockedMap = new HashMap<>();
        for (UserSkill us : userSkillRepository.findByUserId(userId)) {
            unlockedMap.put(us.getSkillCode(), us);
        }

        SkillTree tree = new SkillTree();
        tree.setUserId(userId);
        tree.setName(cat.getDisplayName());
        tree.setDescription("Customizable copy of " + cat.getDisplayName() + " preserving existing unlocked mastery.");
        tree.setLearningGoal("Master " + cat.getDisplayName());
        tree.setSourceType("PREDEFINED_COPY");
        tree.setSourceCategory(cat.name());

        Map<Integer, List<SkillNode>> byTier = new LinkedHashMap<>();
        for (SkillCatalog item : catalog) {
            SkillNode node = new SkillNode();
            node.setNodeId(item.getCode());
            node.setBranchId("TIER_" + item.getTier());
            node.setSkillName(item.getName());
            node.setDescription(item.getDescription());
            node.setDifficulty(item.getTier() >= 3 ? "ADVANCED" : item.getTier() == 2 ? "INTERMEDIATE" : "BEGINNER");
            node.setPrerequisites(new ArrayList<>(item.getPrerequisites()));
            node.setSubskills(new ArrayList<>(item.getLearningMilestones()));
            node.setLearningObjectives(new ArrayList<>(item.getLearningMilestones()));
            node.setPracticalTask(item.getPracticalChallenge());
            node.setCompletionCriteria(item.getAssessmentCriteria());
            node.setXpReward(Math.max(15L, Math.min(60L, item.getXpReward())));
            UserSkill us = unlockedMap.get(item.getCode());
            if (us != null && us.getStatus() == Enums.SkillStatus.UNLOCKED) {
                node.setStatus("COMPLETED");
                node.setCurrentProgress(100);
                node.setCompletedAt(us.getUnlockedAt());
                node.setCompletionEvidence(us.getCompletionEvidence());
            }
            byTier.computeIfAbsent(item.getTier(), k -> new ArrayList<>()).add(node);
        }

        List<SkillBranch> branches = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<Integer, List<SkillNode>> entry : byTier.entrySet()) {
            SkillBranch br = new SkillBranch();
            br.setBranchId("TIER_" + entry.getKey());
            br.setName("Tier " + entry.getKey() + " Mastery");
            br.setDescription("Imported Tier " + entry.getKey() + " skills");
            br.setOrderIndex(idx++);
            br.setNodes(entry.getValue());
            branches.add(br);
        }
        tree.setBranches(branches);
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        Instant now = Instant.now();
        tree.setCreatedAt(now);
        tree.setUpdatedAt(now);
        return treeRepository.save(tree);
    }

    @SuppressWarnings("unchecked")
    public SkillTree updateTree(String userId, String treeId, Map<String, Object> req) {
        SkillTree tree = getTree(userId, treeId);
        if (req.containsKey("name") && !str(req.get("name")).isEmpty()) tree.setName(str(req.get("name")));
        if (req.containsKey("description")) tree.setDescription(str(req.get("description")));
        if (req.containsKey("learningGoal")) tree.setLearningGoal(str(req.get("learningGoal")));
        if (req.containsKey("currentKnowledgeLevel")) tree.setCurrentKnowledgeLevel(str(req.get("currentKnowledgeLevel")));
        if (req.containsKey("targetProficiencyLevel")) tree.setTargetProficiencyLevel(str(req.get("targetProficiencyLevel")));
        if (req.containsKey("availableLearningTime")) tree.setAvailableLearningTime(str(req.get("availableLearningTime")));
        if (req.get("branchOrder") instanceof List<?> order) {
            Map<String, SkillBranch> map = new LinkedHashMap<>();
            tree.getBranches().forEach(b -> map.put(b.getBranchId(), b));
            List<SkillBranch> reordered = new ArrayList<>();
            int idx = 0;
            for (Object idObj : order) {
                SkillBranch b = map.remove(str(idObj));
                if (b != null) {
                    b.setOrderIndex(idx++);
                    reordered.add(b);
                }
            }
            for (SkillBranch rem : map.values()) {
                rem.setOrderIndex(idx++);
                reordered.add(rem);
            }
            tree.setBranches(reordered);
        }
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public SkillTree addBranch(String userId, String treeId, Map<String, Object> req) {
        SkillTree tree = getTree(userId, treeId);
        String name = str(req.get("name"));
        if (name.length() < 2) throw new BusinessException(HttpStatus.BAD_REQUEST, "Branch name required.");
        SkillBranch branch = new SkillBranch();
        branch.setBranchId("BR_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        branch.setName(name);
        branch.setDescription(str(req.get("description")));
        branch.setOrderIndex(tree.getBranches().size());
        tree.getBranches().add(branch);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public SkillTree deleteBranch(String userId, String treeId, String branchId) {
        SkillTree tree = getTree(userId, treeId);
        boolean removed = tree.getBranches().removeIf(b -> b.getBranchId().equals(branchId));
        if (!removed) throw new BusinessException(HttpStatus.NOT_FOUND, "Branch not found.");
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public SkillTree addNode(String userId, String treeId, Map<String, Object> req) {
        SkillTree tree = getTree(userId, treeId);
        String branchId = str(req.get("branchId"));
        SkillBranch branch = tree.getBranches().stream()
                .filter(b -> b.getBranchId().equals(branchId))
                .findFirst()
                .orElseGet(() -> tree.getBranches().isEmpty() ? null : tree.getBranches().get(0));
        if (branch == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Create a branch before adding skill nodes.");
        }
        SkillNode node = mapToNode(req, branch.getBranchId(), branch.getNodes().size());
        node.setManualEdited(true);
        branch.getNodes().add(node);
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public SkillTree updateNode(String userId, String treeId, String nodeId, Map<String, Object> req) {
        SkillTree tree = getTree(userId, treeId);
        SkillNode node = findNode(tree, nodeId);
        if (req.containsKey("skillName") && !str(req.get("skillName")).isEmpty()) node.setSkillName(str(req.get("skillName")));
        if (req.containsKey("description")) node.setDescription(str(req.get("description")));
        if (req.containsKey("difficulty") && !str(req.get("difficulty")).isEmpty()) node.setDifficulty(str(req.get("difficulty")).toUpperCase(Locale.ROOT));
        if (req.containsKey("estimatedDuration")) node.setEstimatedDuration(str(req.get("estimatedDuration")));
        if (req.containsKey("practicalTask")) node.setPracticalTask(str(req.get("practicalTask")));
        if (req.containsKey("completionCriteria")) node.setCompletionCriteria(str(req.get("completionCriteria")));
        if (req.containsKey("prerequisites")) node.setPrerequisites(toStringList(req.get("prerequisites")));
        if (req.containsKey("subskills")) node.setSubskills(toStringList(req.get("subskills")));
        if (req.containsKey("learningObjectives")) node.setLearningObjectives(toStringList(req.get("learningObjectives")));
        if (req.containsKey("recommendedResources")) node.setRecommendedResources(toStringList(req.get("recommendedResources")));
        if (req.get("xpReward") instanceof Number n) node.setXpReward(Math.max(15L, Math.min(60L, n.longValue())));
        if (req.containsKey("currentProgress") && req.get("currentProgress") instanceof Number p) {
            int pct = Math.max(0, Math.min(100, p.intValue()));
            if (!"COMPLETED".equals(node.getStatus()) && !"MASTERED".equals(node.getStatus()) && !"LOCKED".equals(node.getStatus())) {
                node.setCurrentProgress(pct);
                if (pct > 0) node.setStatus("IN_PROGRESS");
            }
        }
        node.setManualEdited(true);
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public SkillTree deleteNode(String userId, String treeId, String nodeId) {
        SkillTree tree = getTree(userId, treeId);
        boolean removed = false;
        for (SkillBranch b : tree.getBranches()) {
            if (b.getNodes().removeIf(n -> n.getNodeId().equals(nodeId))) {
                removed = true;
            }
        }
        if (!removed) throw new BusinessException(HttpStatus.NOT_FOUND, "Skill node not found.");
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    /** Regenerates tree via AI/fallback while ALWAYS preserving completed & manually edited nodes. */
    public Map<String, Object> regenerateTree(String userId, String treeId, boolean apply) {
        SkillTree current = getTree(userId, treeId);
        AiSkillTreeGeneratorService.GenerateInput input = new AiSkillTreeGeneratorService.GenerateInput(
                current.getName(), current.getDescription(), current.getLearningGoal(),
                current.getCurrentKnowledgeLevel(), current.getTargetProficiencyLevel(),
                current.getAvailableLearningTime(), current.getPreferredLearningStyle()
        );
        SkillTree fresh = generatorService.generateTreePreview(userId, input, false);

        List<SkillNode> preserved = new ArrayList<>();
        for (SkillBranch b : current.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                if ("COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus()) || n.isManualEdited()) {
                    preserved.add(n);
                }
            }
        }

        List<String> preservedNames = preserved.stream().map(SkillNode::getSkillName).toList();
        List<String> addedNames = new ArrayList<>();
        Set<String> preservedLower = new HashSet<>();
        preserved.forEach(p -> preservedLower.add(p.getSkillName().toLowerCase(Locale.ROOT)));

        if (!preserved.isEmpty()) {
            SkillBranch preservedBranch = new SkillBranch();
            preservedBranch.setBranchId("BR_PRESERVED");
            preservedBranch.setName("Preserved & Completed Mastery");
            preservedBranch.setDescription("Completed or manually customized skills retained safely.");
            preservedBranch.setOrderIndex(0);
            for (SkillNode p : preserved) {
                p.setBranchId("BR_PRESERVED");
                preservedBranch.getNodes().add(p);
            }
            List<SkillBranch> mergedBranches = new ArrayList<>();
            mergedBranches.add(preservedBranch);
            int idx = 1;
            for (SkillBranch nb : fresh.getBranches()) {
                nb.getNodes().removeIf(nn -> preservedLower.contains(nn.getSkillName().toLowerCase(Locale.ROOT)));
                if (!nb.getNodes().isEmpty()) {
                    nb.setOrderIndex(idx++);
                    mergedBranches.add(nb);
                    nb.getNodes().forEach(nn -> addedNames.add(nn.getSkillName()));
                }
            }
            fresh.setBranches(mergedBranches);
        } else {
            fresh.getBranches().forEach(b -> b.getNodes().forEach(nn -> addedNames.add(nn.getSkillName())));
        }

        fresh.setId(current.getId());
        fresh.setUserId(userId);
        fresh.setCreatedAt(current.getCreatedAt());
        fresh.setUpdatedAt(Instant.now());
        generatorService.sanitizePrerequisitesAndBreakCycles(fresh);
        generatorService.recomputeNodeStatuses(fresh);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("preview", !apply);
        out.put("preservedCount", preserved.size());
        out.put("preservedNodes", preservedNames);
        out.put("addedNodes", addedNames);
        out.put("tree", apply ? treeRepository.save(fresh) : fresh);
        return out;
    }

    public SkillTree regenerateBranch(String userId, String treeId, String branchId, String hint) {
        SkillTree tree = getTree(userId, treeId);
        int idx = -1;
        for (int i = 0; i < tree.getBranches().size(); i++) {
            if (tree.getBranches().get(i).getBranchId().equals(branchId)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) throw new BusinessException(HttpStatus.NOT_FOUND, "Branch not found.");
        SkillBranch existing = tree.getBranches().get(idx);
        SkillBranch fresh = generatorService.regenerateSingleBranch(tree, existing, hint);

        // Retain completed/manual nodes from existing branch
        List<SkillNode> kept = new ArrayList<>();
        for (SkillNode n : existing.getNodes()) {
            if ("COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus()) || n.isManualEdited()) {
                kept.add(n);
            }
        }
        Set<String> keptIds = new HashSet<>();
        kept.forEach(k -> keptIds.add(k.getNodeId()));
        for (SkillNode fn : fresh.getNodes()) {
            if (!keptIds.contains(fn.getNodeId())) kept.add(fn);
        }
        fresh.setNodes(kept);
        tree.getBranches().set(idx, fresh);
        generatorService.sanitizePrerequisitesAndBreakCycles(tree);
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(Instant.now());
        return treeRepository.save(tree);
    }

    public Map<String, Object> completeNode(String userId, String treeId, String nodeId, String rawEvidence, boolean mastered) {
        String evidence = rawEvidence == null ? "" : rawEvidence.trim();
        if (evidence.length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Meaningful practical completion evidence (min 8 chars) is required before XP can be awarded.");
        }
        SkillTree tree = getTree(userId, treeId);
        SkillNode node = findNode(tree, nodeId);
        if ("LOCKED".equals(node.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Prerequisites must be completed first: " + String.join(", ", node.getPrerequisites()));
        }
        if ("COMPLETED".equals(node.getStatus()) || "MASTERED".equals(node.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "Skill node already completed; duplicate XP blocked.");
        }

        Instant now = Instant.now();
        node.setStatus(mastered ? "MASTERED" : "COMPLETED");
        node.setCurrentProgress(100);
        node.setCompletedAt(now);
        node.setCompletionEvidence(evidence);

        long xpReward = Math.max(15L, Math.min(60L, node.getXpReward()));
        XpTransaction tx = xpLedgerService.awardVerifiedXp(
                userId, null, nodeId, Enums.ActivityCategory.SKILL_ASSESSMENT,
                xpReward, evidence,
                "CSKILL:" + treeId + ":" + nodeId,
                "Custom Skill Node [" + tree.getName() + "]: " + node.getSkillName()
        );
        node.setRewardTransactionUid(tx.getTransactionUid());
        generatorService.recomputeNodeStatuses(tree);
        tree.setUpdatedAt(now);
        SkillTree saved = treeRepository.save(tree);

        var achievements = achievementService.evaluateAndUnlock(userId);
        auditLogService.record(userId, "CUSTOM_SKILL_COMPLETED", "skill_trees", treeId,
                "Completed node " + node.getSkillName() + " in " + tree.getName());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("tree", saved);
        res.put("node", node);
        res.put("xpTransaction", tx);
        res.put("stats", playerProfileService.getStats(userId));
        res.put("newlyUnlockedAchievements", achievements);
        return res;
    }

    public Map<String, Object> addNodeToQuests(String userId, String treeId, String nodeId, String questType) {
        SkillTree tree = getTree(userId, treeId);
        SkillNode node = findNode(tree, nodeId);
        if (node.getLinkedMissionId() != null && !node.getLinkedMissionId().isBlank()) {
            throw new BusinessException(HttpStatus.CONFLICT, "A quest for this skill node is already on your Quest Board.");
        }
        String qt = questType == null ? "PRACTICE" : questType.trim().toUpperCase(Locale.ROOT);
        Enums.MissionCategory cat = switch (qt) {
            case "PROJECT" -> Enums.MissionCategory.MAIN;
            case "ASSESSMENT", "REVISION" -> Enums.MissionCategory.WEEKLY;
            default -> Enums.MissionCategory.DAILY;
        };
        Enums.MissionDifficulty diff = switch (node.getDifficulty()) {
            case "ADVANCED", "EXPERT" -> Enums.MissionDifficulty.HARD;
            case "INTERMEDIATE" -> Enums.MissionDifficulty.MEDIUM;
            default -> Enums.MissionDifficulty.EASY;
        };
        Mission created = missionEngineService.createMission(
                userId,
                new RpgDtos.CreateMissionRequest(
                        "[" + tree.getName() + "] " + qt + ": " + node.getSkillName(),
                        cat,
                        def(node.getPracticalTask(), node.getDescription()),
                        diff,
                        def(node.getCompletionCriteria(), "Complete practical task for " + node.getSkillName()),
                        node.getSubskills().isEmpty() ? List.of(node.getSkillName()) : node.getSubskills(),
                        45,
                        Enums.ActivityCategory.STUDY,
                        Enums.AttributeKey.LEARNING_SPEED,
                        def(node.getCompletionCriteria(), "Verified practical deliverable"),
                        "Submit notes or artifact; note completing quest aids practice—complete skill node criteria to master node.",
                        Instant.now().plus(3, ChronoUnit.DAYS),
                        25L
                ),
                false,
                "Approved by user from Skill Tree: " + tree.getName(),
                null
        );
        node.setLinkedMissionId(created.getId());
        tree.setUpdatedAt(Instant.now());
        SkillTree saved = treeRepository.save(tree);
        return Map.of("mission", created, "tree", saved);
    }

    public SkillTree archiveTree(String userId, String treeId) {
        SkillTree tree = getTree(userId, treeId);
        tree.setArchived(true);
        tree.setArchivedAt(Instant.now());
        tree.setUpdatedAt(Instant.now());
        recordHistory(tree, "ARCHIVED", "Archived skill tree without altering XP or quest history");
        return treeRepository.save(tree);
    }

    public SkillTree restoreTree(String userId, String treeId) {
        SkillTree tree = getTree(userId, treeId);
        tree.setArchived(false);
        tree.setArchivedAt(null);
        tree.setUpdatedAt(Instant.now());
        recordHistory(tree, "RESTORED", "Restored archived skill tree");
        return treeRepository.save(tree);
    }

    public Map<String, Object> deleteTreePermanently(String userId, String treeId, boolean confirmed) {
        SkillTree tree = getTree(userId, treeId);
        int branchCount = tree.getBranches().size();
        int nodeCount = tree.getBranches().stream().mapToInt(b -> b.getNodes().size()).sum();
        int completedCount = (int) tree.getBranches().stream()
                .flatMap(b -> b.getNodes().stream())
                .filter(n -> "COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus()))
                .count();

        if (!confirmed) {
            return Map.of(
                    "confirmationRequired", true,
                    "treeId", tree.getId(),
                    "treeName", tree.getName(),
                    "branchCount", branchCount,
                    "nodeCount", nodeCount,
                    "completedCount", completedCount,
                    "note", "Historical XP transactions and completed quest records are permanently preserved."
            );
        }

        recordHistory(tree, "PERMANENTLY_DELETED",
                "Deleted tree structure (" + completedCount + " completed nodes preserved in history ledger; XP unchanged).");
        treeRepository.delete(tree);
        auditLogService.record(userId, "SKILL_TREE_DELETED", "skill_trees", treeId,
                "Deleted skill tree " + tree.getName() + " while preserving historical XP");

        return Map.of(
                "deleted", true,
                "treeName", tree.getName(),
                "historicalXpPreserved", true
        );
    }

    private void recordHistory(SkillTree tree, String eventType, String note) {
        SkillTreeHistory h = new SkillTreeHistory();
        h.setUserId(tree.getUserId());
        h.setTreeId(tree.getId());
        h.setTreeName(tree.getName());
        h.setEventType(eventType);
        h.setBranchCount(tree.getBranches().size());
        List<SkillNode> allNodes = tree.getBranches().stream().flatMap(b -> b.getNodes().stream()).toList();
        h.setNodeCount(allNodes.size());
        List<String> done = allNodes.stream()
                .filter(n -> "COMPLETED".equals(n.getStatus()) || "MASTERED".equals(n.getStatus()))
                .map(SkillNode::getSkillName)
                .toList();
        h.setCompletedNodeCount(done.size());
        h.setCompletedNodeSummaries(done);
        h.setNote(note);
        h.setRecordedAt(Instant.now());
        historyRepository.save(h);
    }

    private SkillNode findNode(SkillTree tree, String nodeId) {
        for (SkillBranch b : tree.getBranches()) {
            for (SkillNode n : b.getNodes()) {
                if (n.getNodeId().equals(nodeId)) return n;
            }
        }
        throw new BusinessException(HttpStatus.NOT_FOUND, "Skill node not found: " + nodeId);
    }

    private SkillNode mapToNode(Map<String, Object> nm, String branchId, int idx) {
        SkillNode node = new SkillNode();
        String nid = str(nm.get("nodeId")).replaceAll("[^A-Za-z0-9_-]", "");
        if (nid.isEmpty()) nid = branchId + "_N" + (idx + 1) + "_" + UUID.randomUUID().toString().substring(0, 4);
        node.setNodeId(nid);
        node.setBranchId(branchId);
        node.setSkillName(def(str(nm.get("skillName")), "Skill " + (idx + 1)));
        node.setDescription(str(nm.get("description")));
        node.setDifficulty(def(str(nm.get("difficulty")).toUpperCase(Locale.ROOT), "BEGINNER"));
        node.setEstimatedDuration(def(str(nm.get("estimatedDuration")), "45 min"));
        node.setPrerequisites(toStringList(nm.get("prerequisites")));
        node.setSubskills(toStringList(nm.get("subskills")));
        node.setLearningObjectives(toStringList(nm.get("learningObjectives")));
        node.setRecommendedResources(toStringList(nm.get("recommendedResources")));
        node.setPracticalTask(str(nm.get("practicalTask")));
        node.setCompletionCriteria(str(nm.get("completionCriteria")));
        if (nm.get("xpReward") instanceof Number xp) {
            node.setXpReward(Math.max(15L, Math.min(60L, xp.longValue())));
        }
        if ("COMPLETED".equals(str(nm.get("status"))) || "MASTERED".equals(str(nm.get("status")))) {
            node.setStatus(str(nm.get("status")));
            node.setCurrentProgress(100);
        }
        return node;
    }

    private List<String> toStringList(Object val) {
        if (!(val instanceof List<?> l)) return new ArrayList<>();
        List<String> out = new ArrayList<>();
        for (Object o : l) {
            if (o != null && !o.toString().isBlank()) out.add(o.toString().trim());
        }
        return out;
    }

    private String str(Object o) { return o == null ? "" : o.toString().trim(); }
    private String def(String v, String fb) { return (v == null || v.isBlank()) ? fb : v.trim(); }
}
