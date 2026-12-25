package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.SkillTree;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SkillTreeRepository extends MongoRepository<SkillTree, String> {
    List<SkillTree> findByUserIdAndArchivedOrderByUpdatedAtDesc(String userId, boolean archived);
    List<SkillTree> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<SkillTree> findByIdAndUserId(String id, String userId);
}
