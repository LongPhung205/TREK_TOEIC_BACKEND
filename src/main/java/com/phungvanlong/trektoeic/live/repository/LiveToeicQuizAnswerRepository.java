package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.LiveToeicQuizAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LiveToeicQuizAnswerRepository extends JpaRepository<LiveToeicQuizAnswer, Long> {

    List<LiveToeicQuizAnswer> findByQuizId(Long quizId);

    Optional<LiveToeicQuizAnswer> findByQuizIdAndStudentId(Long quizId, Long studentId);

    boolean existsByQuizIdAndStudentId(Long quizId, Long studentId);

    long countByQuizId(Long quizId);

    long countByQuizIdAndChosenOption(Long quizId, String chosenOption);
}

