package com.phungvanlong.trektoeic.exam.repository;

import com.phungvanlong.trektoeic.exam.entity.ToeicScoreTable;
import com.phungvanlong.trektoeic.exam.enums.ScoreSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ToeicScoreTableRepository extends JpaRepository<ToeicScoreTable, Long> {

    Optional<ToeicScoreTable> findBySectionAndCorrectCount(ScoreSection section, Integer correctCount);
}
