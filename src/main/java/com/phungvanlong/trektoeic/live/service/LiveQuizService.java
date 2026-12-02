package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.live.dto.request.CreateLiveQuizRequest;
import com.phungvanlong.trektoeic.live.dto.request.SubmitQuizAnswerRequest;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizAnswerResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizPollResultResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuiz;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuizAnswer;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.LiveToeicQuizAnswerRepository;
import com.phungvanlong.trektoeic.live.repository.LiveToeicQuizRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class LiveQuizService {

    private final LiveRoomRepository liveRoomRepository;
    private final LiveToeicQuizRepository quizRepository;
    private final LiveToeicQuizAnswerRepository answerRepository;

    public LiveQuizService(LiveRoomRepository liveRoomRepository,
                           LiveToeicQuizRepository quizRepository,
                           LiveToeicQuizAnswerRepository answerRepository) {
        this.liveRoomRepository = liveRoomRepository;
        this.quizRepository = quizRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional
    public LiveQuizResponse createQuiz(Long roomId, Long teacherId, CreateLiveQuizRequest request) {
        LiveRoom room = liveRoomRepository.findById(roomId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!room.getHostUserId().equals(teacherId)) {
            log.warn("User {} attempted to create quiz in room {} without host permission", teacherId, roomId);
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        // Close any currently active quizzes in this room
        List<LiveToeicQuiz> existingQuizzes = quizRepository.findByRoomIdOrderByCreatedAtDesc(roomId);
        for (LiveToeicQuiz q : existingQuizzes) {
            if ("ACTIVE".equalsIgnoreCase(q.getQuizStatus())) {
                q.setQuizStatus("CLOSED");
                quizRepository.save(q);
            }
        }

        room.setActiveFeature("QUIZ");
        liveRoomRepository.save(room);

        LiveToeicQuiz quiz = LiveToeicQuiz.builder()
                .roomId(roomId)
                .partNumber(request.getPartNumber() != null ? request.getPartNumber() : (short) 1)
                .questionText(request.getQuestionText())
                .audioUrl(request.getAudioUrl())
                .optionA(request.getOptionA())
                .optionB(request.getOptionB())
                .optionC(request.getOptionC())
                .optionD(request.getOptionD())
                .correctOption(request.getCorrectOption().toUpperCase())
                .quizStatus("ACTIVE")
                .build();

        LiveToeicQuiz saved = quizRepository.save(quiz);
        log.info("Created active TOEIC quiz {} for room {}", saved.getId(), roomId);

        return toQuizResponse(saved, true);
    }

    @Transactional
    public LiveQuizAnswerResponse submitAnswer(Long roomId, Long quizId, Long studentId, SubmitQuizAnswerRequest request) {
        LiveToeicQuiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));

        if (!quiz.getRoomId().equals(roomId)) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND);
        }

        if (!"ACTIVE".equalsIgnoreCase(quiz.getQuizStatus())) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_ACTIVE);
        }

        String chosen = request.getChosenOption().trim().toUpperCase();
        boolean isCorrect = chosen.equalsIgnoreCase(quiz.getCorrectOption());

        LiveToeicQuizAnswer answer = answerRepository.findByQuizIdAndStudentId(quizId, studentId)
                .orElseGet(() -> LiveToeicQuizAnswer.builder()
                        .quizId(quizId)
                        .studentId(studentId)
                        .build());

        answer.setChosenOption(chosen);
        answer.setIsCorrect(isCorrect);

        LiveToeicQuizAnswer saved = answerRepository.save(answer);
        log.info("Student {} submitted answer {} for quiz {} in room {} (isCorrect: {})",
                studentId, chosen, quizId, roomId, isCorrect);

        return LiveQuizAnswerResponse.builder()
                .id(saved.getId())
                .quizId(saved.getQuizId())
                .studentId(saved.getStudentId())
                .chosenOption(saved.getChosenOption())
                .isCorrect(saved.getIsCorrect())
                .answeredAt(saved.getAnsweredAt() != null ? saved.getAnsweredAt() : LocalDateTime.now())
                .build();
    }

    @Transactional(readOnly = true)
    public LiveQuizPollResultResponse getPollResults(Long roomId, Long quizId) {
        LiveToeicQuiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));

        if (!quiz.getRoomId().equals(roomId)) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND);
        }

        long countA = answerRepository.countByQuizIdAndChosenOption(quizId, "A");
        long countB = answerRepository.countByQuizIdAndChosenOption(quizId, "B");
        long countC = answerRepository.countByQuizIdAndChosenOption(quizId, "C");
        long countD = answerRepository.countByQuizIdAndChosenOption(quizId, "D");
        long total = countA + countB + countC + countD;

        double percentA = total > 0 ? Math.round((double) countA / total * 1000.0) / 10.0 : 0.0;
        double percentB = total > 0 ? Math.round((double) countB / total * 1000.0) / 10.0 : 0.0;
        double percentC = total > 0 ? Math.round((double) countC / total * 1000.0) / 10.0 : 0.0;
        double percentD = total > 0 ? Math.round((double) countD / total * 1000.0) / 10.0 : 0.0;

        return LiveQuizPollResultResponse.builder()
                .quizId(quizId)
                .roomId(roomId)
                .totalAnswers(total)
                .countA(countA)
                .countB(countB)
                .countC(countC)
                .countD(countD)
                .percentA(percentA)
                .percentB(percentB)
                .percentC(percentC)
                .percentD(percentD)
                .correctOption(quiz.getCorrectOption())
                .quizStatus(quiz.getQuizStatus())
                .build();
    }

    @Transactional(readOnly = true)
    public Optional<LiveQuizResponse> getActiveQuiz(Long roomId, Long currentUserId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        boolean isHost = room.getHostUserId().equals(currentUserId);
        return quizRepository.findFirstByRoomIdAndQuizStatusOrderByCreatedAtDesc(roomId, "ACTIVE")
                .map(quiz -> toQuizResponse(quiz, isHost));
    }

    @Transactional
    public LiveQuizPollResultResponse closeQuiz(Long roomId, Long quizId, Long teacherId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        if (!room.getHostUserId().equals(teacherId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        LiveToeicQuiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));

        if (!quiz.getRoomId().equals(roomId)) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND);
        }

        quiz.setQuizStatus("CLOSED");
        quizRepository.save(quiz);

        room.setActiveFeature("NONE");
        liveRoomRepository.save(room);

        log.info("Closed TOEIC quiz {} for room {}", quizId, roomId);
        return getPollResults(roomId, quizId);
    }

    private LiveQuizResponse toQuizResponse(LiveToeicQuiz quiz, boolean revealCorrectOption) {
        long totalAnswers = answerRepository.countByQuizId(quiz.getId());
        return LiveQuizResponse.builder()
                .id(quiz.getId())
                .roomId(quiz.getRoomId())
                .partNumber(quiz.getPartNumber())
                .questionText(quiz.getQuestionText())
                .audioUrl(quiz.getAudioUrl())
                .optionA(quiz.getOptionA())
                .optionB(quiz.getOptionB())
                .optionC(quiz.getOptionC())
                .optionD(quiz.getOptionD())
                .correctOption(revealCorrectOption ? quiz.getCorrectOption() : null)
                .quizStatus(quiz.getQuizStatus())
                .createdAt(quiz.getCreatedAt())
                .totalAnswers(totalAnswers)
                .build();
    }
}
