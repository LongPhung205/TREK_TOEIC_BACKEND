package com.phungvanlong.trektoeic.teacher.entity;

import lombok.*;
import jakarta.persistence.*;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkTestPart {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id", nullable = false)
    private ToeicTest test;

    @Column(name = "part_number", nullable = false)
    private Short partNumber;
}
