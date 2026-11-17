package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateTestSeriesRequest;
import com.phungvanlong.trektoeic.question.dto.response.TestSeriesResponse;

import java.util.List;

public interface TestSeriesService {

    List<TestSeriesResponse> getAllSeries();

    TestSeriesResponse getSeriesById(Long id);

    TestSeriesResponse createSeries(CreateTestSeriesRequest request);

    TestSeriesResponse updateSeries(Long id, UpdateTestSeriesRequest request);

    TestSeriesResponse updateSeriesImage(Long id, String imageUrl);

    void deleteSeries(Long id);
}
