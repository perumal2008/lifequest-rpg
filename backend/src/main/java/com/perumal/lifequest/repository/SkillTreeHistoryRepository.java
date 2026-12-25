package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.SkillTreeHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SkillTreeHistoryRepository extends MongoRepository<SkillTreeHistory, String> {
    List<SkillTreeHistory> findByUserIdOrderByRecordedAtDesc(String userId);
}
