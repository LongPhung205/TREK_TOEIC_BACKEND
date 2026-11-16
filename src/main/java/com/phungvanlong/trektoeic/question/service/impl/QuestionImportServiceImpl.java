package com.phungvanlong.trektoeic.question.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.QuestionImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionImportServiceImpl implements QuestionImportService {

    private final QuestionPassageRepository passageRepository;
    private final QuestionRepository questionRepository;
    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionImportBatchRepository batchRepository;
    private final AccountRepository accountRepository;
    private final ObjectMapper objectMapper;
    private final QuestionMapper questionMapper;

    private static final Pattern PART_NUM_PATTERN = Pattern.compile("Part\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

    @Override
    @Transactional
    public QuestionImportBatchResponse importQuestionsFromJson(
            MultipartFile file,
            String series,
            Short testNumber,
            String title,
            Boolean skipExisting,
            Boolean createTest,
            Long accountId
    ) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.IMPORT_FILE_EMPTY);
        }

        JsonNode rootNode;
        try {
            rootNode = objectMapper.readTree(file.getBytes());
        } catch (IOException e) {
            log.error("Failed to parse JSON file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new AppException(ErrorCode.IMPORT_JSON_INVALID_FORMAT);
        }

        if (!rootNode.isArray()) {
            throw new AppException(ErrorCode.IMPORT_JSON_INVALID_FORMAT);
        }

        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String actualSeries = (series != null && !series.isBlank()) ? series.trim() : "ETS";
        short actualTestNumber = (testNumber != null && testNumber > 0) ? testNumber : (short) 1;
        String seriesCode = actualSeries.toUpperCase().replaceAll("\\s+", "");
        String testCode = seriesCode + "-T" + actualTestNumber;

        ToeicTest toeicTest = null;
        if (Boolean.TRUE.equals(createTest)) {
            toeicTest = testRepository.findByTestCode(testCode).orElse(null);
            if (toeicTest == null) {
                String testTitle = (title != null && !title.isBlank()) ? title.trim() : (actualSeries + " Test " + actualTestNumber);
                String testTitleVi = "Đề thi thử TOEIC " + testTitle;

                toeicTest = ToeicTest.builder()
                        .testCode(testCode)
                        .title(testTitle)
                        .titleVi(testTitleVi)
                        .testType(TestType.FULL_TEST)
                        .totalQuestions((short) 200)
                        .durationMinutes((short) 120)
                        .status(TestStatus.DRAFT)
                        .series(actualSeries)
                        .testNumber(actualTestNumber)
                        .createdBy(creator)
                        .build();

                toeicTest = testRepository.save(toeicTest);
                log.info("Created ToeicTest id={} code={} for import batch", toeicTest.getId(), testCode);
            }
        }

        int totalQuestions = 0;
        int successfulQuestions = 0;
        int failedQuestions = 0;
        StringBuilder errorLog = new StringBuilder();
        int groupIndex = 0;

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
                    String passageCode = seriesCode + "-T" + actualTestNumber + "-P" + partNumber + "-G" + groupIndex;
                    PassageType passageType = resolvePassageType(partNumber, images.size());

                    passage = passageRepository.findByPassageCode(passageCode).orElse(null);
                    if (passage == null) {
                        passage = QuestionPassage.builder()
                                .passageCode(passageCode)
                                .partNumber(partNumber)
                                .passageTitle(groupTitle)
                                .passageText(contentHtml)
                                .audioUrl(audioUrl)
                                .imageUrls(images)
                                .passageType(passageType)
                                .createdBy(creator)
                                .build();
                        passage = passageRepository.save(passage);
                    }
                }

                if (subQuestionsNode.isArray()) {
                    short qOrderInGroup = 0;
                    for (JsonNode qNode : subQuestionsNode) {
                        totalQuestions++;
                        qOrderInGroup++;

                        try {
                            short qIndex = (short) qNode.path("question_index").asInt(totalQuestions);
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

                            String questionCode = seriesCode + "-T" + actualTestNumber + "-Q" + qIndex;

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

                            Question question = questionRepository.findByQuestionCode(questionCode).orElse(null);
                            boolean isExisting = (question != null);

                            if (isExisting && Boolean.TRUE.equals(skipExisting)) {
                                log.debug("Skipped existing question code={}", questionCode);
                            } else {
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
                                            .explanation(explanation.isBlank() ? "Đáp án đúng là " + rightAnswer + " theo quy chuẩn bài thi TOEIC." : explanation)
                                            .createdBy(creator)
                                            .build();
                                } else {
                                    question.setPassage(passage);
                                    question.setPartNumber(partNumber);
                                    question.setQuestionNumberInPart(qOrderInGroup);
                                    question.setQuestionText(qTitle);
                                    question.setAudioUrl(qAudioUrl);
                                    question.setImageUrl(qImageUrl);
                                    question.setOptionA(optA);
                                    question.setOptionB(optB);
                                    question.setOptionC(optC);
                                    question.setOptionD(optD);
                                    question.setCorrectOption(rightAnswer);
                                    question.setDifficulty(resolveDifficulty(difficultyStr));
                                    question.setQuestionType(questionType);
                                    question.setTargetScoreRange(targetScore);
                                    question.setExplanation(explanation.isBlank() ? "Đáp án đúng là " + rightAnswer + " theo quy chuẩn bài thi TOEIC." : explanation);
                                }
                                question = questionRepository.save(question);
                            }

                            if (toeicTest != null && question != null) {
                                if (!testQuestionRepository.existsByTestIdAndQuestionId(toeicTest.getId(), question.getId())) {
                                    TestQuestion tq = TestQuestion.builder()
                                            .test(toeicTest)
                                            .question(question)
                                            .displayOrder(qIndex)
                                            .section(partNumber <= 4 ? "LISTENING" : "READING")
                                            .build();
                                    testQuestionRepository.save(tq);
                                }
                            }

                            successfulQuestions++;
                        } catch (Exception ex) {
                            failedQuestions++;
                            errorLog.append(String.format("Error importing question #%d: %s; ", totalQuestions, ex.getMessage()));
                            log.warn("Error importing question index {}: {}", totalQuestions, ex.getMessage());
                        }
                    }
                }
            }
        }

        String batchCode = "BATCH-" + System.currentTimeMillis();
        QuestionImportBatch batch = QuestionImportBatch.builder()
                .batchCode(batchCode)
                .fileName(file.getOriginalFilename())
                .sourceType("JSON")
                .series(actualSeries)
                .testNumber(actualTestNumber)
                .totalRows(totalQuestions)
                .successfulRows(successfulQuestions)
                .failedRows(failedQuestions)
                .errorLog(errorLog.toString())
                .importedBy(creator)
                .build();

        batch = batchRepository.save(batch);
        log.info("Finished batch import id={} batchCode={} total={} success={} failed={}",
                batch.getId(), batchCode, totalQuestions, successfulQuestions, failedQuestions);

        return questionMapper.toImportBatchResponse(batch);
    }

    private short parsePartNumber(String partName) {
        if (partName == null) return 1;
        Matcher m = PART_NUM_PATTERN.matcher(partName);
        if (m.find()) {
            return Short.parseShort(m.group(1));
        }
        return 1;
    }

    private DifficultyLevel resolveDifficulty(String diff) {
        if (diff == null) return DifficultyLevel.MEDIUM;
        String lower = diff.toLowerCase().trim();
        if (lower.contains("easy") || lower.contains("dễ")) return DifficultyLevel.EASY;
        if (lower.contains("hard") || lower.contains("khó")) return DifficultyLevel.HARD;
        return DifficultyLevel.MEDIUM;
    }

    private PassageType resolvePassageType(short partNumber, int imageCount) {
        if (partNumber == 3) return PassageType.CONVERSATION;
        if (partNumber == 4) return PassageType.MONOLOGUE;
        if (partNumber == 6) return PassageType.ARTICLE;
        if (partNumber == 7) {
            if (imageCount >= 3) return PassageType.TRIPLE;
            if (imageCount == 2) return PassageType.DOUBLE;
            return PassageType.ARTICLE;
        }
        return PassageType.ARTICLE;
    }
}
