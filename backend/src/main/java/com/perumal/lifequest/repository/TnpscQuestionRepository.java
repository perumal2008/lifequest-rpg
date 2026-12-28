package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscQuestion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscQuestionRepository extends MongoRepository<TnpscQuestion, String> {
    List<TnpscQuestion> findByQuestionIdInAndLanguage(List<String> questionIds, String language);
    List<TnpscQuestion> findByQuestionIdIn(List<String> questionIds);
    Optional<TnpscQuestion> findByQuestionIdAndLanguage(String questionId, String language);
    List<TnpscQuestion> findByExamGroupAndLanguage(String examGroup, String language);
    List<TnpscQuestion> findByExamGroupAndTopicAndLanguage(String examGroup, String topic, String language);
    List<TnpscQuestion> findByExamGroupAndQuestionOriginAndLanguage(String examGroup, String questionOrigin, String language);
    List<TnpscQuestion> findByQuestionOriginAndLanguage(String questionOrigin, String language);
    Optional<TnpscQuestion> findFirstByContentFingerprintAndLanguage(String contentFingerprint, String language);
    long countByExamGroupAndLanguage(String examGroup, String language);
    long countByExamGroupAndQuestionOriginAndLanguage(String examGroup, String questionOrigin, String language);
    void deleteByQuestionIdStartingWith(String prefix);
}
