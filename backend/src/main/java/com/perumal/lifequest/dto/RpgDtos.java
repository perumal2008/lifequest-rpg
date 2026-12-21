package com.perumal.lifequest.dto;

import com.perumal.lifequest.model.Enums;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class RpgDtos {
    private RpgDtos() {}

    public record HistoricalClaimInput(
            @NotBlank String title,
            String category,
            String description,
            String evidence
    ) {}

    public record ProfileUpdateRequest(
            @Size(min = 2, max = 60) String playerName,
            String avatarUrl,
            String education,
            String institution,
            String degreeSpecialization,
            String currentSemester,
            List<String> academicGoals,
            List<String> careerGoals,
            List<String> technicalInterests,
            List<String> learningGoals,
            List<String> fitnessGoals,
            String preferredStudyHours,
            @Min(10) @Max(720) Integer availableDailyMinutes,
            Enums.MissionDifficulty preferredMissionDifficulty,
            Enums.PlayerClass primaryClass,
            List<String> secondarySpecializations,
            String careerSpecialization,
            List<HistoricalClaimInput> reportedAchievements
    ) {}

    public record ConfirmClaimRequest(
            @NotBlank(message = "Verifiable evidence is required to confirm a historical achievement")
            @Size(min = 8, message = "Please describe concrete evidence (min 8 characters)")
            String evidence
    ) {}

    public record AttributeAssessmentRequest(
            @NotNull(message = "Score is required")
            @Min(0) @Max(100) Integer score,

            @NotBlank(message = "Assessment method is required")
            String assessmentMethod,

            @NotBlank(message = "Evidence is required before changing an attribute score")
            @Size(min = 8, message = "Evidence must be at least 8 characters")
            String evidence,

            String reason,
            String nextMilestone
    ) {}

    public record ApproveAiAttributeRequest(
            @NotBlank(message = "Evidence is required to approve an AI attribute recommendation")
            @Size(min = 8, message = "Evidence must be at least 8 characters")
            String evidence
    ) {}

    public record CreateMissionRequest(
            @NotBlank(message = "Mission title is required")
            @Size(min = 3, max = 120) String title,

            @NotNull(message = "Category is required")
            Enums.MissionCategory category,

            @NotBlank(message = "Description is required")
            String description,

            @NotNull(message = "Difficulty is required")
            Enums.MissionDifficulty difficulty,

            @NotBlank(message = "Objective is required")
            String objective,

            List<String> requiredTasks,
            @Min(5) @Max(600) Integer expectedDurationMinutes,

            @NotNull(message = "Activity category is required")
            Enums.ActivityCategory activityCategory,

            Enums.AttributeKey targetAttribute,

            @NotBlank(message = "Completion criteria is required")
            String completionCriteria,

            @NotBlank(message = "Evidence requirements are required")
            String evidenceRequirements,

            Instant dueDate,
            Long requestedXpReward
    ) {}

    public record CompleteMissionRequest(
            @NotBlank(message = "Real completion evidence is required")
            @Size(min = 10, message = "Please provide meaningful completion evidence (at least 10 characters)")
            String evidence,

            @NotBlank(message = "Learning outcome or concrete deliverable summary is required")
            @Size(min = 5, message = "Please summarize what you produced or learned (at least 5 characters)")
            String learningOutcome,

            @Min(1) @Max(600) Integer durationMinutesSpent,
            String clientSyncId
    ) {}

    public record PostponeMissionRequest(
            Instant newDueDate,
            String reason
    ) {}

    public record QuestPreferencesRequest(
            List<Enums.SkillTreeCategory> selectedSkillTrees
    ) {}

    public record UnlockSkillRequest(
            List<String> completedMilestones,

            @NotBlank(message = "Practical challenge submission is required")
            @Size(min = 10, message = "Practical challenge evidence must be at least 10 characters")
            String challengeSubmission,

            @NotBlank(message = "Assessment answer is required")
            @Size(min = 10, message = "Assessment answer must be at least 10 characters")
            String assessmentAnswer,

            @NotBlank(message = "Completion evidence link or summary is required")
            @Size(min = 8)
            String completionEvidence
    ) {}

    public record FitnessReadinessRequest(
            @NotBlank(message = "Fitness experience level is required")
            String fitnessExperience,

            @NotBlank(message = "Current ability summary is required")
            String currentAbility,

            List<String> availableEquipment,
            @Min(1) @Max(7) Integer availableTrainingDaysPerWeek,
            @Min(10) @Max(120) Integer trainingDurationMinutes,
            List<String> fitnessGoals,
            String physicalLimitations
    ) {}

    public record GenerateWorkoutRequest(
            Enums.WorkoutFocus focusCategory,
            String physicalLevel
    ) {}

    public record CompleteWorkoutRequest(
            @NotBlank(message = "Workout completion notes/evidence are required")
            @Size(min = 8, message = "Please log sets/reps completed or session notes (min 8 characters)")
            String completionEvidence,
            String clientSyncId
    ) {}

    public record TrainingSelectionRequest(
            @NotBlank(message = "Select a workout sector")
            String sector,
            String difficultyTier
    ) {}

    public record DayEndRequest(
            @Min(1) @Max(10) Integer productivityRating,
            String summaryNotes
    ) {}

    public record AiChatRequest(
            String conversationId,
            @NotBlank(message = "Message or command is required")
            String message,
            Enums.AiLearningMode learningMode,
            boolean regenerate,
            boolean hintsOnly
    ) {}

    public record AiGenerateMissionsRequest(
            Enums.AiLearningMode learningMode,
            String focusTopic,
            @Min(1) @Max(5) Integer count,
            boolean saveToBoard
    ) {}

    public record AiChallengeRequest(
            @NotNull Enums.AiLearningMode learningMode,
            String topic,
            Enums.MissionDifficulty difficulty,
            boolean hintsOnly
    ) {}

    public record AiEvaluateRequest(
            @NotNull Enums.AiLearningMode learningMode,
            @NotBlank String promptOrProblem,
            @NotBlank @Size(min = 5) String userSubmission,
            boolean hintsOnly
    ) {}
}
