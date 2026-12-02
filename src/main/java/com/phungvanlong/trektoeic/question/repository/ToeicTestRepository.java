package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ToeicTestRepository extends JpaRepository<ToeicTest, Long>, JpaSpecificationExecutor<ToeicTest> {

    Optional<ToeicTest> findByTestCode(String testCode);

    Optional<ToeicTest> findByTestCodeAndIsDeletedFalse(String testCode);

    boolean existsByTestCode(String testCode);

    boolean existsByTestCodeAndIsDeletedFalse(String testCode);

    Page<ToeicTest> findByIsDeletedFalse(Pageable pageable);

    List<ToeicTest> findBySeriesOrderByTestNumberAsc(String series);

    List<ToeicTest> findByTestSeriesIdAndIsDeletedFalse(Long seriesId);

    List<ToeicTest> findByTestSeriesIdOrderByTestNumberAsc(Long seriesId);

    List<ToeicTest> findByStatusAndIsDeletedFalse(TestStatus status);

    List<ToeicTest> findByStatusAndTestTypeAndIsDeletedFalseOrderByIdAsc(TestStatus status, TestType testType);
}
