package com.phungvanlong.trektoeic.teacher.entity;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentStatus;
import com.phungvanlong.trektoeic.teacher.enums.AssignmentType;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Homework and practice assignment given to a class session.
 */
@Entity
@Table(name = "homework_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeworkAssignment extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private CourseClass courseClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Account teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curriculum_id")
    private CurriculumLesson curriculumLesson;

    @Column(name = "session_order")
    private Integer sessionOrder;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "assignment_type", nullable = false, length = 30)
    @Builder.Default
    private AssignmentType assignmentType = AssignmentType.TOEIC_PRACTICE;

    @Column(name = "test_id")
    private Long testId;

    @ElementCollection
    @CollectionTable(name = "homework_assignment_test_parts", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "selection_order")
    @Builder.Default
    private List<HomeworkTestPart> testParts = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "homework_assignment_questions", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "selection_order")
    @Column(name = "question_id", nullable = false)
    @Builder.Default
    private List<Long> questionIds = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "homework_assignment_attachments", joinColumns = @JoinColumn(name = "assignment_id"))
    @OrderColumn(name = "selection_order")
    @Builder.Default
    private List<HomeworkAttachment> attachments = new ArrayList<>();

    @Column(name = "due_date", nullable = false)
    private LocalDateTime dueDate;

    @Column(name = "allow_late_submission", nullable = false)
    @Builder.Default
    private Boolean allowLateSubmission = true;

    @Column(name = "max_score", nullable = false)
    @Builder.Default
    private Integer maxScore = 100;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private AssignmentStatus status = AssignmentStatus.PUBLISHED;

    @OneToMany(mappedBy = "assignment", fetch = FetchType.LAZY)
    @Builder.Default
    private List<StudentHomeworkSubmission> submissions = new ArrayList<>();
}
