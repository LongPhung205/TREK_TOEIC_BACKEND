package com.phungvanlong.trektoeic.auth.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterTempData implements Serializable {
    private static final long serialVersionUID = 1L;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String passwordHash;
    private Integer targetScore;
    private String registrationIp;
}

