package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestQuestionRepository extends JpaRepository<TestQuestion, Long> {

    List<TestQuestion> findByTestIdOrderByDisplayOrderAsc(Long testId);

    void deleteByTestId(Long testId);

    long countByTestId(Long testId);
}
