package com.phungvanlong.trektoeic.attendance.service.impl;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.attendance.repository.TeachingShiftRepository;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeachingShiftSyncService {

    private final TeachingShiftRepository shiftRepository;
    private final CampusRepository campusRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void syncIfAbsent(ScheduledSession session, Long teacherId) {
        if (shiftRepository.existsByClassSessionIdAndIsDeletedFalse(session.getId())) {
            return;
        }

        if (session.getTeacher() == null) {
            log.warn("Cannot auto-sync TeachingShift for session id={}: No assigned teacher", session.getId());
            return;
        }

        CampusEntity campus = resolveCampus(session);
        if (campus == null) {
            log.warn("Cannot auto-sync TeachingShift for session id={}: No active campus found", session.getId());
            return;
        }

        String roomName = session.getClassroom() != null && session.getClassroom().getCode() != null
            ? session.getClassroom().getCode()
            : "Phòng học";
        String shiftCode = String.format("SFT-%s-%d-%d",
            session.getSessionDate().format(DateTimeFormatter.BASIC_ISO_DATE),
            teacherId,
            session.getId());

        TeachingShift shift = TeachingShift.builder()
            .shiftCode(shiftCode)
            .classSession(session)
            .teacher(session.getTeacher())
            .campus(campus)
            .roomName(roomName)
            .scheduledStartTime(LocalDateTime.of(session.getSessionDate(), session.getStartTime()))
            .scheduledEndTime(LocalDateTime.of(session.getSessionDate(), session.getEndTime()))
            .shiftType(ShiftType.OFFLINE)
            .shiftStatus(ShiftStatus.SCHEDULED)
            .isDeleted(false)
            .build();

        shiftRepository.saveAndFlush(shift);
        log.info("Auto-synced TeachingShift code={} for session id={}", shiftCode, session.getId());
    }

    private CampusEntity resolveCampus(ScheduledSession session) {
        if (session.getClassroom() != null && session.getClassroom().getCampus() != null) {
            CampusEntity campus = campusRepository
                .findByCodeAndIsDeletedFalse(session.getClassroom().getCampus())
                .orElse(null);
            if (campus != null) {
                return campus;
            }
        }
        return campusRepository.findByIsDeletedFalseOrderByNameAsc().stream().findFirst().orElse(null);
    }
}
