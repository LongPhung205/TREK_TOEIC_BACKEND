package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionPassageRepository extends JpaRepository<QuestionPassage, Long> {

    Optional<QuestionPassage> findByPassageCode(String passageCode);

    boolean existsByPassageCode(String passageCode);

    Optional<QuestionPassage> findFirstByAudioUrl(String audioUrl);

    List<QuestionPassage> findByPartNumberAndIsDeletedFalse(Short partNumber);
}
