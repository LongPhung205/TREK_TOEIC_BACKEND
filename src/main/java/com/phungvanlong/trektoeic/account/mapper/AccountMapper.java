package com.phungvanlong.trektoeic.account.mapper;

import com.phungvanlong.trektoeic.account.dto.response.AccountAuditLogResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.AccountSessionResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminAccountItemResponse;
import com.phungvanlong.trektoeic.account.dto.response.NotificationSettingResponse;
import com.phungvanlong.trektoeic.account.dto.response.StudentProfileResponse;
import com.phungvanlong.trektoeic.account.dto.response.TeacherProfileResponse;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountAuditLog;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import com.phungvanlong.trektoeic.account.entity.UserNotificationSetting;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountMapper {

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "email", source = "account.email")
    @Mapping(target = "phoneNumber", source = "account.phoneNumber")
    @Mapping(target = "role", source = "account.role.roleCode")
    @Mapping(target = "statusAccount", source = "account.statusAccount")
    @Mapping(target = "fullName", source = "userProfile.fullName")
    @Mapping(target = "gender", source = "userProfile.gender")
    @Mapping(target = "dateOfBirth", source = "userProfile.dateOfBirth")
    @Mapping(target = "avatarUrl", source = "userProfile.avatarUrl")
    @Mapping(target = "address", source = "userProfile.address")
    @Mapping(target = "bio", source = "userProfile.bio")
    @Mapping(target = "createdAt", source = "account.createdAt")
    @Mapping(target = "updatedAt", source = "account.updatedAt")
    @Mapping(target = "studentProfile", source = "studentProfile")
    @Mapping(target = "teacherProfile", source = "teacherProfile")
    AccountProfileResponse toAccountProfileResponse(Account account, UserProfile userProfile, StudentProfile studentProfile, TeacherProfile teacherProfile);

    StudentProfileResponse toStudentProfileResponse(StudentProfile studentProfile);

    TeacherProfileResponse toTeacherProfileResponse(TeacherProfile teacherProfile);

    @Mapping(target = "id", source = "session.id")
    @Mapping(target = "isCurrentSession", source = "isCurrentSession")
    AccountSessionResponse toSessionResponse(AccountSession session, boolean isCurrentSession);

    NotificationSettingResponse toNotificationSettingResponse(UserNotificationSetting setting);

    AccountAuditLogResponse toAuditLogResponse(AccountAuditLog log);

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "email", source = "account.email")
    @Mapping(target = "phoneNumber", source = "account.phoneNumber")
    @Mapping(target = "role", source = "account.role.roleCode")
    @Mapping(target = "statusAccount", source = "account.statusAccount")
    @Mapping(target = "fullName", source = "userProfile.fullName")
    @Mapping(target = "gender", source = "userProfile.gender")
    @Mapping(target = "avatarUrl", source = "userProfile.avatarUrl")
    @Mapping(target = "lastLoginAt", source = "account.lastLoginAt")
    @Mapping(target = "lastLoginIp", source = "account.lastLoginIp")
    @Mapping(target = "failedAttempts", source = "account.failedAttempts")
    @Mapping(target = "lockUntil", source = "account.lockUntil")
    @Mapping(target = "createdAt", source = "account.createdAt")
    @Mapping(target = "updatedAt", source = "account.updatedAt")
    AdminAccountItemResponse toAdminAccountItemResponse(Account account, UserProfile userProfile);
}
