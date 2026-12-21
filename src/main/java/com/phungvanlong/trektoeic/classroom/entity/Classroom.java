package com.phungvanlong.trektoeic.classroom.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;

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

    @Column(name = "campus", nullable = false, length = 50)
    private String campus;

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
