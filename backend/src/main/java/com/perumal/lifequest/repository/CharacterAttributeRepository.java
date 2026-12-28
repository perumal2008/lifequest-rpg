package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CharacterAttributeRepository extends MongoRepository<CharacterAttribute, String> {
    List<CharacterAttribute> findByUserIdOrderByAttributeKeyAsc(String userId);
    List<CharacterAttribute> findByUserIdAndDeletedFalseOrderByAttributeKeyAsc(String userId);
    List<CharacterAttribute> findByUserIdAndDeletedTrueOrderByAttributeKeyAsc(String userId);
    Optional<CharacterAttribute> findByUserIdAndAttributeKey(String userId, Enums.AttributeKey key);
}
