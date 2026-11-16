package com.phungvanlong.trektoeic.exam.repository;

import com.phungvanlong.trektoeic.exam.entity.ToeicTest;
import com.phungvanlong.trektoeic.exam.enums.TestStatus;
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

    boolean existsByTestCode(String testCode);

    Page<ToeicTest> findByIsDeletedFalse(Pageable pageable);

    List<ToeicTest> findBySeriesOrderByTestNumberAsc(String series);

    List<ToeicTest> findByStatusAndIsDeletedFalse(TestStatus status);
}
