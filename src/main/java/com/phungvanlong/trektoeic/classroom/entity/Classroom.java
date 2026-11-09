package com.phungvanlong.trektoeic.classroom.entity;

import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * Classroom entity representing physical or virtual rooms.
 */
@Entity
@Table(name = "classrooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Classroom extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "campus", nullable = false, length = 50)
    private Campus campus;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 20)
    @Builder.Default
    private RoomType roomType = RoomType.OFFLINE;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "equipment_tags", columnDefinition = "TEXT")
    @Builder.Default
    private String equipmentTags = "[]";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ClassroomStatus status = ClassroomStatus.AVAILABLE;
}
