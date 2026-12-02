package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @Query("""
            select distinct q from TestQuestion tq
            join tq.test t
            join tq.question q
            where t.status = :status and t.isDeleted = false and q.isDeleted = false
              and q.partNumber = :partNumber
              and ((q.questionType = :questionType) or (q.questionType is null and :questionType is null))
              and ((q.topicTag = :topicTag) or (q.topicTag is null and :topicTag is null))
            order by q.id
            """)
    List<Question> findPublishedPracticeQuestions(@Param("status") TestStatus status,
                                                  @Param("partNumber") Short partNumber,
                                                  @Param("questionType") String questionType,
                                                  @Param("topicTag") String topicTag);

    @Query("""
            select distinct q from TestQuestion tq
            join tq.test t
            join tq.question q
            where t.status = :status and t.isDeleted = false and q.isDeleted = false
            order by q.id
            """)
    List<Question> findAllPublishedLibraryQuestions(@Param("status") TestStatus status);
}
