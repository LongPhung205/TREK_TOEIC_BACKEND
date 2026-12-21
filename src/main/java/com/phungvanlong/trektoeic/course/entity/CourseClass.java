package com.phungvanlong.trektoeic.course.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.CascadeType;
import com.phungvanlong.trektoeic.schedule.entity.ClassSchedule;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;

import java.util.List;
import java.util.ArrayList;

/**
 * Specific scheduled class of a course.
 */
@Entity
@Table(name = "course_class")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseClass extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "teacher_id")
    private Long teacherId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", insertable = false, updatable = false)
    private Account teacher;

    @Column(name = "class_code", nullable = false, unique = true, length = 50)
    private String classCode;

    @Column(name = "class_name", nullable = false, length = 150)
    private String className;

    @Column(name = "class_name_en", length = 150)
    private String classNameEn;

    @Enumerated(EnumType.STRING)
    @Column(name = "learning_format", nullable = false, length = 20)
    @Builder.Default
    private LearningFormat learningFormat = LearningFormat.ONLINE;

    @Column(name = "schedule_text", nullable = false, length = 100)
    private String scheduleText;

    @Column(name = "room_or_link", length = 255)
    private String roomOrLink;

    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Column(name = "curriculum_file_name", length = 255)
    private String curriculumFileName;

    @Column(name = "curriculum_file_url", length = 1000)
    private String curriculumFileUrl;

    @Column(name = "curriculum_file_size")
    private Long curriculumFileSize;

    @Column(name = "curriculum_file_updated_at")
    private LocalDateTime curriculumFileUpdatedAt;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "max_students", nullable = false)
    @Builder.Default
    private Integer maxStudents = 25;

    @Column(name = "current_students", nullable = false)
    @Builder.Default
    private Integer currentStudents = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ClassStatus status = ClassStatus.OPEN;

    @OneToMany(mappedBy = "courseClass", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ClassSchedule> schedules = new ArrayList<>();

    @OneToMany(mappedBy = "courseClass")
    @Builder.Default
    private List<ScheduledSession> sessions = new ArrayList<>();
}
