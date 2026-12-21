package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountProfileResponse {

    private Long id;
    private String email;
    private String phoneNumber;
    private RoleType role;
    private AccountStatus statusAccount;
    private String fullName;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String avatarUrl;
    private String address;
    private String bio;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Chuyên biệt cho vai trò STUDENT
    private StudentProfileResponse studentProfile;

    // Chuyên biệt cho vai trò TEACHER
    private TeacherProfileResponse teacherProfile;
}
