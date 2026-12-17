package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.AiMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AiMessageRepository extends MongoRepository<AiMessage, String> {
    List<AiMessage> findByConversationIdAndUserIdOrderByCreatedAtAsc(String conversationId, String userId);
    void deleteByConversationIdAndUserId(String conversationId, String userId);
    List<AiMessage> findByUserIdOrderByCreatedAtDesc(String userId);
}
