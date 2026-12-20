package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.PersonalSchedule;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PersonalScheduleRepository extends MongoRepository<PersonalSchedule, String> {
    Optional<PersonalSchedule> findByUserId(String userId);
}
