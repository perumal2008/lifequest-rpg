package com.perumal.lifequest.service;

import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.PlayerProfile;
import com.perumal.lifequest.repository.CharacterAttributeRepository;
import com.perumal.lifequest.repository.PlayerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AttributeService {

    private final CharacterAttributeRepository attributeRepository;
    private final PlayerProfileRepository profileRepository;
    private final PlayerProfileService playerProfileService;
    private final AuditLogService auditLogService;

    public AttributeService(CharacterAttributeRepository attributeRepository,
                            PlayerProfileRepository profileRepository,
                            PlayerProfileService playerProfileService,
                            AuditLogService auditLogService) {
        this.attributeRepository = attributeRepository;
        this.profileRepository = profileRepository;
        this.playerProfileService = playerProfileService;
        this.auditLogService = auditLogService;
    }

    public List<CharacterAttribute> getAllForUser(String userId) {
        List<CharacterAttribute> existing = attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId);
        java.util.Set<Enums.AttributeKey> present = new java.util.HashSet<>();
        for (CharacterAttribute attr : existing) {
            present.add(attr.getAttributeKey());
        }
        java.util.List<CharacterAttribute> toCreate = new java.util.ArrayList<>();
        for (Enums.AttributeKey key : Enums.AttributeKey.values()) {
            if (!present.contains(key)) {
                CharacterAttribute attr = new CharacterAttribute();
                attr.setUserId(userId);
                attr.setAttributeKey(key);
                attr.setDisplayName(key.getDisplayName());
                attr.setCurrentScore(null);
                attr.setStatus(Enums.AttributeStatus.UNKNOWN);
                toCreate.add(attr);
            }
        }
        if (!toCreate.isEmpty()) {
            attributeRepository.saveAll(toCreate);
            return attributeRepository.findByUserIdOrderByAttributeKeyAsc(userId);
        }
        return existing;
    }

    public CharacterAttribute assessAttribute(String userId, Enums.AttributeKey key, RpgDtos.AttributeAssessmentRequest req) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));

        if (req.evidence().trim().length() < 8) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Concrete evidence is required to adjust an attribute");
        }

        Instant now = Instant.now();
        Integer previous = attr.getCurrentScore();

        CharacterAttribute.AttributeDelta delta = new CharacterAttribute.AttributeDelta();
        delta.setFromScore(previous);
        delta.setToScore(req.score());
        delta.setReason(req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Verified assessment update");
        delta.setEvidence(req.evidence().trim());
        delta.setMethod(req.assessmentMethod().trim());
        delta.setAssessedAt(now);

        attr.setPreviousScore(previous);
        attr.setCurrentScore(req.score());
        attr.setStatus(req.assessmentMethod().equalsIgnoreCase("ESTIMATED")
                ? Enums.AttributeStatus.ESTIMATED
                : Enums.AttributeStatus.VERIFIED);
        attr.getEvidence().add(req.evidence().trim());
        attr.setAssessmentDate(now);
        attr.setAssessmentMethod(req.assessmentMethod().trim());
        attr.getImprovementHistory().add(delta);
        attr.setPendingAiRecommendation(null);

        if (req.score() < 50) {
            attr.setCurrentWeakness("Needs structured practice & verified milestones");
        } else if (req.score() < 75) {
            attr.setCurrentWeakness("Intermediate baseline — deepen applied mastery");
        } else {
            attr.setCurrentWeakness("Maintain edge with hard practical challenges");
        }

        if (req.nextMilestone() != null && !req.nextMilestone().isBlank()) {
            attr.setNextMilestone(req.nextMilestone().trim());
        } else {
            attr.setNextMilestone("Reach " + Math.min(100, req.score() + 10) + "/100 with verified project or exam evidence");
        }

        CharacterAttribute saved = attributeRepository.save(attr);

        PlayerProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            playerProfileService.refreshHonestAssessmentSummary(userId, profile);
            profileRepository.save(profile);
        }

        auditLogService.record(userId, "ATTRIBUTE_UPDATED", "attributes", saved.getId(),
                key.name() + " updated from " + previous + " to " + req.score() + " via " + req.assessmentMethod());
        return saved;
    }

    public CharacterAttribute proposeAiRecommendation(String userId, Enums.AttributeKey key,
                                                      int recommendedScore, String reason, String requiredEvidence) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));

        CharacterAttribute.PendingAiRecommendation rec = new CharacterAttribute.PendingAiRecommendation();
        rec.setRecommendedScore(Math.max(0, Math.min(100, recommendedScore)));
        rec.setReason(reason);
        rec.setRequiredEvidence(requiredEvidence);
        rec.setProposedAt(Instant.now());
        attr.setPendingAiRecommendation(rec);
        return attributeRepository.save(attr);
    }

    public CharacterAttribute approveAiRecommendation(String userId, Enums.AttributeKey key, RpgDtos.ApproveAiAttributeRequest req) {
        CharacterAttribute attr = attributeRepository.findByUserIdAndAttributeKey(userId, key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));

        if (attr.getPendingAiRecommendation() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "No pending AI recommendation exists for this attribute");
        }

        int recommended = attr.getPendingAiRecommendation().getRecommendedScore();
        RpgDtos.AttributeAssessmentRequest assessment = new RpgDtos.AttributeAssessmentRequest(
                recommended,
                "AI_RECOMMENDED_APPROVED",
                req.evidence(),
                attr.getPendingAiRecommendation().getReason(),
                null
        );
        return assessAttribute(userId, key, assessment);
    }
}
