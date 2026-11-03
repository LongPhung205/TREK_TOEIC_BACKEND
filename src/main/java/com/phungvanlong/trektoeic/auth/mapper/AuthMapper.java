package com.phungvanlong.trektoeic.auth.mapper;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    @Mapping(target = "id", source = "account.id")
    @Mapping(target = "email", source = "account.email")
    @Mapping(target = "phoneNumber", source = "account.phoneNumber")
    @Mapping(target = "role", source = "account.role.roleCode")
    @Mapping(target = "fullName", source = "userProfile.fullName")
    @Mapping(target = "avatarUrl", source = "userProfile.avatarUrl")
    @Mapping(target = "targetScore", source = "studentProfile.targetScore")
    UserInfoResponse toUserInfoResponse(Account account, UserProfile userProfile, StudentProfile studentProfile);
}

