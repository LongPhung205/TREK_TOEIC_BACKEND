package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.live.dto.request.CreateLiveExamSessionRequest;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamLeaderboardResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamSessionResponse;
import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.repository.LiveExamSessionRepository;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class LiveExamService {
    private final LiveRoomRepository roomRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final LiveExamSessionRepository sessionRepository;
    private final RoomParticipantRepository participantRepository;
    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final ExamAttemptRepository attemptRepository;
    private final StudentExamService studentExamService;

    @Transactional
    public LiveExamSessionResponse launch(Long roomId, CreateLiveExamSessionRequest request) {
        Long userId = requireUser();
        LiveRoom room = getRoom(roomId);
        if (!isRoomHostOrAdmin(room, userId)) throw new AppException(ErrorCode.ACCESS_DENIED);
        if (request.getMode() != AttemptMode.FULL_TEST && request.getMode() != AttemptMode.PRACTICE_PART) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }

        ToeicTest test = testRepository.findById(request.getTestId())
                .filter(candidate -> !candidate.isDeleted() && candidate.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        List<TestQuestion> allQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(test.getId());
        List<Integer> parts = request.getMode() == AttemptMode.PRACTICE_PART
                ? normalizeParts(request.getParts()) : List.of();
        if (request.getMode() == AttemptMode.PRACTICE_PART && parts.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        List<TestQuestion> selectedQuestions = request.getMode() == AttemptMode.PRACTICE_PART
                ? allQuestions.stream().filter(q -> parts.contains((int) q.getQuestion().getPartNumber())).toList()
                : allQuestions;
        if (selectedQuestions.isEmpty()) throw new AppException(ErrorCode.QUESTION_NOT_FOUND);

        sessionRepository.findFirstByRoomIdAndStatusOrderByStartedAtDesc(roomId, "ACTIVE")
                .ifPresent(previous -> previous.setStatus("COMPLETED"));

        LocalDateTime startedAt = LocalDateTime.now();
        int durationSeconds = request.getMode() == AttemptMode.FULL_TEST
                ? (test.getDurationMinutes() != null ? test.getDurationMinutes() : 120) * 60
                : Math.max(300, selectedQuestions.size() * 60);
        LiveExamSession session = sessionRepository.save(LiveExamSession.builder()
                .roomId(roomId)
                .testId(test.getId())
                .createdBy(userId)
                .mode(request.getMode())
                .parts(parts.isEmpty() ? null : parts.stream().map(String::valueOf).collect(Collectors.joining(",")))
                .startedAt(startedAt)
                .deadlineAt(startedAt.plusSeconds(durationSeconds))
                .status("ACTIVE")
                .build());
        room.setActiveFeature("QUIZ");
        roomRepository.save(room);
        return toResponse(session, test.getTitle(), userId);
    }

    @Transactional
    public LiveExamSessionResponse getActive(Long roomId) {
        Long userId = requireUser();
        LiveRoom room = getRoom(roomId);
        assertRoomMember(room, userId);
        LiveExamSession session = sessionRepository.findFirstByRoomIdOrderByStartedAtDesc(roomId)
                .orElse(null);
        if (session == null) return null;
        if ("ACTIVE".equals(session.getStatus()) && !LocalDateTime.now().isBefore(session.getDeadlineAt())) {
            session.setStatus("COMPLETED");
        }
        String title = testRepository.findById(session.getTestId()).map(ToeicTest::getTitle).orElse("");
        return toResponse(session, title, userId);
    }

    @Transactional
    public AttemptStartResponse start(Long roomId, Long sessionId) {
        Long userId = requireUser();
        LiveRoom room = getRoom(roomId);
        assertRoomMember(room, userId);
        if (!isRoomHostOrAdmin(room, userId)) {
            boolean isStudent = participantRepository.findByRoomIdAndUserId(roomId, userId)
                    .map(participant -> "STUDENT".equalsIgnoreCase(participant.getRole()))
                    .orElse(false);
            if (!isStudent) throw new AppException(ErrorCode.ACCESS_DENIED);
        }
        LiveExamSession session = sessionRepository.findById(sessionId)
                .filter(candidate -> candidate.getRoomId().equals(roomId))
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));
        return studentExamService.startLiveExamAttempt(session);
    }

    @Transactional
    public LiveExamSessionResponse cancel(Long roomId, Long sessionId) {
        Long userId = requireUser();
        LiveRoom room = getRoom(roomId);
        if (!isRoomHostOrAdmin(room, userId)) throw new AppException(ErrorCode.ACCESS_DENIED);
        LiveExamSession session = sessionRepository.findById(sessionId)
                .filter(candidate -> candidate.getRoomId().equals(roomId))
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));
        if (!"ACTIVE".equals(session.getStatus()) || !LocalDateTime.now().isBefore(session.getDeadlineAt())) {
            throw new AppException(ErrorCode.LIVE_QUIZ_NOT_ACTIVE);
        }
        if (!attemptRepository.findByLiveExamSessionIdAndStatusOrderBySubmittedAtAsc(sessionId, AttemptStatus.COMPLETED).isEmpty()) {
            throw new AppException(ErrorCode.LIVE_EXAM_ALREADY_SUBMITTED);
        }

        attemptRepository.findByLiveExamSessionIdAndStatusOrderBySubmittedAtAsc(sessionId, AttemptStatus.IN_PROGRESS)
                .forEach(attempt -> attempt.setStatus(AttemptStatus.ABANDONED));
        session.setStatus("CANCELLED");
        String title = testRepository.findById(session.getTestId()).map(ToeicTest::getTitle).orElse("");
        return toResponse(session, title, userId);
    }

    @Transactional(readOnly = true)
    public LiveExamLeaderboardResponse leaderboard(Long roomId, Long sessionId) {
        Long userId = requireUser();
        LiveRoom room = getRoom(roomId);
        assertRoomMember(room, userId);
        LiveExamSession session = sessionRepository.findById(sessionId)
                .filter(candidate -> candidate.getRoomId().equals(roomId))
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_QUIZ_NOT_FOUND));
        List<LiveExamLeaderboardResponse.Entry> entries = attemptRepository
                .findByLiveExamSessionIdAndStatusOrderBySubmittedAtAsc(sessionId, AttemptStatus.COMPLETED)
                .stream()
                .map(this::toEntry)
                .sorted(Comparator.comparingDouble(LiveExamLeaderboardResponse.Entry::getAccuracyPercentage).reversed()
                        .thenComparingInt(LiveExamLeaderboardResponse.Entry::getTimeSpentSeconds)
                        .thenComparing(LiveExamLeaderboardResponse.Entry::getStudentName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<LiveExamLeaderboardResponse.Entry> ranked = IntStream.range(0, entries.size())
                .mapToObj(index -> {
                    LiveExamLeaderboardResponse.Entry entry = entries.get(index);
                    entry.setRank(index + 1);
                    return entry;
                }).toList();
        return LiveExamLeaderboardResponse.builder()
                .sessionId(sessionId)
                .completedCount(ranked.size())
                .entries(ranked)
                .build();
    }

    private LiveExamLeaderboardResponse.Entry toEntry(ExamAttempt attempt) {
        int totalQuestions = attempt.getAnswers() == null ? 0 : attempt.getAnswers().size();
        int correct = (attempt.getListeningCorrect() == null ? 0 : attempt.getListeningCorrect())
                + (attempt.getReadingCorrect() == null ? 0 : attempt.getReadingCorrect());
        if (totalQuestions == 0 && attempt.getPracticeQuestionIds() != null) {
            totalQuestions = (int) Arrays.stream(attempt.getPracticeQuestionIds().split(",")).filter(s -> !s.isBlank()).count();
        }
        if (totalQuestions == 0) totalQuestions = 200;
        String name = attempt.getAccount().getUserProfile() != null
                ? attempt.getAccount().getUserProfile().getFullName() : "Học viên";
        return LiveExamLeaderboardResponse.Entry.builder()
                .studentName(name)
                .totalCorrect(correct)
                .totalQuestions(totalQuestions)
                .accuracyPercentage(totalQuestions == 0 ? 0 : Math.round(correct * 10000.0 / totalQuestions) / 100.0)
                .timeSpentSeconds(attempt.getTimeSpentSeconds() == null ? 0 : attempt.getTimeSpentSeconds())
                .build();
    }

    private List<Integer> normalizeParts(List<Integer> requested) {
        if (requested == null || requested.isEmpty() || requested.stream().anyMatch(part -> part == null || part < 1 || part > 7)) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        return requested.stream().distinct().sorted().toList();
    }

    private LiveExamSessionResponse toResponse(LiveExamSession session, String title, Long userId) {
        List<Integer> parts = session.getParts() == null || session.getParts().isBlank() ? List.of()
                : Arrays.stream(session.getParts().split(",")).map(Integer::parseInt).toList();
        ExamAttempt myAttempt = attemptRepository.findByLiveExamSessionIdAndAccountId(session.getId(), userId).orElse(null);
        return LiveExamSessionResponse.builder().id(session.getId()).roomId(session.getRoomId())
                .testId(session.getTestId()).testTitle(title).mode(session.getMode()).parts(parts)
                .startedAt(session.getStartedAt()).deadlineAt(session.getDeadlineAt()).status(session.getStatus())
                .myAttemptId(myAttempt == null ? null : myAttempt.getId())
                .myAttemptStatus(myAttempt == null ? null : myAttempt.getStatus().name()).build();
    }

    private LiveRoom getRoom(Long roomId) {
        return roomRepository.findById(roomId).orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));
    }

    private void assertRoomMember(LiveRoom room, Long userId) {
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        if (principal == null || (principal.getRole() != RoleType.ADMIN
                && principal.getRole() != RoleType.TEACHER && principal.getRole() != RoleType.STUDENT)
                || (!isRoomHostOrAdmin(room, userId)
                && !participantRepository.existsByRoomIdAndUserId(room.getId(), userId))) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
    }

    private boolean isRoomHostOrAdmin(LiveRoom room, Long userId) {
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        if (principal == null) return false;
        if (principal.getRole() == RoleType.ADMIN) return true;
        if (principal.getRole() != RoleType.TEACHER) return false;
        if (room.getHostUserId().equals(userId)) return true;
        return scheduledSessionRepository.findById(room.getSessionId())
                .map(session -> (session.getTeacher() != null && userId.equals(session.getTeacher().getId()))
                        || (session.getOriginalTeacher() != null && userId.equals(session.getOriginalTeacher().getId())))
                .orElse(false);
    }

    private Long requireUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) throw new AppException(ErrorCode.UNAUTHORIZED);
        return userId;
    }
}
