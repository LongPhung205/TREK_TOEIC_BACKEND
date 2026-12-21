package com.phungvanlong.trektoeic.course.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;

/**
 * Detailed syllabus lesson and session plan for a training course (e.g. 24 sessions).
 */
@Entity
@Table(
    name = "course_curriculums",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_course_session_order", columnNames = {"course_id", "session_order"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CurriculumLesson extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "session_order", nullable = false)
    private Integer sessionOrder;

    @Column(name = "lesson_title", nullable = false, length = 255)
    private String lessonTitle;

    @Column(name = "target_skills", nullable = false, length = 100)
    private String targetSkills;

    @Column(name = "lesson_content", columnDefinition = "TEXT")
    private String lessonContent;

    @Column(name = "materials_url", length = 500)
    private String materialsUrl;

    @Column(name = "audio_materials_url", length = 500)
    private String audioMaterialsUrl;
}

