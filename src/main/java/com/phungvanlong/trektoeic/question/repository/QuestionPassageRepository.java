package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionPassageRepository extends JpaRepository<QuestionPassage, Long>, JpaSpecificationExecutor<QuestionPassage> {

    Optional<QuestionPassage> findByPassageCode(String passageCode);

    boolean existsByPassageCode(String passageCode);

    boolean existsByPassageCodeAndIsDeletedFalse(String passageCode);

    Optional<QuestionPassage> findByIdAndIsDeletedFalse(Long id);

    Optional<QuestionPassage> findFirstByAudioUrl(String audioUrl);

    List<QuestionPassage> findByPartNumberAndIsDeletedFalse(Short partNumber);
}
