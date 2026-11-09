package com.phungvanlong.trektoeic.student.entity;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;
import jakarta.persistence.*;
import lombok.*;

/**
 * Entity tracking class transfer requests between classes.
 */
@Entity
@Table(name = "student_class_transfers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentClassTransfer extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_account_id", nullable = false)
    private Account student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_class_id", nullable = false)
    private CourseClass fromClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_class_id", nullable = false)
    private CourseClass toClass;

    @Column(name = "request_reason", nullable = false, columnDefinition = "TEXT")
    private String requestReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private TransferStatus status = TransferStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    private Account approvedBy;

    @Column(name = "approval_note", columnDefinition = "TEXT")
    private String approvalNote;
}
