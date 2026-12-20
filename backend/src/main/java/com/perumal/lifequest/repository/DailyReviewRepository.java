package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.DailyReview;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DailyReviewRepository extends MongoRepository<DailyReview, String> {
    Optional<DailyReview> findByUserIdAndReviewDate(String userId, String reviewDate);
    List<DailyReview> findByUserIdAndReviewDateBetweenOrderByReviewDateDesc(String userId, String startDate, String endDate);
    List<DailyReview> findByUserIdOrderByReviewDateDesc(String userId);
}
