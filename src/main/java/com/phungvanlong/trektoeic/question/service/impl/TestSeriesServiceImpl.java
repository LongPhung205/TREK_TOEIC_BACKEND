package com.phungvanlong.trektoeic.question.service.impl;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.TestSeriesRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.TestSeriesService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TestSeriesServiceImpl implements TestSeriesService {

    private final TestSeriesRepository seriesRepository;
    private final ToeicTestRepository testRepository;
    private final QuestionMapper questionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<TestSeriesResponse> getAllSeries() {
        return seriesRepository.findAllByIsDeletedFalseOrderByTargetYearDescSeriesNameAsc().stream()
                .map(questionMapper::toSeriesResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TestSeriesResponse getSeriesById(Long id) {
        TestSeries series = seriesRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        return questionMapper.toSeriesResponse(series);
    }

    @Override
    @Transactional
    public TestSeriesResponse createSeries(CreateTestSeriesRequest request) {
        String name = request.getSeriesName().trim();
        seriesRepository.findBySeriesNameIgnoreCaseAndIsDeletedFalse(name)
                .ifPresent(s -> {
                    throw new AppException(ErrorCode.TEST_CODE_EXISTED);
                });

        String code = request.getSeriesCode();
        if (code == null || code.isBlank()) {
            code = name.replaceAll("\\s+", "_").toUpperCase();
        } else {
            code = code.trim().toUpperCase();
        }

        String category = request.getCategory();
        if (category == null || category.isBlank()) {
            String lower = name.toLowerCase();
            if (lower.contains("ets")) {
                category = "ETS";
            } else if (lower.contains("hacker")) {
                category = "HACKER";
            } else {
                category = "OTHER";
            }
        }

        String imageUrl = request.getImageUrl();
        if (imageUrl == null || imageUrl.isBlank()) {
            String lower = name.toLowerCase();
            if (lower.contains("2026")) imageUrl = "/images/series/ets-2026.png";
            else if (lower.contains("2024")) imageUrl = "/images/series/ets-2024.png";
            else if (lower.contains("2023")) imageUrl = "/images/series/ets-2023.png";
            else if (lower.contains("2022")) imageUrl = "/images/series/ets-2022.png";
            else if (lower.contains("2020")) imageUrl = "/images/series/ets-2020.png";
            else if (lower.contains("2019")) imageUrl = "/images/series/ets-2019.png";
            else if (lower.contains("2018")) imageUrl = "/images/series/ets-2018.png";
            else if (lower.contains("hacker") && lower.contains("2")) imageUrl = "/images/series/hacker-2.png";
            else if (lower.contains("hacker") && lower.contains("3")) imageUrl = "/images/series/hacker-3.png";
            else imageUrl = "/images/series/custom-series.png";
        }

        TestSeries series = TestSeries.builder()
                .seriesCode(code)
                .seriesName(name)
                .category(category)
                .imageUrl(imageUrl)
                .description(request.getDescription())
                .targetYear(request.getTargetYear())
                .build();

        series = seriesRepository.save(series);
        log.info("Created new TestSeries: {} ({}) with cover image: {}", series.getSeriesName(), series.getSeriesCode(), series.getImageUrl());
        return questionMapper.toSeriesResponse(series);
    }

    @Override
    @Transactional
    public TestSeriesResponse updateSeries(Long id, UpdateTestSeriesRequest request) {
        TestSeries series = seriesRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        String oldImage = series.getImageUrl();
        series.setSeriesName(request.getSeriesName().trim());
        if (request.getCategory() != null) {
            series.setCategory(request.getCategory().trim().toUpperCase());
        }
        if (request.getDescription() != null) {
            series.setDescription(request.getDescription());
        }
        if (request.getTargetYear() != null) {
            series.setTargetYear(request.getTargetYear());
        }
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) {
            series.setImageUrl(request.getImageUrl().trim());
        }

        series = seriesRepository.save(series);

        // All tests in this series inherit the updated cover image if they don't have custom images
        if (series.getImageUrl() != null && !series.getImageUrl().equals(oldImage)) {
            List<ToeicTest> tests = testRepository.findByTestSeriesIdAndIsDeletedFalse(series.getId());
            for (ToeicTest t : tests) {
                if (t.getImageUrl() == null || t.getImageUrl().equals(oldImage)) {
                    t.setImageUrl(series.getImageUrl());
                }
            }
            testRepository.saveAll(tests);
            log.info("Propagated series cover image update to {} tests in series {}", tests.size(), series.getSeriesName());
        }

        return questionMapper.toSeriesResponse(series);
    }

    @Override
    @Transactional
    public TestSeriesResponse updateSeriesImage(Long id, String imageUrl) {
        TestSeries series = seriesRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        String oldImage = series.getImageUrl();
        series.setImageUrl(imageUrl.trim());
        series = seriesRepository.save(series);

        List<ToeicTest> tests = testRepository.findByTestSeriesIdAndIsDeletedFalse(series.getId());
        for (ToeicTest t : tests) {
            if (t.getImageUrl() == null || t.getImageUrl().equals(oldImage)) {
                t.setImageUrl(series.getImageUrl());
            }
        }
        testRepository.saveAll(tests);
        log.info("Updated series image for {} and propagated to {} tests", series.getSeriesName(), tests.size());

        return questionMapper.toSeriesResponse(series);
    }

    @Override
    @Transactional
    public void deleteSeries(Long id) {
        TestSeries series = seriesRepository.findById(id)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        series.setDeleted(true);
        seriesRepository.save(series);
        log.info("Soft deleted series: {}", series.getSeriesName());
    }
}
