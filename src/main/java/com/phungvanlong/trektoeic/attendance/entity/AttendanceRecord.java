package com.phungvanlong.trektoeic.attendance.entity;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.enums.GpsStatus;
import com.phungvanlong.trektoeic.attendance.enums.NetworkStatus;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance_records",
        indexes = {
                @Index(name = "idx_att_rec_teacher_id", columnList = "teacher_id"),
                @Index(name = "idx_att_rec_shift_id", columnList = "shift_id"),
                @Index(name = "idx_att_rec_check_in_time", columnList = "check_in_time"),
                @Index(name = "idx_att_rec_status", columnList = "attendance_status"),
                @Index(name = "idx_att_rec_campus_date", columnList = "campus_id, check_in_time")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRecord extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false, unique = true)
    private TeachingShift shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Account teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campus_id", nullable = false)
    private CampusEntity campus;

    // Check-in
    @Column(name = "check_in_time")
    private LocalDateTime checkInTime;

    @Column(name = "check_in_lat", precision = 10, scale = 8)
    private Double checkInLat;

    @Column(name = "check_in_lng", precision = 11, scale = 8)
    private Double checkInLng;

    @Column(name = "check_in_distance_meters", precision = 8, scale = 2)
    private Double checkInDistanceMeters;

    @Column(name = "check_in_ip", length = 45)
    private String checkInIp;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "check_in_credential_id")
    private WebAuthnCredential checkInCredential;

    @Column(name = "check_in_user_verified", nullable = false)
    @Builder.Default
    private boolean checkInUserVerified = false;

    // Check-out
    @Column(name = "check_out_time")
    private LocalDateTime checkOutTime;

    @Column(name = "check_out_lat", precision = 10, scale = 8)
    private Double checkOutLat;

    @Column(name = "check_out_lng", precision = 11, scale = 8)
    private Double checkOutLng;

    @Column(name = "check_out_distance_meters", precision = 8, scale = 2)
    private Double checkOutDistanceMeters;

    @Column(name = "check_out_ip", length = 45)
    private String checkOutIp;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "check_out_credential_id")
    private WebAuthnCredential checkOutCredential;

    // 5-Layer Statuses
    @Enumerated(EnumType.STRING)
    @Column(name = "gps_status", nullable = false, length = 20)
    @Builder.Default
    private GpsStatus gpsStatus = GpsStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "network_status", nullable = false, length = 20)
    @Builder.Default
    private NetworkStatus networkStatus = NetworkStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_status", nullable = false, length = 30)
    @Builder.Default
    private AttendanceRecordStatus attendanceStatus = AttendanceRecordStatus.PENDING;

    @Column(name = "actual_teaching_hours", nullable = false, precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal actualTeachingHours = BigDecimal.ZERO;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;
}
