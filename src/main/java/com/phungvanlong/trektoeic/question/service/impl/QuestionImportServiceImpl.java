package com.phungvanlong.trektoeic.question.service.impl;

import lombok.*;
import org.apache.poi.ss.usermodel.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionImportBatch;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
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

    @Override
    @Transactional
    public QuestionImportBatchResponse importQuestionsFromExcelToTest(
            Long testId,
            MultipartFile file,
            Long accountId
    ) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.IMPORT_FILE_EMPTY);
        }

        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.DRAFT && test.getStatus() != TestStatus.REJECTED && test.getStatus() != TestStatus.ARCHIVED) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        List<String> logs = new ArrayList<>();
        List<Long> importedQuestionIds = new ArrayList<>();
        Map<String, QuestionPassage> passageCache = new HashMap<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            int lastRowNum = sheet.getLastRowNum();
            logs.add("Bắt đầu xử lý file Excel: " + file.getOriginalFilename() + " (" + lastRowNum + " dòng)");

            short currentMaxOrder = testQuestionRepository.findFirstByTestIdOrderByDisplayOrderDesc(testId)
                    .map(TestQuestion::getDisplayOrder)
                    .orElse((short) 0);

            for (int r = 1; r <= lastRowNum; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String partStr = getCellStringValue(row.getCell(0));
                String questionText = getCellStringValue(row.getCell(1));
                String optA = getCellStringValue(row.getCell(2));
                String optB = getCellStringValue(row.getCell(3));
                String optC = getCellStringValue(row.getCell(4));
                String optD = getCellStringValue(row.getCell(5));
                String correctOpt = getCellStringValue(row.getCell(6)).toUpperCase();
                String diffStr = getCellStringValue(row.getCell(7));
                String explanation = getCellStringValue(row.getCell(8));
                String audioUrl = getCellStringValue(row.getCell(9));
                String imageUrl = getCellStringValue(row.getCell(10));
                String passageTitle = getCellStringValue(row.getCell(11));
                String passageText = getCellStringValue(row.getCell(12));

                if (partStr.isBlank() && questionText.isBlank() && optA.isBlank()) {
                    continue;
                }

                short part = 5;
                try {
                    String cleanPart = partStr.replaceAll("[^0-9]", "");
                    if (!cleanPart.isBlank()) {
                        part = Short.parseShort(cleanPart);
                    }
                } catch (Exception ignored) {
                    part = 5;
                }
                if (part < 1 || part > 7) part = 5;

                if (correctOpt.isBlank() || !List.of("A", "B", "C", "D").contains(correctOpt)) {
                    correctOpt = "A";
                }

                DifficultyLevel diff = resolveDifficulty(diffStr);
                if (explanation.isBlank()) {
                    explanation = "Chưa có lời giải chi tiết";
                }

                QuestionPassage passage = null;
                if (!passageTitle.isBlank() || !passageText.isBlank()) {
                    String pKey = part + ":" + passageTitle + ":" + passageText;
                    passage = passageCache.get(pKey);
                    if (passage == null) {
                        String pCode = "PAS-" + test.getTestCode() + "-P" + part + "-" + (passageCache.size() + 1);
                        passage = QuestionPassage.builder()
                                .passageCode(pCode)
                                .partNumber(part)
                                .passageTitle(!passageTitle.isBlank() ? passageTitle : "Đoạn văn Part " + part)
                                .passageText(passageText)
                                .audioUrl(!audioUrl.isBlank() && (part == 3 || part == 4) ? audioUrl : null)
                                .passageType(resolvePassageType(part, !imageUrl.isBlank() ? 1 : 0))
                                .createdBy(creator)
                                .build();
                        passage = passageRepository.save(passage);
                        passageCache.put(pKey, passage);
                        logs.add("Tạo đoạn văn/chùm câu Part " + part + ": " + passage.getPassageTitle());
                    }
                }

                currentMaxOrder++;
                String qCode = test.getTestCode() + "-Q" + currentMaxOrder;

                Question q = Question.builder()
                        .questionCode(qCode)
                        .passage(passage)
                        .partNumber(part)
                        .questionNumberInPart(currentMaxOrder)
                        .questionText(!questionText.isBlank() ? questionText : "Câu hỏi #" + currentMaxOrder)
                        .audioUrl(!audioUrl.isBlank() ? audioUrl : (passage != null ? passage.getAudioUrl() : null))
                        .imageUrl(!imageUrl.isBlank() ? imageUrl : null)
                        .optionA(!optA.isBlank() ? optA : "Đáp án A")
                        .optionB(!optB.isBlank() ? optB : "Đáp án B")
                        .optionC(!optC.isBlank() ? optC : (part == 2 ? null : "Đáp án C"))
                        .optionD(!optD.isBlank() ? optD : (part == 2 ? null : "Đáp án D"))
                        .correctOption(correctOpt)
                        .difficulty(diff)
                        .explanation(explanation)
                        .transcript(passage != null ? passage.getPassageText() : null)
                        .createdBy(creator)
                        .build();

                q = questionRepository.save(q);

                String section = part <= 4 ? "LISTENING" : "READING";
                TestQuestion tq = TestQuestion.builder()
                        .test(test)
                        .question(q)
                        .displayOrder(currentMaxOrder)
                        .section(section)
                        .build();
                testQuestionRepository.save(tq);

                importedQuestionIds.add(q.getId());
            }

            long total = testQuestionRepository.countByTestId(testId);
            test.setTotalQuestions((short) total);
            testRepository.save(test);

            logs.add("Đã gán thành công " + importedQuestionIds.size() + " câu hỏi từ Excel vào bài test " + test.getTestCode());
        } catch (Exception e) {
            log.error("Error importing Excel for testId={}: {}", testId, e.getMessage(), e);
            throw new AppException(ErrorCode.IMPORT_FAILED, "Lỗi đọc file Excel: " + e.getMessage());
        }

        String batchCode = "BATCH-EXCEL-" + System.currentTimeMillis();
        QuestionImportBatch batch = QuestionImportBatch.builder()
                .batchCode(batchCode)
                .fileName(file.getOriginalFilename())
                .sourceType("EXCEL")
                .series(test.getSeries())
                .testNumber(test.getTestNumber())
                .totalRows(importedQuestionIds.size())
                .successfulRows(importedQuestionIds.size())
                .failedRows(0)
                .errorLog(String.join("\n", logs))
                .importedBy(creator)
                .build();
        batch = batchRepository.save(batch);

        return questionMapper.toImportBatchResponse(batch);
    }

    @Override
    public byte[] generateExcelTemplate() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("TOEIC Questions");

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            String[] headers = {
                    "Part (1-7)",
                    "Nội dung câu hỏi",
                    "Đáp án A",
                    "Đáp án B",
                    "Đáp án C",
                    "Đáp án D",
                    "Đáp án đúng (A/B/C/D)",
                    "Độ khó (EASY/MEDIUM/HARD)",
                    "Giải thích đáp án",
                    "Audio URL",
                    "Image URL",
                    "Tiêu đề đoạn văn (Part 3/4/6/7)",
                    "Nội dung đoạn văn / bài đọc"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            String[][] sampleData = {
                    {"1", "Where is the woman standing?", "Next to the counter", "Under the tree", "Behind the door", "Across the street", "A", "EASY", "Người phụ nữ đang đứng cạnh quầy phục vụ", "https://example.com/audio1.mp3", "https://example.com/photo1.jpg", "", ""},
                    {"2", "When will the meeting start?", "At two o'clock", "Yes, in the conference room", "Mr. John will lead it", "", "A", "MEDIUM", "Hỏi When trả lời mốc thời gian At two o'clock", "https://example.com/audio2.mp3", "", "", ""},
                    {"5", "The manager requested that all employees ______ the safety training.", "complete", "completes", "completed", "completion", "A", "MEDIUM", "Cấu trúc giả định request that + S + V (bare-infinitive)", "", "", "", ""},
                    {"7", "What is the purpose of the email?", "To announce a schedule change", "To invite customers to an event", "To confirm an order", "To decline an offer", "A", "MEDIUM", "Mục đích thông báo thay đổi lịch trình được nêu ở đoạn 1", "", "", "Important Schedule Update", "Dear all staff, please note that tomorrow's meeting will be postponed to 3 PM due to maintenance."},
                    {"7", "What time will the meeting take place?", "At 9 AM", "At 12 PM", "At 3 PM", "At 5 PM", "C", "EASY", "Theo nội dung email, cuộc họp diễn ra lúc 3 PM", "", "", "Important Schedule Update", "Dear all staff, please note that tomorrow's meeting will be postponed to 3 PM due to maintenance."}
            };

            for (int r = 0; r < sampleData.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < sampleData[r].length; c++) {
                    row.createCell(c).setCellValue(sampleData[r][c]);
                }
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate Excel template: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.EXPORT_FAILED, "Không thể tạo tệp mẫu Excel");
        }
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                }
                double num = cell.getNumericCellValue();
                if (num == (long) num) {
                    return String.valueOf((long) num);
                }
                return String.valueOf(num);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return cell.getStringCellValue().trim();
                } catch (Exception e) {
                    return String.valueOf(cell.getNumericCellValue());
                }
            default:
                return "";
        }
    }
}
