package com.phungvanlong.trektoeic.question.service;

import java.util.Map;

public interface QuestionSeedService {

    Map<String, Object> seedSingleTest(String series, short testNumber);

    Map<String, Object> seedAllTests();

    Map<String, Object> getStats();
}
