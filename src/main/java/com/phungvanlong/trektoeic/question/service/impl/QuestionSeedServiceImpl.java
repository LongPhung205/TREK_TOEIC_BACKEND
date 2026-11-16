package com.phungvanlong.trektoeic.question.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestSeriesRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.QuestionSeedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service to seed 76 pre-existing TOEIC tests and questions from JSON data files into the database.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionSeedServiceImpl implements QuestionSeedService {

    private final QuestionPassageRepository passageRepository;
    private final QuestionRepository questionRepository;
    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionImportBatchRepository batchRepository;
    private final TestSeriesRepository seriesRepository;
    private final ObjectMapper objectMapper;

    @Value("${exam.seed.data-path:d:/TREK_TOEIC/DeThi_Toeic}")
    private String dataPath;

    private static final Pattern TEST_DIR_PATTERN = Pattern.compile("Test\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern PART_NUM_PATTERN = Pattern.compile("Part\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

    @Override
    @Transactional
    public Map<String, Object> seedSingleTest(String series, short testNumber) {
        Map<String, Object> result = new HashMap<>();
        String seriesCode = series.toUpperCase().replaceAll("\\s+", "");
        String testCode = seriesCode + "-T" + testNumber;

        if (testRepository.existsByTestCode(testCode)) {
            result.put("status", "ALREADY_EXISTS");
            result.put("testCode", testCode);
            result.put("message", "Test " + testCode + " already exists. Skipped.");
            return result;
        }

        Path jsonPath = Paths.get(dataPath, series, "Test " + testNumber, "questions_and_answers.json");
        if (!Files.exists(jsonPath)) {
            result.put("status", "NOT_FOUND");
            result.put("message", "File not found at: " + jsonPath);
            return result;
        }

        try {
            byte[] bytes = Files.readAllBytes(jsonPath);
            JsonNode rootNode = objectMapper.readTree(bytes);

            if (!rootNode.isArray()) {
                throw new IllegalArgumentException("Expected array of parts in " + jsonPath);
            }

            TestSeries testSeries = seriesRepository.findBySeriesNameIgnoreCaseAndIsDeletedFalse(series.trim())
                    .orElse(null);
            String coverImage = testSeries != null ? testSeries.getImageUrl() : null;

            ToeicTest toeicTest = ToeicTest.builder()
                    .testCode(testCode)
                    .title(series + " Test " + testNumber)
                    .titleVi("Đề thi thử TOEIC " + series + " Test " + testNumber)
                    .testType(TestType.FULL_TEST)
                    .totalQuestions((short) 200)
                    .durationMinutes((short) 120)
                    .status(TestStatus.PUBLISHED)
                    .series(series)
                    .testSeries(testSeries)
                    .imageUrl(coverImage)
                    .testNumber(testNumber)
                    .build();

            toeicTest = testRepository.save(toeicTest);

            int groupIndex = 0;
            int totalQuestionsSaved = 0;
            List<TestQuestion> testQuestionsToSave = new ArrayList<>();

            for (JsonNode partNode : rootNode) {
                String partName = partNode.path("part_name").asText("Part 1");
                short partNumber = parsePartNumber(partName);

                JsonNode groupsNode = partNode.path("question_groups");
                if (!groupsNode.isArray()) continue;

                for (JsonNode groupNode : groupsNode) {
                    groupIndex++;
                    String groupTitle = groupNode.path("group_title").asText(null);
                    String audioUrl = groupNode.path("audio_url").asText(null);
                    String contentHtml = groupNode.path("content_html").asText(null);

                    List<String> images = new ArrayList<>();
                    JsonNode imagesNode = groupNode.path("images");
                    if (imagesNode.isArray()) {
                        for (JsonNode img : imagesNode) {
                            images.add(img.asText());
                        }
                    }

                    JsonNode subQuestionsNode = groupNode.path("sub_questions");
                    boolean needsPassage = (subQuestionsNode.size() > 1)
                            || (partNumber >= 3 && partNumber != 5)
                            || (contentHtml != null && !contentHtml.isBlank())
                            || (audioUrl != null && !audioUrl.isBlank())
                            || !images.isEmpty();

                    QuestionPassage passage = null;
                    if (needsPassage) {
                        String passageCode = seriesCode + "-T" + testNumber + "-P" + partNumber + "-G" + groupIndex;
                        PassageType passageType = resolvePassageType(partNumber, images.size());

                        passage = QuestionPassage.builder()
                                .passageCode(passageCode)
                                .partNumber(partNumber)
                                .passageTitle(groupTitle)
                                .passageText(contentHtml)
                                .audioUrl(audioUrl)
                                .imageUrls(images)
                                .passageType(passageType)
                                .build();
                        passage = passageRepository.save(passage);
                    }

                    if (subQuestionsNode.isArray()) {
                        short qOrderInGroup = 0;
                        for (JsonNode qNode : subQuestionsNode) {
                            qOrderInGroup++;
                            short qIndex = (short) qNode.path("question_index").asInt(1);
                            String qTitle = qNode.path("title").asText("");
                            String rightAnswer = qNode.path("right_answer").asText("A").trim();
                            String explanation = qNode.path("explanation").asText("").trim();
                            String difficultyStr = qNode.path("difficulty").asText("Medium");
                            String questionType = qNode.path("question_type").asText(null);
                            String targetScore = qNode.path("target_score").asText(null);

                            Map<String, String> choiceMap = new HashMap<>();
                            JsonNode choicesNode = qNode.path("choices");
                            if (choicesNode.isArray()) {
                                for (JsonNode cNode : choicesNode) {
                                    String label = cNode.path("choice").asText("").trim().toUpperCase();
                                    String text = cNode.path("text").asText("");
                                    choiceMap.put(label, text);
                                }
                            }

                            String optA = choiceMap.getOrDefault("A", "");
                            String optB = choiceMap.getOrDefault("B", "");
                            String optC = choiceMap.getOrDefault("C", "");
                            String optD = (partNumber == 2) ? null : choiceMap.getOrDefault("D", "");

                            String questionCode = seriesCode + "-T" + testNumber + "-Q" + qIndex;

                            String qImageUrl = null;
                            if (!images.isEmpty()) {
                                if (partNumber == 1) {
                                    qImageUrl = images.get(0);
                                } else if (partNumber == 3 || partNumber == 4) {
                                    boolean hasGraphicInGroup = false;
                                    for (JsonNode subQ : subQuestionsNode) {
                                        if (subQ.path("title").asText("").toLowerCase().contains("graphic")) {
                                            hasGraphicInGroup = true;
                                            break;
                                        }
                                    }
                                    if (hasGraphicInGroup) {
                                        if (qTitle.toLowerCase().contains("graphic")) {
                                            qImageUrl = images.get(0);
                                        }
                                    } else if (qOrderInGroup == subQuestionsNode.size()) {
                                        qImageUrl = images.get(0);
                                    }
                                } else if (partNumber == 6 || partNumber == 7) {
                                    qImageUrl = images.get(0);
                                }
                            }
                            String qAudioUrl = (audioUrl != null && !audioUrl.isBlank()) ? audioUrl : null;

                            Question question = questionRepository.findByQuestionCode(questionCode)
                                    .orElse(null);

                            if (question == null) {
                                question = Question.builder()
                                        .questionCode(questionCode)
                                        .passage(passage)
                                        .partNumber(partNumber)
                                        .questionNumberInPart(qOrderInGroup)
                                        .questionText(qTitle)
                                        .audioUrl(qAudioUrl)
                                        .imageUrl(qImageUrl)
                                        .optionA(optA)
                                        .optionB(optB)
                                        .optionC(optC)
                                        .optionD(optD)
                                        .correctOption(rightAnswer)
                                        .difficulty(resolveDifficulty(difficultyStr))
                                        .questionType(questionType)
                                        .targetScoreRange(targetScore)
                                        .explanation(explanation.isBlank() ? "Đáp án: " + rightAnswer : explanation)
                                        .build();
                                question = questionRepository.save(question);
                            } else {
                                if (qImageUrl != null && (question.getImageUrl() == null || !qImageUrl.equals(question.getImageUrl()))) {
                                    question.setImageUrl(qImageUrl);
                                    question = questionRepository.save(question);
                                }
                            }

                            String section = (qIndex <= 100) ? "LISTENING" : "READING";
                            TestQuestion testQuestion = TestQuestion.builder()
                                    .test(toeicTest)
                                    .question(question)
                                    .displayOrder(qIndex)
                                    .section(section)
                                    .build();
                            testQuestionsToSave.add(testQuestion);

                            totalQuestionsSaved++;
                        }
                    }
                }
            }

            if (!testQuestionsToSave.isEmpty()) {
                testQuestionRepository.saveAll(testQuestionsToSave);
            }

            QuestionImportBatch batch = QuestionImportBatch.builder()
                    .batchCode(testCode + "-SEED")
                    .fileName("questions_and_answers.json")
                    .sourceType("JSON")
                    .series(series)
                    .testNumber(testNumber)
                    .totalRows(totalQuestionsSaved)
                    .successfulRows(totalQuestionsSaved)
                    .failedRows(0)
                    .build();
            batchRepository.save(batch);

            result.put("status", "SUCCESS");
            result.put("testCode", testCode);
            result.put("questionsImported", totalQuestionsSaved);
            log.info("Successfully seeded test {} with {} questions", testCode, totalQuestionsSaved);

        } catch (IOException e) {
            log.error("Failed to seed test {}: {}", testCode, e.getMessage(), e);
            result.put("status", "ERROR");
            result.put("message", e.getMessage());
        }

        return result;
    }

    @Override
    public Map<String, Object> seedAllTests() {
        File rootDir = new File(dataPath);
        if (!rootDir.exists() || !rootDir.isDirectory()) {
            return Map.of("status", "ERROR", "message", "Data path does not exist: " + dataPath);
        }

        List<Map<String, Object>> summaries = new ArrayList<>();
        File[] seriesDirs = rootDir.listFiles(File::isDirectory);
        int successCount = 0;
        int skippedCount = 0;
        int errorCount = 0;

        if (seriesDirs != null) {
            for (File sDir : seriesDirs) {
                File[] testDirs = sDir.listFiles(File::isDirectory);
                if (testDirs == null) continue;

                for (File tDir : testDirs) {
                    Matcher matcher = TEST_DIR_PATTERN.matcher(tDir.getName());
                    if (matcher.find()) {
                        short testNum = Short.parseShort(matcher.group(1));
                        try {
                            Map<String, Object> res = seedSingleTest(sDir.getName(), testNum);
                            summaries.add(res);
                            String status = (String) res.get("status");
                            if ("SUCCESS".equals(status)) {
                                successCount++;
                            } else if ("ALREADY_EXISTS".equals(status)) {
                                skippedCount++;
                            } else {
                                errorCount++;
                            }
                        } catch (Exception ex) {
                            log.error("Error seeding {} {}: {}", sDir.getName(), tDir.getName(), ex.getMessage());
                            errorCount++;
                        }
                    }
                }
            }
        }

        Map<String, Object> overall = new HashMap<>();
        overall.put("status", "COMPLETED");
        overall.put("totalSuccess", successCount);
        overall.put("totalSkipped", skippedCount);
        overall.put("totalErrors", errorCount);
        overall.put("details", summaries);
        return overall;
    }

    @Override
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalTests", testRepository.count());
        stats.put("totalQuestions", questionRepository.countByIsDeletedFalse());
        stats.put("totalPassages", passageRepository.count());
        stats.put("totalBatches", batchRepository.count());
        return stats;
    }

    private short parsePartNumber(String partName) {
        Matcher matcher = PART_NUM_PATTERN.matcher(partName);
        if (matcher.find()) {
            return Short.parseShort(matcher.group(1));
        }
        return 1;
    }

    private PassageType resolvePassageType(short partNumber, int imageCount) {
        return switch (partNumber) {
            case 3 -> PassageType.CONVERSATION;
            case 4 -> PassageType.MONOLOGUE;
            case 6 -> PassageType.ARTICLE;
            case 7 -> (imageCount >= 3) ? PassageType.TRIPLE : (imageCount == 2 ? PassageType.DOUBLE : PassageType.ARTICLE);
            default -> PassageType.ARTICLE;
        };
    }

    private DifficultyLevel resolveDifficulty(String diff) {
        if (diff == null) return DifficultyLevel.MEDIUM;
        String lower = diff.trim().toLowerCase();
        if (lower.contains("easy") || lower.contains("dễ")) {
            return DifficultyLevel.EASY;
        } else if (lower.contains("hard") || lower.contains("khó")) {
            return DifficultyLevel.HARD;
        }
        return DifficultyLevel.MEDIUM;
    }
}
