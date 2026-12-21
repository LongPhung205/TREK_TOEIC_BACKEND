package com.phungvanlong.trektoeic.question;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionImportBatchResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.common.exception.GlobalExceptionHandler;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.question.controller.AdminQuestionController;
import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateRandomTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionOrderItem;
import com.phungvanlong.trektoeic.question.dto.request.RejectTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateQuestionRequest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.service.QuestionImportService;
import com.phungvanlong.trektoeic.question.service.QuestionPassageService;
import com.phungvanlong.trektoeic.question.service.QuestionService;
import com.phungvanlong.trektoeic.question.service.ToeicTestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
class AdminQuestionControllerTest {

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @Mock
        private QuestionPassageService passageService;

        @Mock
        private QuestionService questionService;

        @Mock
        private ToeicTestService testService;

        @Mock
        private QuestionImportService importService;

        @Mock
        private FileStorageService fileStorageService;

        @InjectMocks
        private AdminQuestionController adminQuestionController;

        @BeforeEach
        void setUp() {
                objectMapper = new ObjectMapper();
                mockMvc = MockMvcBuilders.standaloneSetup(adminQuestionController)
                                .setControllerAdvice(new GlobalExceptionHandler())
                                .build();
        }

        @Test
        @DisplayName("Should upload image media successfully")
        void testUploadMedia_Image_Success() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file", "photo.jpg", "image/jpeg", "image content".getBytes());

                when(fileStorageService.uploadMedia(eq("questions/images"), any(), eq("image")))
                                .thenReturn("http://localhost:9000/trek-toeic/questions/images/photo.jpg");

                mockMvc.perform(multipart("/api/admin/questions/media/upload")
                                .file(file)
                                .param("type", "image"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.fileUrl")
                                                .value("http://localhost:9000/trek-toeic/questions/images/photo.jpg"))
                                .andExpect(jsonPath("$.data.mediaType").value("image"))
                                .andExpect(jsonPath("$.data.originalName").value("photo.jpg"));
        }

        @Test
        @DisplayName("Should upload audio media successfully")
        void testUploadMedia_Audio_Success() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file", "audio.mp3", "audio/mpeg", "audio content".getBytes());

                when(fileStorageService.uploadMedia(eq("questions/audio"), any(), eq("audio")))
                                .thenReturn("http://localhost:9000/trek-toeic/questions/audio/audio.mp3");

                mockMvc.perform(multipart("/api/admin/questions/media/upload")
                                .file(file)
                                .param("type", "audio"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.fileUrl")
                                                .value("http://localhost:9000/trek-toeic/questions/audio/audio.mp3"))
                                .andExpect(jsonPath("$.data.mediaType").value("audio"))
                                .andExpect(jsonPath("$.data.originalName").value("audio.mp3"));
        }

        @Test
        @DisplayName("Should import questions from JSON file")
        void testImportQuestionsFromJson_Success() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file", "questions.json", "application/json", "[{}]".getBytes());

                QuestionImportBatchResponse batchRes = QuestionImportBatchResponse.builder()
                                .id(1L)
                                .batchCode("BATCH-001")
                                .fileName("questions.json")
                                .sourceType("JSON")
                                .totalRows(200)
                                .successfulRows(200)
                                .failedRows(0)
                                .build();

                when(importService.importQuestionsFromJson(any(), eq("ETS"), eq((short) 1), any(), eq(true), eq(true),
                                any()))
                                .thenReturn(batchRes);

                mockMvc.perform(multipart("/api/admin/questions/import/json")
                                .file(file)
                                .param("series", "ETS")
                                .param("testNumber", "1"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.batchCode").value("BATCH-001"));
        }

        @Test
        @DisplayName("Should create single question")
        void testCreateQuestion_Success() throws Exception {
                CreateQuestionRequest req = CreateQuestionRequest.builder()
                                .questionCode("Q-100")
                                .partNumber((short) 5)
                                .questionText("Ms. Clark will _______ the contract tomorrow.")
                                .optionA("sign").optionB("signing").optionC("signed").optionD("signs")
                                .correctOption("A")
                                .difficulty(DifficultyLevel.EASY)
                                .explanation("Sau modal verb will là động từ nguyên thể không to.")
                                .build();

                QuestionResponse res = QuestionResponse.builder()
                                .id(100L)
                                .questionCode("Q-100")
                                .partNumber((short) 5)
                                .questionText(req.getQuestionText())
                                .correctOption("A")
                                .build();

                when(questionService.createQuestion(any(CreateQuestionRequest.class), any())).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(100))
                                .andExpect(jsonPath("$.data.questionCode").value("Q-100"));
        }

