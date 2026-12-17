package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.XpTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface XpTransactionRepository extends MongoRepository<XpTransaction, String> {
    Page<XpTransaction> findByUserIdOrderByCompletionTimestampDesc(String userId, Pageable pageable);
    List<XpTransaction> findByUserIdOrderByCompletionTimestampDesc(String userId);
    List<XpTransaction> findByUserIdAndCompletionTimestampBetween(String userId, Instant start, Instant end);
    Optional<XpTransaction> findByUserIdAndClientSyncId(String userId, String clientSyncId);
}
