package com.phungvanlong.trektoeic.exam.repository;

import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, Long> {

    List<ExamAnswer> findByAttemptId(Long attemptId);

    @Query("""
            SELECT answer.question.partNumber,
                   COUNT(answer),
                   SUM(CASE WHEN answer.isCorrect = true THEN 1 ELSE 0 END),
                   SUM(CASE WHEN answer.selectedOption IS NULL THEN 1 ELSE 0 END)
            FROM ExamAnswer answer
            JOIN answer.attempt attempt
            WHERE attempt.account.id = :studentId AND attempt.status = :status
            GROUP BY answer.question.partNumber
            """)
    List<Object[]> aggregatePartStatsByStudentAndAttemptStatus(
            @Param("studentId") Long studentId,
            @Param("status") AttemptStatus status);

    @Query("SELECT answer FROM ExamAnswer answer JOIN FETCH answer.question " +
            "JOIN answer.attempt attempt WHERE attempt.account.id = :studentId " +
            "AND attempt.status = :status AND attempt.mode = :mode")
    List<ExamAnswer> findByStudentIdAndAttemptStatusAndMode(
            @Param("studentId") Long studentId,
            @Param("status") AttemptStatus status,
            @Param("mode") AttemptMode mode);

    Optional<ExamAnswer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

    void deleteByAttemptId(Long attemptId);
}
