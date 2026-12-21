package com.phungvanlong.trektoeic.live.mapper;

import com.phungvanlong.trektoeic.live.dto.response.ChatMessageResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamLeaderboardResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveExamSessionResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveParticipantAuditItemResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizAnswerResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizPollResultResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveQuizResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveRoomStateResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveSessionSummaryResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveTokenResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomParticipantResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.live.dto.response.WhiteboardStateResponse;
import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuiz;
import com.phungvanlong.trektoeic.live.entity.LiveToeicQuizAnswer;
import com.phungvanlong.trektoeic.live.entity.RoomChatMessage;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.entity.RoomRecording;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Converts live domain objects and calculated values to API response DTOs.
 */
@Component
public class LiveMapper {

    public RoomParticipantResponse toParticipantResponse(RoomParticipant participant, UserProfile profile) {
        return RoomParticipantResponse.builder()
            .id(participant.getId())
            .userId(participant.getUserId())
            .fullName(profile != null ? profile.getFullName() : "User " + participant.getUserId())
            .avatarUrl(profile != null ? profile.getAvatarUrl() : null)
            .role(participant.getRole())
            .firstJoinTime(participant.getFirstJoinTime())
            .lastLeaveTime(participant.getLastLeaveTime())
            .totalDurationSeconds(participant.getTotalDurationSeconds())
            .attendanceStatus(participant.getAttendanceStatus())
            .note(participant.getNote())
            .build();
    }

    public LiveRoomStateResponse toRoomStateResponse(LiveRoom room, String hostName,
                                                     List<RoomParticipantResponse> participants) {
        return LiveRoomStateResponse.builder().id(room.getId()).sessionId(room.getSessionId())
            .livekitRoomName(room.getLivekitRoomName()).hostUserId(room.getHostUserId()).hostName(hostName)
            .isLocked(room.getIsLocked()).isRecording(room.getIsRecording())
            .activeFeature(room.getActiveFeature()).participants(participants).build();
    }

    public ChatMessageResponse toChatMessageResponse(RoomChatMessage message) {
        return ChatMessageResponse.builder().id(message.getId()).roomId(message.getRoomId())
            .senderId(message.getSenderId()).senderName(message.getSenderName())
            .messageType(message.getMessageType()).content(message.getContent())
            .attachmentUrl(message.getAttachmentUrl()).sentAt(message.getSentAt()).build();
    }

    public WhiteboardStateResponse toWhiteboardStateResponse(Long roomId, List<String> strokes) {
        return WhiteboardStateResponse.builder().roomId(roomId).strokes(strokes).build();
    }

    public LiveParticipantAuditItemResponse toParticipantAuditResponse(Long id, Long userId, String fullName,
                                                                       String email, String role, RoomParticipant participant, String status) {
        return LiveParticipantAuditItemResponse.builder().id(id).userId(userId).fullName(fullName).email(email)
            .role(role).firstJoinTime(participant != null ? participant.getFirstJoinTime() : null)
            .lastLeaveTime(participant != null ? participant.getLastLeaveTime() : null)
            .totalDurationSeconds(participant != null ? participant.getTotalDurationSeconds() : 0)
            .attendanceStatus(status).note(participant != null ? participant.getNote() : null).build();
    }

