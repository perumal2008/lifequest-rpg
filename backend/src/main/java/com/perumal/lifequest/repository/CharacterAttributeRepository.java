package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CharacterAttributeRepository extends MongoRepository<CharacterAttribute, String> {
    List<CharacterAttribute> findByUserIdOrderByAttributeKeyAsc(String userId);

    @Query(value = "{ 'userId': ?0, 'deleted': { $ne: true } }", sort = "{ 'attributeKey': 1 }")
    List<CharacterAttribute> findActiveByUserId(String userId);

    List<CharacterAttribute> findByUserIdAndDeletedTrueOrderByAttributeKeyAsc(String userId);
    Optional<CharacterAttribute> findByUserIdAndAttributeKey(String userId, Enums.AttributeKey key);
}
