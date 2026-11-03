package com.phungvanlong.trektoeic.account.entity;

import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Entity
@Table(name = "role")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_code", unique = true, nullable = false, length = 30)
    private RoleType roleCode;

    @Column(name = "role_name", nullable = false, length = 50)
    private String roleName;
}

