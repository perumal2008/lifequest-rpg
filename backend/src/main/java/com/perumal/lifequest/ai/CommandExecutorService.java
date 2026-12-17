package com.perumal.lifequest.ai;

import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.DailyLog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.model.MonthlyReport;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.model.WeeklyReport;
import com.perumal.lifequest.repository.MissionRepository;
import com.perumal.lifequest.service.AchievementService;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.LevelAndClassService;
import com.perumal.lifequest.service.MissionEngineService;
import com.perumal.lifequest.service.PlayerProfileService;
import com.perumal.lifequest.service.SkillTreeService;
import com.perumal.lifequest.service.TrackingAndReportService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CommandExecutorService {

    private static final List<String> KNOWN_COMMANDS = List.of(
            "PROFILE", "STATS", "START DAY", "UPDATE", "END DAY", "MISSIONS", "SKILLS",
            "ACHIEVEMENTS", "WEEKLY REPORT", "MONTHLY REPORT", "BOSS BATTLE", "LEVEL UP",
            "WEAKNESS", "NEXT QUEST", "RESET VIEW"
    );

    private final PlayerProfileService playerProfileService;
    private final AttributeService attributeService;
    private final MissionRepository missionRepository;
    private final MissionEngineService missionEngineService;
    private final SkillTreeService skillTreeService;
    private final AchievementService achievementService;
    private final TrackingAndReportService trackingAndReportService;
    private final LevelAndClassService levelAndClassService;

    public CommandExecutorService(PlayerProfileService playerProfileService,
                                  AttributeService attributeService,
                                  MissionRepository missionRepository,
                                  MissionEngineService missionEngineService,
                                  SkillTreeService skillTreeService,
                                  AchievementService achievementService,
                                  TrackingAndReportService trackingAndReportService,
                                  LevelAndClassService levelAndClassService) {
        this.playerProfileService = playerProfileService;
        this.attributeService = attributeService;
        this.missionRepository = missionRepository;
        this.missionEngineService = missionEngineService;
        this.skillTreeService = skillTreeService;
        this.achievementService = achievementService;
        this.trackingAndReportService = trackingAndReportService;
        this.levelAndClassService = levelAndClassService;
    }

    public String detectCommand(String rawMessage) {
        if (rawMessage == null) return null;
        String cleaned = rawMessage.trim().toUpperCase(Locale.ROOT);
        if (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1).trim();
        }
        for (String cmd : KNOWN_COMMANDS) {
            if (cleaned.equals(cmd) || cleaned.startsWith(cmd + " ")) {
                return cmd;
            }
        }
        return null;
    }

    public CommandExecutionResult execute(String userId, String command) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("command", command);

        String text = switch (command) {
            case "PROFILE" -> {
                Map<String, Object> pv = playerProfileService.getProfileView(userId);
                PlayerProfile p = (PlayerProfile) pv.get("profile");
                payload.put("profile", p);
                yield "PLAYER PROFILE — " + p.getPlayerName()
                        + "\nClass: " + p.getPrimaryClass().getDisplayName()
                        + "\nLevel: " + p.getLevel() + " (" + p.getRank() + ") | Total XP: " + p.getTotalXp()
                        + "\nEducation: " + p.getEducation() + " | Institution: " + p.getInstitution()
                        + "\nCareer Specialization: " + p.getCareerSpecialization()
                        + "\nVerified Achievements: " + p.getVerifiedAchievements().size()
                        + " | User-Reported Claims (0 XP): " + p.getUserReportedAchievements().size();
            }
            case "STATS" -> {
                Map<String, Object> stats = playerProfileService.getStats(userId);
                List<CharacterAttribute> attrs = attributeService.getAllForUser(userId);
                long known = attrs.stream().filter(a -> a.getCurrentScore() != null).count();
                payload.put("stats", stats);
                payload.put("attributes", attrs);
                yield "CHARACTER STATS — Level " + stats.get("level") + " (" + stats.get("rank") + ")"
                        + "\nTotal XP: " + stats.get("totalXp") + " | Today XP: " + stats.get("dailyXp")
                        + " | Weekly XP: " + stats.get("weeklyXp")
                        + "\nStreak: " + stats.get("currentStreak") + " day(s) (Best: " + stats.get("bestStreak") + ")"
                        + "\nMissions Completed: " + stats.get("completedMissions") + " | Pending: " + stats.get("pendingMissions")
                        + "\nAttributes Assessed: " + known + "/18 (" + (18 - known) + " UNKNOWN)";
            }
            case "START DAY" -> {
                Map<String, Object> dayStart = trackingAndReportService.startDay(userId);
                payload.putAll(dayStart);
                @SuppressWarnings("unchecked")
                List<Mission> todays = (List<Mission>) dayStart.get("todaysMissions");
                DailyLog dl = (DailyLog) dayStart.get("dailyLog");
                StringBuilder sb = new StringBuilder("START DAY CALIBRATED — Daily XP Target: " + dl.getDailyXpTarget() + " XP\n");
                for (Mission m : todays) {
                    sb.append("• [").append(m.getCategory()).append("] ").append(m.getTitle())
                      .append(" (").append(m.getXpReward()).append(" XP, ").append(m.getStatus()).append(")\n");
                }
                sb.append("Complete missions with genuine evidence to earn XP.");
                yield sb.toString();
            }
            case "UPDATE" -> {
                Map<String, Object> upd = trackingAndReportService.updateDayView(userId);
                payload.putAll(upd);
                @SuppressWarnings("unchecked")
                List<Mission> list = (List<Mission>) upd.get("actionableMissions");
                yield "ACTIVE & AVAILABLE MISSIONS (" + list.size() + ")\n"
                        + (list.isEmpty() ? "No active missions. Run START DAY or create a mission first."
                        : list.stream().limit(6).map(m -> "• " + m.getTitle() + " [" + m.getStatus() + "] — " + m.getXpReward() + " XP")
                        .reduce((a, b) -> a + "\n" + b).orElse(""))
                        + "\n\nOpen Mission Board to submit completion evidence + learning outcome.";
            }
            case "END DAY" -> {
                DailyLog log = trackingAndReportService.endDay(userId, new RpgDtos.DayEndRequest(null, "Generated via END DAY command"));
                payload.put("dailyLog", log);
                yield "END DAY REPORT (" + log.getLogDate() + ")\n"
                        + "Verified XP Earned: " + log.getXpEarned() + " / Target " + log.getDailyXpTarget()
                        + "\nCompleted: " + log.getCompletedMissionIds().size()
                        + " | Missed: " + log.getMissedMissionIds().size()
                        + "\nProductivity Rating: " + log.getProductivityRating() + "/10"
                        + "\nSuggestions: " + String.join("; ", log.getImprovementSuggestions());
            }
            case "MISSIONS" -> {
                List<Mission> active = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.ACTIVE);
                List<Mission> avail = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.AVAILABLE);
                payload.put("active", active);
                payload.put("available", avail);
                yield "MISSION LOG — Active: " + active.size() + " | Available: " + avail.size();
            }
            case "SKILLS" -> {
                Map<String, Object> prog = skillTreeService.getProgressSummary(userId);
                payload.put("skillProgress", prog);
                yield "SKILL TREES — Unlocked " + prog.get("totalUnlocked") + " / " + prog.get("totalSkills")
                        + " skills. Remember: XP alone never unlocks skills; prerequisites and practical assessment evidence are required.";
            }
            case "ACHIEVEMENTS" -> {
                List<Map<String, Object>> all = achievementService.getAllForUser(userId);
                long unlocked = all.stream().filter(a -> Boolean.TRUE.equals(a.get("unlocked"))).count();
                payload.put("achievements", all);
                yield "ACHIEVEMENTS — Unlocked " + unlocked + " / " + all.size() + " verified badges.";
            }
            case "WEEKLY REPORT" -> {
                WeeklyReport wr = trackingAndReportService.generateOrGetWeeklyReport(userId);
                payload.put("weeklyReport", wr);
                yield "WEEKLY REPORT (" + wr.getWeekStartDate() + " to " + wr.getWeekEndDate() + ")\n"
                        + "XP Earned: " + wr.getXpEarned() + " | Completed: " + wr.getMissionsCompleted()
                        + " | Missed: " + wr.getMissionsMissed() + " | Completion Rate: " + wr.getCompletionRate() + "%\n"
                        + "Consistency Days: " + wr.getConsistencyDays() + " | Rating: " + wr.getPerformanceRating()
                        + "\nWeakest Area: " + wr.getWeakestArea();
            }
            case "MONTHLY REPORT" -> {
                MonthlyReport mr = trackingAndReportService.generateOrGetMonthlyReport(userId);
                payload.put("monthlyReport", mr);
                yield "MONTHLY REPORT (" + mr.getMonthKey() + ")\n"
                        + "XP Earned: " + mr.getXpEarned() + " | Skills Unlocked: " + mr.getSkillsUnlocked()
                        + " | Achievements: " + mr.getAchievementsUnlocked()
                        + "\n" + mr.getCareerReadinessSummary() + "\n" + mr.getAcademicSummary();
            }
            case "BOSS BATTLE" -> {
                PlayerProfile p = (PlayerProfile) playerProfileService.getProfileView(userId).get("profile");
                String interest = !p.getTechnicalInterests().isEmpty() ? p.getTechnicalInterests().get(0) : "Full-Stack & Problem Solving";
                Mission boss = missionEngineService.createMission(userId, new RpgDtos.CreateMissionRequest(
                        "Boss Battle: Build & Verify " + interest + " Capstone Deliverable",
                        Enums.MissionCategory.BOSS_BATTLE,
                        "Complete an end-to-end practical implementation or challenging lab demonstrating real mastery in " + interest + ".",
                        Enums.MissionDifficulty.BOSS,
                        "Ship a working, tested solution or pass a challenging practical assessment",
                        List.of("Design architecture & edge cases", "Implement core logic without copying blindly", "Write verification tests & summarize trade-offs"),
                        120,
                        Enums.ActivityCategory.PROJECT,
                        Enums.AttributeKey.PROBLEM_SOLVING,
                        "Verified test suite or working repository/lab proof",
                        "Provide link/notes of implementation, tests passed, and architectural reflection",
                        Instant.now().plus(7, ChronoUnit.DAYS),
                        100L
                ), true, "Generated by BOSS BATTLE command aligned with player profile", null);
                payload.put("bossMission", boss);
                yield "BOSS BATTLE SUMMONED: " + boss.getTitle() + " (Reward: " + boss.getXpReward() + " XP upon verified completion).";
            }
            case "LEVEL UP" -> {
                PlayerProfile p = (PlayerProfile) playerProfileService.getProfileView(userId).get("profile");
                long needed = Math.max(0L, p.getXpForNextLevel() - p.getCurrentLevelXp());
                payload.put("level", p.getLevel());
                payload.put("rank", p.getRank());
                payload.put("xpRemaining", needed);
                yield "LEVEL PROGRESSION — Level " + p.getLevel() + " (" + p.getRank() + ")\n"
                        + "Current Level XP: " + p.getCurrentLevelXp() + " / " + p.getXpForNextLevel()
                        + " (" + needed + " XP needed for Level " + (p.getLevel() + 1) + ")\n"
                        + "Next Reward: " + levelAndClassService.nextLevelReward(p.getLevel());
            }
            case "WEAKNESS" -> {
                List<CharacterAttribute> attrs = attributeService.getAllForUser(userId);
                List<CharacterAttribute> unknown = attrs.stream().filter(a -> a.getCurrentScore() == null).toList();
                List<CharacterAttribute> lowest = attrs.stream()
                        .filter(a -> a.getCurrentScore() != null)
                        .sorted(Comparator.comparingInt(CharacterAttribute::getCurrentScore))
                        .limit(3)
                        .toList();
                payload.put("unknownCount", unknown.size());
                payload.put("lowestAttributes", lowest);
                StringBuilder sb = new StringBuilder("WEAKNESS & GAP ANALYSIS\n");
                sb.append("• UNKNOWN (unassessed) attributes: ").append(unknown.size()).append("/18\n");
                if (lowest.isEmpty()) {
                    sb.append("• No numeric weaknesses recorded yet because attributes are currently UNKNOWN. Run practical assessments first.");
                } else {
                    for (CharacterAttribute a : lowest) {
                        sb.append("• ").append(a.getDisplayName()).append(": ").append(a.getCurrentScore()).append("/100\n");
                    }
                }
                yield sb.toString();
            }
            case "NEXT QUEST" -> {
                List<Mission> active = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.ACTIVE);
                List<Mission> avail = missionRepository.findByUserIdAndStatus(userId, Enums.MissionStatus.AVAILABLE);
                Mission next = !active.isEmpty() ? active.get(0) : (!avail.isEmpty() ? avail.get(0) : null);
                payload.put("nextMission", next);
                yield next != null
                        ? "RECOMMENDED NEXT QUEST: " + next.getTitle() + " [" + next.getCategory() + ", " + next.getXpReward() + " XP]\nObjective: " + next.getObjective()
                        : "Your mission board is empty. Run START DAY or ask the Game Master to generate tailored quests.";
            }
            case "RESET VIEW" -> {
                payload.put("resetView", true);
                yield "Dashboard display preferences reset cleanly. All MongoDB player records, XP transactions, and missions remain untouched.";
            }
            default -> "Unknown command.";
        };

        return new CommandExecutionResult(command, text, payload);
    }

    public record CommandExecutionResult(String command, String responseText, Map<String, Object> payload) {}
}
