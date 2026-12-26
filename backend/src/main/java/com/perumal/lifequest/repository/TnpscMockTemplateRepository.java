package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscMockTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscMockTemplateRepository extends MongoRepository<TnpscMockTemplate, String> {
    List<TnpscMockTemplate> findByExamGroup(String examGroup);
    Optional<TnpscMockTemplate> findByTemplateCode(String templateCode);
}
