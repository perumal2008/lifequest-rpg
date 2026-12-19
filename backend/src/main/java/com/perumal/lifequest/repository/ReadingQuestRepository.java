package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.ReadingQuest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReadingQuestRepository extends MongoRepository<ReadingQuest, String> {
    List<ReadingQuest> findByUserIdOrderByCreatedAtAsc(String userId);
    Optional<ReadingQuest> findByIdAndUserId(String id, String userId);
    Optional<ReadingQuest> findByUserIdAndQuestCode(String userId, String questCode);
}
