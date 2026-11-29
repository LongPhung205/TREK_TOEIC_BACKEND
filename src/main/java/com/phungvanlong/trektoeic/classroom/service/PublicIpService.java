package com.phungvanlong.trektoeic.classroom.service;

import com.phungvanlong.trektoeic.classroom.dto.response.PublicIpResponse;
import jakarta.servlet.http.HttpServletRequest;

public interface PublicIpService {

    PublicIpResponse resolvePublicIp(HttpServletRequest request);
}
