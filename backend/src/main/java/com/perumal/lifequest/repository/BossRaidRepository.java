package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.BossRaid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BossRaidRepository extends MongoRepository<BossRaid, String> {
    Optional<BossRaid> findByIdAndUserId(String id, String userId);
    List<BossRaid> findByUserIdAndCycleKeyOrderByCategoryAsc(String userId, String cycleKey);
    List<BossRaid> findByUserIdAndStatusOrderByUpdatedAtDesc(String userId, String status);
    Page<BossRaid> findByUserIdAndStatusOrderByDefeatedAtDesc(String userId, String status, Pageable pageable);
    long countByUserIdAndStatus(String userId, String status);
}
