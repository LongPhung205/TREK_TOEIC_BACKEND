package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TestQuestionRepository extends JpaRepository<TestQuestion, Long> {

    List<TestQuestion> findByTestIdOrderByDisplayOrderAsc(Long testId);

    void deleteByTestId(Long testId);

    void deleteByTestIdAndQuestionId(Long testId, Long questionId);

    boolean existsByTestIdAndQuestionId(Long testId, Long questionId);

    Optional<TestQuestion> findByTestIdAndQuestionId(Long testId, Long questionId);

    Optional<TestQuestion> findFirstByTestIdOrderByDisplayOrderDesc(Long testId);

    long countByTestId(Long testId);
}
