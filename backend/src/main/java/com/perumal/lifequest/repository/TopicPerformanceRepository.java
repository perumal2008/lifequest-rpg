package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TopicPerformance;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TopicPerformanceRepository extends MongoRepository<TopicPerformance, String> {
    List<TopicPerformance> findByUserIdOrderByWeaknessScoreDesc(String userId);
    Optional<TopicPerformance> findByUserIdAndExamGroupAndSubjectAndTopic(String userId, String examGroup, String subject, String topic);
}
