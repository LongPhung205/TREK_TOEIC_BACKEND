package com.phungvanlong.trektoeic.student.dto;

import com.phungvanlong.trektoeic.live.dto.response.RoomRecordingResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import lombok.Builder;
import lombok.Value;
import java.util.List;

@Value
@Builder
public class StudentClassResponse {
    Long classId;
    String classCode;
    String className;
    String courseName;
    String learningFormat;
    List<Lesson> lessons;
    List<Session> sessions;

    @Value @Builder
    public static class Lesson {
        Long id;
        Integer sessionOrder;
        String title;
        String targetSkills;
        String content;
        String materialsUrl;
        String audioMaterialsUrl;
    }

    @Value @Builder
    public static class Session {
        ScheduledSessionResponse session;
        boolean roomOpen;
        String attendanceStatus;
        List<RoomRecordingResponse> recordings;
    }
}