    public LiveSessionSummaryResponse toSessionSummaryResponse(Long sessionId, Long roomId, ScheduledSession session,
                                                               String teacherName, boolean recording, int totalEnrolled, int presentCount, int lateCount,
                                                               int leftEarlyCount, int absentCount, double attendanceRate,
                                                               List<LiveParticipantAuditItemResponse> participants, List<RoomRecordingResponse> recordings) {
        return LiveSessionSummaryResponse.builder().sessionId(sessionId).roomId(roomId)
            .sessionNumber(session.getSessionNumber())
            .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
            .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : "")
            .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : "")
            .sessionDate(session.getSessionDate()).startTime(session.getStartTime()).endTime(session.getEndTime())
            .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
            .teacherName(teacherName).sessionStatus(session.getStatus().name()).isRecording(recording)
            .totalEnrolled(totalEnrolled).presentCount(presentCount).lateCount(lateCount)
            .leftEarlyCount(leftEarlyCount).absentCount(absentCount).attendanceRate(attendanceRate)
            .participants(participants).recordings(recordings).build();
    }

    public LiveParticipantAuditItemResponse toParticipantAuditResponse(RoomParticipant participant,
                                                                       String fullName, String email) {
        return toParticipantAuditResponse(participant.getId(), participant.getUserId(), fullName, email,
            participant.getRole(), participant, participant.getAttendanceStatus());
    }

    public RoomRecordingResponse toRecordingResponse(RoomRecording recording) {
        return RoomRecordingResponse.builder().id(recording.getId()).roomId(recording.getRoomId())
            .fileName(recording.getFileName()).fileUrl(recording.getFileUrl())
            .fileSizeBytes(recording.getFileSizeBytes()).durationSeconds(recording.getDurationSeconds())
            .status(recording.getStatus()).createdAt(recording.getCreatedAt()).build();
    }

    public ScheduledSessionResponse toScheduledSessionResponse(ScheduledSession session, String teacherName) {
        return ScheduledSessionResponse.builder().id(session.getId())
            .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
            .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : null)
            .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : null)
            .learningFormat(session.getCourseClass() != null ? session.getCourseClass().getLearningFormat() : null)
            .sessionNumber(session.getSessionNumber()).sessionDate(session.getSessionDate())
            .startTime(session.getStartTime()).endTime(session.getEndTime())
            .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
            .teacherName(teacherName).sessionType(session.getSessionType()).status(session.getStatus())
            .livekitRoomName(session.getLivekitRoomName()).note(session.getNote()).build();
    }

    public LiveQuizAnswerResponse toQuizAnswerResponse(LiveToeicQuizAnswer answer, LocalDateTime fallbackTime) {
        return LiveQuizAnswerResponse.builder().id(answer.getId()).quizId(answer.getQuizId())
            .studentId(answer.getStudentId()).chosenOption(answer.getChosenOption())
            .isCorrect(answer.getIsCorrect())
            .answeredAt(answer.getAnsweredAt() != null ? answer.getAnsweredAt() : fallbackTime).build();
    }

    public LiveQuizPollResultResponse toQuizPollResultResponse(LiveToeicQuiz quiz, Long roomId,
                                                               long countA, long countB, long countC, long countD,
                                                               double percentA, double percentB, double percentC, double percentD) {
        return LiveQuizPollResultResponse.builder().quizId(quiz.getId()).roomId(roomId)
            .totalAnswers(countA + countB + countC + countD).countA(countA).countB(countB)
            .countC(countC).countD(countD).percentA(percentA).percentB(percentB)
            .percentC(percentC).percentD(percentD).correctOption(quiz.getCorrectOption())
            .quizStatus(quiz.getQuizStatus()).build();
    }

    public LiveQuizResponse toQuizResponse(LiveToeicQuiz quiz, boolean revealCorrectOption, long totalAnswers) {
        return LiveQuizResponse.builder().id(quiz.getId()).roomId(quiz.getRoomId()).partNumber(quiz.getPartNumber())
            .questionText(quiz.getQuestionText()).audioUrl(quiz.getAudioUrl()).optionA(quiz.getOptionA())
            .optionB(quiz.getOptionB()).optionC(quiz.getOptionC()).optionD(quiz.getOptionD())
            .correctOption(revealCorrectOption ? quiz.getCorrectOption() : null)
            .quizStatus(quiz.getQuizStatus()).createdAt(quiz.getCreatedAt()).totalAnswers(totalAnswers).build();
    }

    public LiveTokenResponse toTokenResponse(String token, String livekitUrl, String roomName, boolean isHost,
                                             String participantIdentity, String participantName) {
        return LiveTokenResponse.builder().token(token).livekitUrl(livekitUrl).roomName(roomName).isHost(isHost)
            .participantIdentity(participantIdentity).participantName(participantName).build();
    }

    public LiveExamLeaderboardResponse.Entry toLeaderboardEntry(int totalQuestions, int correct,
                                                                double accuracyPercentage, int timeSpentSeconds, String studentName) {
        return LiveExamLeaderboardResponse.Entry.builder().studentName(studentName).totalCorrect(correct)
            .totalQuestions(totalQuestions).accuracyPercentage(accuracyPercentage)
            .timeSpentSeconds(timeSpentSeconds).build();
    }

    public LiveExamLeaderboardResponse toLeaderboardResponse(Long sessionId,
                                                             List<LiveExamLeaderboardResponse.Entry> entries) {
        return LiveExamLeaderboardResponse.builder().sessionId(sessionId).completedCount(entries.size())
            .entries(entries).build();
    }

    public LiveExamSessionResponse toLiveExamSessionResponse(LiveExamSession session, String title,
                                                             List<Integer> parts, Long attemptId, String attemptStatus) {
        return LiveExamSessionResponse.builder().id(session.getId()).roomId(session.getRoomId())
            .testId(session.getTestId()).testTitle(title).mode(session.getMode()).parts(parts)
            .startedAt(session.getStartedAt()).deadlineAt(session.getDeadlineAt()).status(session.getStatus())
            .myAttemptId(attemptId).myAttemptStatus(attemptStatus).build();
    }
}
