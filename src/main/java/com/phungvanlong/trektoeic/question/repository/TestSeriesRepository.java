package com.phungvanlong.trektoeic.question.repository;

import com.phungvanlong.trektoeic.question.entity.TestSeries;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TestSeriesRepository extends JpaRepository<TestSeries, Long> {

    Optional<TestSeries> findBySeriesNameIgnoreCaseAndIsDeletedFalse(String seriesName);

    Optional<TestSeries> findBySeriesCodeIgnoreCaseAndIsDeletedFalse(String seriesCode);

    List<TestSeries> findAllByIsDeletedFalseOrderBySeriesNameAsc();

    List<TestSeries> findAllByIsDeletedFalseOrderByTargetYearDescSeriesNameAsc();
}
