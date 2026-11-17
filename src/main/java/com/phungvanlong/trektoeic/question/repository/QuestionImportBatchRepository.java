package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionImportBatchRepository extends JpaRepository<QuestionImportBatch, Long> {

    Optional<QuestionImportBatch> findByBatchCode(String batchCode);

    List<QuestionImportBatch> findAllByOrderByImportedAtDesc();
}
