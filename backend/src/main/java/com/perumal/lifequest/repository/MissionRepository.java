package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MissionRepository extends MongoRepository<Mission, String> {
    Page<Mission> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    Page<Mission> findByUserIdAndCategoryOrderByCreatedAtDesc(String userId, Enums.MissionCategory category, Pageable pageable);
    Page<Mission> findByUserIdAndStatusOrderByCreatedAtDesc(String userId, Enums.MissionStatus status, Pageable pageable);
    Page<Mission> findByUserIdAndCategoryAndStatusOrderByCreatedAtDesc(String userId, Enums.MissionCategory category, Enums.MissionStatus status, Pageable pageable);
    List<Mission> findByUserId(String userId);
    List<Mission> findByUserIdAndStatus(String userId, Enums.MissionStatus status);
    List<Mission> findByUserIdAndCycleDateKey(String userId, String cycleDateKey);
    List<Mission> findByUserIdAndSkillCode(String userId, String skillCode);
    Optional<Mission> findByIdAndUserId(String id, String userId);
    long countByUserIdAndStatus(String userId, Enums.MissionStatus status);
}
