package com.phungvanlong.trektoeic.exam.repository;

import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, Long> {

    List<ExamAnswer> findByAttemptId(Long attemptId);

    Optional<ExamAnswer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

    void deleteByAttemptId(Long attemptId);
}
