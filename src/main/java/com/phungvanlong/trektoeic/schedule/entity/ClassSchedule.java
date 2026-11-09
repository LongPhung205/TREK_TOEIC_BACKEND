package com.phungvanlong.trektoeic.schedule.entity;

import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

/**
 * Weekly recurring schedule template for a course class.
 * dayOfWeek: 2 (Monday) .. 8 (Sunday).
 */
@Entity
@Table(name = "class_schedules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassSchedule extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private CourseClass courseClass;

    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_classroom_id")
    private Classroom defaultClassroom;
}
