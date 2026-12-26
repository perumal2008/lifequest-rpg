package com.perumal.lifequest.repository;

import com.perumal.lifequest.model.TnpscExamPaper;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TnpscExamPaperRepository extends MongoRepository<TnpscExamPaper, String> {
    List<TnpscExamPaper> findByExamGroupOrderByYearDesc(String examGroup);
    List<TnpscExamPaper> findAllByOrderByExamGroupAscYearDesc();
    Optional<TnpscExamPaper> findByPaperCode(String paperCode);
}
