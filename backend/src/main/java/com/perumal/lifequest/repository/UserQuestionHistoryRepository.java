package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.UserQuestionHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserQuestionHistoryRepository extends MongoRepository<UserQuestionHistory, String> {
    List<UserQuestionHistory> findByUserIdOrderByLastServedAtDesc(String userId);
    Optional<UserQuestionHistory> findByUserIdAndQuestionId(String userId, String questionId);
}
