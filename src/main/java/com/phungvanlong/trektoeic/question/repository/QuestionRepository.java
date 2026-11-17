package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.Question;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    Optional<Question> findByQuestionCode(String questionCode);

    boolean existsByQuestionCode(String questionCode);

    boolean existsByQuestionCodeAndIsDeletedFalse(String questionCode);

    Optional<Question> findByIdAndIsDeletedFalse(Long id);

    Page<Question> findByIsDeletedFalse(Pageable pageable);

    List<Question> findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(Long passageId);

    List<Question> findByPartNumberAndIsDeletedFalse(Short partNumber);

    long countByPartNumberAndIsDeletedFalse(Short partNumber);

    long countByIsDeletedFalse();
}
