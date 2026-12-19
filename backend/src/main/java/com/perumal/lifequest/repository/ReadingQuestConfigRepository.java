package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.ReadingQuestConfig;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReadingQuestConfigRepository extends MongoRepository<ReadingQuestConfig, String> {
}