        @Test
        @DisplayName("Should add grouped question to passage")
        void testCreateGroupedQuestion_Success() throws Exception {
                CreateGroupedQuestionRequest req = CreateGroupedQuestionRequest.builder()
                                .questionNumberInPart((short) 1)
                                .questionText("What does the man request?")
                                .optionA("A schedule").optionB("A refund").optionC("A receipt").optionD("A ticket")
                                .correctOption("B")
                                .difficulty(DifficultyLevel.MEDIUM)
                                .explanation("Người đàn ông nói rõ yêu cầu được hoàn lại tiền vé.")
                                .build();

                QuestionResponse res = QuestionResponse.builder()
                                .id(102L)
                                .questionCode("Q-GRP-102")
                                .passageId(10L)
                                .partNumber((short) 3)
                                .correctOption("B")
                                .build();

                when(questionService.createGroupedQuestion(eq(10L), any(CreateGroupedQuestionRequest.class), any()))
                                .thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/passages/10/questions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(102))
                                .andExpect(jsonPath("$.data.passageId").value(10));
        }

        @Test
        @DisplayName("Should retrieve passage detail with questions")
        void testGetPassageDetail_Success() throws Exception {
                QuestionPassageDetailResponse detail = QuestionPassageDetailResponse.builder()
                                .id(5L)
                                .passageCode("PAS-05")
                                .partNumber((short) 4)
                                .passageTitle("Questions 71-73 refer to the following talk")
                                .questions(Collections.emptyList())
                                .questionCount(0)
                                .build();

                when(passageService.getPassageDetail(5L)).thenReturn(detail);

                mockMvc.perform(get("/api/admin/questions/passages/5/detail"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(5))
                                .andExpect(jsonPath("$.data.passageCode").value("PAS-05"));
        }

        @Test
        @DisplayName("Should create and generate random test")
        void testCreateAndGenerateRandomTest_Success() throws Exception {
                CreateRandomTestRequest req = CreateRandomTestRequest.builder()
                                .title("Random Mini Test")
                                .testType(TestType.MINI_TEST)
                                .build();

                ToeicTestDetailResponse detail = ToeicTestDetailResponse.builder()
                                .test(ToeicTestResponse.builder().id(20L).title("Random Mini Test")
                                                .totalQuestions((short) 50).build())
                                .questions(Collections.emptyList())
                                .build();

                when(testService.createAndGenerateRandomTest(any(CreateRandomTestRequest.class), any()))
                                .thenReturn(detail);

                mockMvc.perform(post("/api/admin/questions/tests/generate-random")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.test.id").value(20))
                                .andExpect(jsonPath("$.data.test.title").value("Random Mini Test"));
        }

        @Test
        @DisplayName("Should add questions to test manually")
        void testAddQuestionsToTest_Success() throws Exception {
                AddTestQuestionsRequest req = AddTestQuestionsRequest.builder()
                                .questionIds(List.of(101L, 102L))
                                .build();

                ToeicTestDetailResponse detail = ToeicTestDetailResponse.builder()
                                .test(ToeicTestResponse.builder().id(1L).totalQuestions((short) 2).build())
                                .questions(Collections.emptyList())
                                .build();

                when(testService.addQuestionsToTest(eq(1L), any(AddTestQuestionsRequest.class))).thenReturn(detail);

                mockMvc.perform(post("/api/admin/questions/tests/1/questions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.test.id").value(1));
        }

        @Test
        @DisplayName("Should remove question from test")
        void testRemoveQuestionFromTest_Success() throws Exception {
                ToeicTestDetailResponse detail = ToeicTestDetailResponse.builder()
                                .test(ToeicTestResponse.builder().id(1L).totalQuestions((short) 0).build())
                                .questions(Collections.emptyList())
                                .build();

                when(testService.removeQuestionFromTest(1L, 101L)).thenReturn(detail);

                mockMvc.perform(delete("/api/admin/questions/tests/1/questions/101"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.test.id").value(1));
        }

        @Test
        @DisplayName("Should reorder test questions")
        void testReorderTestQuestions_Success() throws Exception {
                ReorderTestQuestionsRequest req = ReorderTestQuestionsRequest.builder()
                                .orders(List.of(QuestionOrderItem.builder().questionId(101L).displayOrder((short) 1)
                                                .build()))
                                .build();

                ToeicTestDetailResponse detail = ToeicTestDetailResponse.builder()
                                .test(ToeicTestResponse.builder().id(1L).build())
                                .questions(Collections.emptyList())
                                .build();

                when(testService.reorderTestQuestions(eq(1L), any(ReorderTestQuestionsRequest.class)))
                                .thenReturn(detail);

                mockMvc.perform(put("/api/admin/questions/tests/1/questions/reorder")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.test.id").value(1));
        }

        @Test
        @DisplayName("Should update question successfully")
        void testUpdateQuestion_Success() throws Exception {
                UpdateQuestionRequest req = UpdateQuestionRequest.builder()
                                .partNumber((short) 5)
                                .questionText("Updated question text")
                                .optionA("A").optionB("B").optionC("C").optionD("D")
                                .correctOption("C")
                                .difficulty(DifficultyLevel.HARD)
                                .explanation("Giải thích chi tiết cho câu hỏi cập nhật dài hơn 20 ký tự.")
                                .build();

                QuestionResponse res = QuestionResponse.builder()
                                .id(100L)
                                .questionCode("Q-100")
                                .questionText("Updated question text")
                                .correctOption("C")
                                .build();

                when(questionService.updateQuestion(eq(100L), any(UpdateQuestionRequest.class))).thenReturn(res);

                mockMvc.perform(put("/api/admin/questions/100")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(100))
                                .andExpect(jsonPath("$.data.correctOption").value("C"));
        }

        @Test
        @DisplayName("Should delete question successfully")
        void testDeleteQuestion_Success() throws Exception {
                mockMvc.perform(delete("/api/admin/questions/100"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000));

                verify(questionService).deleteQuestion(100L);
        }

        @Test
        @DisplayName("Should submit test for review successfully")
        void testSubmitReview_Success() throws Exception {
                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-SUBMIT-1")
                                .status(TestStatus.PENDING_REVIEW)
                                .build();

                when(testService.submitReview(1L)).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/submit-review"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("PENDING_REVIEW"));
        }

        @Test
        @DisplayName("Should approve test successfully")
        void testApproveTest_Success() throws Exception {
                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-APPROVE-1")
                                .status(TestStatus.APPROVED)
                                .build();

                when(testService.approveTest(eq(1L), any())).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/approve"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("APPROVED"));
        }

        @Test
        @DisplayName("Should reject test with reason successfully")
        void testRejectTest_Success() throws Exception {
                RejectTestRequest req = RejectTestRequest.builder()
                                .rejectionReason("Cần bổ sung lời giải thích chi tiết hơn.")
                                .build();

                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-REJECT-1")
                                .status(TestStatus.REJECTED)
                                .rejectionReason("Cần bổ sung lời giải thích chi tiết hơn.")
                                .build();

                when(testService.rejectTest(eq(1L), any(RejectTestRequest.class), any())).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/reject")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                                .andExpect(jsonPath("$.data.rejectionReason")
                                                .value("Cần bổ sung lời giải thích chi tiết hơn."));
        }

        @Test
        @DisplayName("Should publish test successfully")
        void testPublishTest_Success() throws Exception {
                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-PUBLISH-1")
                                .status(TestStatus.PUBLISHED)
                                .build();

                when(testService.publishTest(1L)).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/publish"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
        }

        @Test
        @DisplayName("Should archive test successfully")
        void testArchiveTest_Success() throws Exception {
                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-ARCHIVE-1")
                                .status(TestStatus.ARCHIVED)
                                .build();

                when(testService.archiveTest(1L)).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/archive"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("ARCHIVED"));
        }

        @Test
        @DisplayName("Should unarchive test successfully")
        void testUnarchiveTest_Success() throws Exception {
                ToeicTestResponse res = ToeicTestResponse.builder()
                                .id(1L)
                                .testCode("TEST-UNARCHIVE-1")
                                .status(TestStatus.PUBLISHED)
                                .build();

                when(testService.unarchiveTest(1L)).thenReturn(res);

                mockMvc.perform(post("/api/admin/questions/tests/1/unarchive"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.id").value(1))
                                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
        }

        @Test
        @DisplayName("Should get exam paper preview with masked answers")
        void testGetExamPaperPreview_Success() throws Exception {
                ToeicTestDetailResponse detail = ToeicTestDetailResponse.builder()
                                .test(ToeicTestResponse.builder().id(1L).testCode("TEST-PREVIEW-1").build())
                                .questions(Collections.emptyList())
                                .build();

                when(testService.getExamPaperPreview(1L)).thenReturn(detail);

                mockMvc.perform(get("/api/admin/questions/tests/1/preview-paper"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.test.id").value(1))
                                .andExpect(jsonPath("$.data.test.testCode").value("TEST-PREVIEW-1"));
        }

        @Test
        @DisplayName("Should get question stats successfully")
        void testGetStats_Success() throws Exception {
                Map<String, Object> stats = Map.of(
                                "totalTests", 10L,
                                "totalQuestions", 2000L,
                                "totalPassages", 350L,
                                "totalBatches", 10L);
                when(questionService.getStats()).thenReturn(stats);

                mockMvc.perform(get("/api/admin/questions/stats"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.code").value(1000))
                                .andExpect(jsonPath("$.data.totalTests").value(10))
                                .andExpect(jsonPath("$.data.totalQuestions").value(2000));
        }
}
