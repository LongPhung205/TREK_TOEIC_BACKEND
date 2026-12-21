package com.phungvanlong.trektoeic.live.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizAnswerResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizPollResultResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuiz;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuizAnswer;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.live.dto.request.CreateLiveQuizRequest;
import com.phungvanlong.trektoeic.live.dto.request.SubmitQuizAnswerRequest;
import com.phungvanlong.trektoeic.live.mapper.LiveMapper;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.LiveToeicQuizAnswerRepository;
import com.phungvanlong.trektoeic.live.repository.LiveToeicQuizRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveQuizServiceTest {

    @Mock
    private LiveRoomRepository liveRoomRepository;

    @Mock
    private LiveToeicQuizRepository quizRepository;

    @Mock
    private LiveToeicQuizAnswerRepository answerRepository;

    @Spy
    private LiveMapper liveMapper = new LiveMapper();

    @InjectMocks
    private LiveQuizService liveQuizService;

    private LiveRoom room;
    private LiveToeicQuiz activeQuiz;

    @BeforeEach
    void setUp() {
        room = LiveRoom.builder()
                .id(1L)
                .sessionId(100L)
                .livekitRoomName("session_100")
                .hostUserId(10L)
                .activeFeature("NONE")
                .build();

        activeQuiz = LiveToeicQuiz.builder()
                .id(50L)
                .roomId(1L)
                .partNumber((short) 1)
                .questionText("Look at the photo. Choose the statement that best describes what you see.")
                .audioUrl("https://minio.trektoeic.io/audios/q50.mp3")
                .optionA("She is typing on a keyboard.")
                .optionB("She is drinking coffee.")
                .optionC("She is looking at a monitor.")
                .optionD("She is leaving the office.")
                .correctOption("C")
                .quizStatus("ACTIVE")
                .build();
    }

    @Test
    @DisplayName("createQuiz - Success when teacher is host")
    void createQuiz_Success() {
        CreateLiveQuizRequest request = CreateLiveQuizRequest.builder()
                .partNumber((short) 2)
                .questionText("Where did you put the monthly report?")
                .optionA("In the second drawer.")
                .optionB("Yes, I will report it.")
                .optionC("Next Wednesday.")
                .correctOption("A")
                .build();

        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(quizRepository.findByRoomIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(activeQuiz));
        when(quizRepository.save(any(LiveToeicQuiz.class))).thenAnswer(inv -> {
            LiveToeicQuiz q = inv.getArgument(0);
            q.setId(51L);
            return q;
        });

        LiveQuizResponse response = liveQuizService.createQuiz(1L, 10L, request);

        assertNotNull(response);
        assertEquals(51L, response.getId());
        assertEquals("A", response.getCorrectOption());
        assertEquals("ACTIVE", response.getQuizStatus());
        assertEquals("QUIZ", room.getActiveFeature());
        assertEquals("CLOSED", activeQuiz.getQuizStatus());
    }

    @Test
    @DisplayName("createQuiz - Throws ACCESS_DENIED when user is not host")
    void createQuiz_Forbidden_WhenNotHost() {
        CreateLiveQuizRequest request = CreateLiveQuizRequest.builder()
                .partNumber((short) 1)
                .correctOption("B")
                .build();

        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));

        AppException ex = assertThrows(AppException.class, () ->
                liveQuizService.createQuiz(1L, 999L, request));

        assertEquals(ErrorCode.ACCESS_DENIED, ex.getErrorCode());
    }

    @Test
    @DisplayName("submitAnswer - Success with correct choice")
    void submitAnswer_Success_Correct() {
        SubmitQuizAnswerRequest request = SubmitQuizAnswerRequest.builder()
                .chosenOption("C")
                .build();

        when(quizRepository.findById(50L)).thenReturn(Optional.of(activeQuiz));
        when(answerRepository.findByQuizIdAndStudentId(50L, 20L)).thenReturn(Optional.empty());
        when(answerRepository.save(any(LiveToeicQuizAnswer.class))).thenAnswer(inv -> {
            LiveToeicQuizAnswer ans = inv.getArgument(0);
            ans.setId(101L);
            return ans;
        });

        LiveQuizAnswerResponse response = liveQuizService.submitAnswer(1L, 50L, 20L, request);

        assertNotNull(response);
        assertEquals("C", response.getChosenOption());
        assertTrue(response.getIsCorrect());
    }

    @Test
    @DisplayName("submitAnswer - Throws LIVE_QUIZ_NOT_ACTIVE when quiz is CLOSED")
    void submitAnswer_QuizClosed_ThrowsException() {
        activeQuiz.setQuizStatus("CLOSED");
        SubmitQuizAnswerRequest request = SubmitQuizAnswerRequest.builder()
                .chosenOption("A")
                .build();

        when(quizRepository.findById(50L)).thenReturn(Optional.of(activeQuiz));

        AppException ex = assertThrows(AppException.class, () ->
                liveQuizService.submitAnswer(1L, 50L, 20L, request));

        assertEquals(ErrorCode.LIVE_QUIZ_NOT_ACTIVE, ex.getErrorCode());
    }

    @Test
    @DisplayName("getPollResults - Accurately computes count and percentages")
    void getPollResults_AccuratelyComputesPercentages() {
        when(quizRepository.findById(50L)).thenReturn(Optional.of(activeQuiz));
        when(answerRepository.countByQuizIdAndChosenOption(50L, "A")).thenReturn(1L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "B")).thenReturn(2L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "C")).thenReturn(6L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "D")).thenReturn(1L);

        LiveQuizPollResultResponse response = liveQuizService.getPollResults(1L, 50L);

        assertNotNull(response);
        assertEquals(10L, response.getTotalAnswers());
        assertEquals(10.0, response.getPercentA());
        assertEquals(20.0, response.getPercentB());
        assertEquals(60.0, response.getPercentC());
        assertEquals(10.0, response.getPercentD());
        assertEquals("C", response.getCorrectOption());
    }

    @Test
    @DisplayName("getActiveQuiz - Hides correctOption for students, shows for host")
    void getActiveQuiz_HidesCorrectOptionForStudent() {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(quizRepository.findFirstByRoomIdAndQuizStatusOrderByCreatedAtDesc(1L, "ACTIVE"))
                .thenReturn(Optional.of(activeQuiz));

        // For student (userId = 20L)
        Optional<LiveQuizResponse> studentView = liveQuizService.getActiveQuiz(1L, 20L);
        assertTrue(studentView.isPresent());
        assertNull(studentView.get().getCorrectOption());

        // For host (userId = 10L)
        Optional<LiveQuizResponse> hostView = liveQuizService.getActiveQuiz(1L, 10L);
        assertTrue(hostView.isPresent());
        assertEquals("C", hostView.get().getCorrectOption());
    }

    @Test
    @DisplayName("closeQuiz - Successfully closes active quiz and resets room activeFeature")
    void closeQuiz_Success() {
        when(liveRoomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(quizRepository.findById(50L)).thenReturn(Optional.of(activeQuiz));
        when(answerRepository.countByQuizIdAndChosenOption(50L, "A")).thenReturn(0L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "B")).thenReturn(0L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "C")).thenReturn(1L);
        when(answerRepository.countByQuizIdAndChosenOption(50L, "D")).thenReturn(0L);

        LiveQuizPollResultResponse result = liveQuizService.closeQuiz(1L, 50L, 10L);

        assertNotNull(result);
        assertEquals("CLOSED", activeQuiz.getQuizStatus());
        assertEquals("NONE", room.getActiveFeature());
        verify(quizRepository).save(activeQuiz);
        verify(liveRoomRepository).save(room);
    }
}
