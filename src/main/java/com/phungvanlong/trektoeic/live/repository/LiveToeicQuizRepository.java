package com.phungvanlong.trektoeic.live.repository;

import com.phungvanlong.trektoeic.live.entity.LiveToeicQuiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LiveToeicQuizRepository extends JpaRepository<LiveToeicQuiz, Long> {

    List<LiveToeicQuiz> findByRoomIdOrderByCreatedAtDesc(Long roomId);

    Optional<LiveToeicQuiz> findFirstByRoomIdAndQuizStatusOrderByCreatedAtDesc(Long roomId, String quizStatus);
}

