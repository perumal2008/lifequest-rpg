package com.perumal.lifequest.service;

import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.model.TopicPerformance;
import com.perumal.lifequest.model.UserQuestionHistory;
import com.perumal.lifequest.repository.TnpscQuestionRepository;
import com.perumal.lifequest.repository.TopicPerformanceRepository;
import com.perumal.lifequest.repository.UserQuestionHistoryRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class TnpscQuestionSelectionService {

    private static final Set<String> STOPWORDS = Set.of(
            "who", "what", "which", "where", "when", "why", "how", "the", "a", "an", "of", "in",
            "on", "at", "to", "for", "with", "by", "from", "is", "are", "was", "were", "be", "been",
            "did", "do", "does", "has", "have", "had", "that", "this", "these", "those", "among",
            "following", "correct", "statement", "statements", "identify", "select", "choose", "about"
    );

    private static final Map<String, String> SYNONYMS = Map.ofEntries(
            Map.entry("founded", "found"),
            Map.entry("founder", "found"),
            Map.entry("established", "found"),
            Map.entry("establish", "found"),
            Map.entry("started", "found"),
            Map.entry("mauryan", "maurya"),
            Map.entry("dynasty", "empire"),
            Map.entry("kingdom", "empire"),
            Map.entry("abolishes", "abolish"),
            Map.entry("abolished", "abolish"),
            Map.entry("compiled", "author"),
            Map.entry("authored", "author"),
            Map.entry("wrote", "author"),
            Map.entry("written", "author"),
            Map.entry("harappan", "harappa"),
            Map.entry("indus", "harappa")
    );

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");

    public record SelectionResult(
            List<TnpscQuestion> questions,
            int requestedCount,
            int shortageCount,
            String shortageMessage
    ) {}

    private final TnpscQuestionRepository questionRepository;
    private final UserQuestionHistoryRepository historyRepository;
    private final TopicPerformanceRepository topicPerformanceRepository;

    public TnpscQuestionSelectionService(TnpscQuestionRepository questionRepository,
                                         UserQuestionHistoryRepository historyRepository,
                                         TopicPerformanceRepository topicPerformanceRepository) {
        this.questionRepository = questionRepository;
        this.historyRepository = historyRepository;
        this.topicPerformanceRepository = topicPerformanceRepository;
    }

    public SelectionResult selectQuestions(String userId,
                                           String examGroup,
                                           String language,
                                           String subject,
                                           String unit,
                                           String topic,
                                           String subtopic,
                                           String difficulty,
                                           Set<String> allowedOrigins,
                                           int requestedCount,
                                           boolean excludeSeen) {
        String normGroup = (examGroup != null && !examGroup.isBlank()) ? examGroup.trim().toUpperCase() : "GROUP_4";
        String normLang = "TA".equalsIgnoreCase(language) ? "TA" : "EN";

        List<TnpscQuestion> pool = questionRepository.findByExamGroupAndLanguage(normGroup, normLang);
        if (pool.isEmpty() && !"EN".equals(normLang)) {
            pool = questionRepository.findByExamGroupAndLanguage(normGroup, "EN");
        }

        // Filter strictly by origin, verification, and requested syllabus scope
        List<TnpscQuestion> filtered = pool.stream()
                .filter(q -> allowedOrigins == null || allowedOrigins.isEmpty() || allowedOrigins.contains(q.getQuestionOrigin()))
                .filter(q -> q.getOptions() != null && q.getOptions().size() == 4)
                .filter(q -> q.getCorrectAnswerIndex() >= 0 && q.getCorrectAnswerIndex() <= 3)
                .filter(q -> subject == null || subject.isBlank() || subject.equalsIgnoreCase(q.getSubject()))
                .filter(q -> unit == null || unit.isBlank() || unit.equalsIgnoreCase(q.getUnit()))
                .filter(q -> topic == null || topic.isBlank() || (q.getTopic() != null && q.getTopic().toLowerCase().contains(topic.trim().toLowerCase())))
                .filter(q -> subtopic == null || subtopic.isBlank() || (q.getSubtopic() != null && q.getSubtopic().toLowerCase().contains(subtopic.trim().toLowerCase())))
                .filter(q -> difficulty == null || difficulty.isBlank() || "ALL".equalsIgnoreCase(difficulty) || difficulty.equalsIgnoreCase(q.getDifficulty()))
                .toList();

        List<UserQuestionHistory> userHistory = userId != null
                ? historyRepository.findByUserIdOrderByLastServedAtDesc(userId)
                : List.of();
        Set<String> seenIds = userHistory.stream().map(UserQuestionHistory::getQuestionId).collect(Collectors.toSet());
        Set<String> seenFingerprints = userHistory.stream()
                .map(UserQuestionHistory::getContentFingerprint)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> recentSignatures = userHistory.stream()
                .limit(50)
                .map(UserQuestionHistory::getSemanticSignature)
                .filter(Objects::nonNull)
                .toList();

        Map<String, Double> topicWeakness = new HashMap<>();
        if (userId != null) {
            for (TopicPerformance tp : topicPerformanceRepository.findByUserIdOrderByWeaknessScoreDesc(userId)) {
                if (tp.getTopic() != null) {
                    topicWeakness.put(tp.getTopic().toLowerCase(), tp.getWeaknessScore());
                }
            }
        }

        // Prioritize unseen questions, weak topics, and diverse objectives
        List<TnpscQuestion> candidates = new ArrayList<>(filtered);
        candidates.sort((a, b) -> {
            boolean aSeen = seenIds.contains(a.getQuestionId());
            boolean bSeen = seenIds.contains(b.getQuestionId());
            if (aSeen != bSeen) return aSeen ? 1 : -1;

            double aWeak = topicWeakness.getOrDefault(a.getTopic() != null ? a.getTopic().toLowerCase() : "", 0.0);
            double bWeak = topicWeakness.getOrDefault(b.getTopic() != null ? b.getTopic().toLowerCase() : "", 0.0);
            return Double.compare(bWeak, aWeak);
        });

        List<TnpscQuestion> selected = new ArrayList<>();
        Set<String> selectedFingerprints = new HashSet<>();
        Set<String> coveredObjectives = new HashSet<>();

        for (TnpscQuestion candidate : candidates) {
            if (selected.size() >= requestedCount) break;
            if (excludeSeen && seenIds.contains(candidate.getQuestionId())) continue;

            String fp = ensureFingerprint(candidate);
            if (excludeSeen && seenFingerprints.contains(fp)) continue;
            if (selectedFingerprints.contains(fp)) continue;

            if (isNearDuplicateOfAny(candidate, selected)) continue;
            if (excludeSeen && isSignatureSimilarToAny(ensureSemanticSignature(candidate), recentSignatures)) continue;

            // Prefer spreading across different learning objectives first
            String objKey = candidate.getLearningObjective() != null ? candidate.getLearningObjective().toLowerCase() : "";
            if (!objKey.isEmpty() && coveredObjectives.contains(objKey) && candidates.size() > requestedCount) {
                continue;
            }

            selected.add(candidate);
            selectedFingerprints.add(fp);
            if (!objKey.isEmpty()) coveredObjectives.add(objKey);
        }

        // Second pass if objective-diversity skip left room and unseen distinct questions still exist
        if (selected.size() < requestedCount) {
            for (TnpscQuestion candidate : candidates) {
                if (selected.size() >= requestedCount) break;
                if (selected.stream().anyMatch(s -> s.getQuestionId().equals(candidate.getQuestionId()))) continue;
                if (excludeSeen && seenIds.contains(candidate.getQuestionId())) continue;
                String fp = ensureFingerprint(candidate);
                if (selectedFingerprints.contains(fp)) continue;
                if (isNearDuplicateOfAny(candidate, selected)) continue;
                selected.add(candidate);
                selectedFingerprints.add(fp);
            }
        }

        int shortage = Math.max(0, requestedCount - selected.size());
        String msg = shortage > 0
                ? "Insufficient distinct unseen questions for this filter (" + selected.size() + "/" + requestedCount + " available). Try broadening the topic, switching to AI Topic Quiz, or importing more verified questions."
                : null;
        return new SelectionResult(selected, requestedCount, shortage, msg);
    }

    public boolean isNearDuplicateOfAny(TnpscQuestion candidate, List<TnpscQuestion> existing) {
        String cFp = ensureFingerprint(candidate);
        String cSig = ensureSemanticSignature(candidate);
        Set<String> cTokens = canonicalTokenSet(candidate.getQuestionText());
        String cNum = numericalSignature(candidate.getQuestionText());

        for (TnpscQuestion other : existing) {
            if (cFp.equals(ensureFingerprint(other))) return true;
            String oSig = ensureSemanticSignature(other);
            if (cSig.equals(oSig)) return true;

            Set<String> oTokens = canonicalTokenSet(other.getQuestionText());
            double jaccard = jaccardSimilarity(cTokens, oTokens);
            if (jaccard >= 0.55) return true;

            if (!cNum.isEmpty() && cNum.equals(numericalSignature(other.getQuestionText())) && jaccard >= 0.35) {
                return true;
            }
        }
        return false;
    }

    public boolean isSignatureSimilarToAny(String sig, List<String> otherSigs) {
        if (sig == null || sig.isBlank() || otherSigs == null) return false;
        Set<String> cTokens = new HashSet<>(Arrays.asList(sig.split("\\|")));
        for (String os : otherSigs) {
            if (sig.equals(os)) return true;
            Set<String> oTokens = new HashSet<>(Arrays.asList(os.split("\\|")));
            if (jaccardSimilarity(cTokens, oTokens) >= 0.65) return true;
        }
        return false;
    }

    public String ensureFingerprint(TnpscQuestion q) {
        if (q.getContentFingerprint() != null && !q.getContentFingerprint().isBlank()) {
            return q.getContentFingerprint();
        }
        String fp = computeFingerprint(q.getQuestionText());
        q.setContentFingerprint(fp);
        return fp;
    }

    public String ensureSemanticSignature(TnpscQuestion q) {
        if (q.getSemanticSignature() != null && !q.getSemanticSignature().isBlank()) {
            return q.getSemanticSignature();
        }
        String sig = computeSemanticSignature(q.getQuestionText());
        q.setSemanticSignature(sig);
        return sig;
    }

    public String computeFingerprint(String rawText) {
        String normalized = normalizeQuestionText(rawText);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(normalized.hashCode());
        }
    }

    public String computeSemanticSignature(String rawText) {
        List<String> sorted = new ArrayList<>(canonicalTokenSet(rawText));
        Collections.sort(sorted);
        return String.join("|", sorted);
    }

    public Set<String> canonicalTokenSet(String rawText) {
        String norm = normalizeQuestionText(rawText);
        Set<String> tokens = new HashSet<>();
        for (String w : norm.split("\\s+")) {
            if (w.isBlank() || STOPWORDS.contains(w)) continue;
            tokens.add(SYNONYMS.getOrDefault(w, w));
        }
        return tokens;
    }

    private String numericalSignature(String rawText) {
        if (rawText == null) return "";
        Matcher m = NUMBER_PATTERN.matcher(rawText);
        List<String> nums = new ArrayList<>();
        while (m.find()) nums.add(m.group());
        Collections.sort(nums);
        return String.join(",", nums);
    }

    private double jaccardSimilarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        long intersection = a.stream().filter(b::contains).count();
        long union = a.size() + b.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }

    public String normalizeQuestionText(String rawText) {
        if (rawText == null) return "";
        return rawText
                .replaceAll("^\\[Q\\d+\\]\\s*", "")
                .replaceAll("^\\[வினா\\s*\\d+\\]\\s*", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
