package com.phungvanlong.trektoeic.attendance.entity;

import lombok.*;
import jakarta.persistence.*;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;

import java.time.LocalDateTime;

@Entity
@Table(name = "teaching_shifts",
        indexes = {
                @Index(name = "idx_shift_teacher_id", columnList = "teacher_id"),
                @Index(name = "idx_shift_campus_id", columnList = "campus_id"),
                @Index(name = "idx_shift_scheduled_start", columnList = "scheduled_start_time"),
                @Index(name = "idx_shift_status", columnList = "shift_status"),
                @Index(name = "idx_shift_code", columnList = "shift_code")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeachingShift extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shift_code", nullable = false, unique = true, length = 50)
    private String shiftCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_session_id")
    private ScheduledSession classSession;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Account teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campus_id", nullable = false)
    private CampusEntity campus;

    @Column(name = "room_name", nullable = false, length = 50)
    @Builder.Default
    private String roomName = "";

    @Column(name = "scheduled_start_time", nullable = false)
    private LocalDateTime scheduledStartTime;

    @Column(name = "scheduled_end_time", nullable = false)
    private LocalDateTime scheduledEndTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, length = 30)
    @Builder.Default
    private ShiftType shiftType = ShiftType.OFFLINE;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_status", nullable = false, length = 30)
    @Builder.Default
    private ShiftStatus shiftStatus = ShiftStatus.SCHEDULED;

    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private boolean isDeleted = false;
}
