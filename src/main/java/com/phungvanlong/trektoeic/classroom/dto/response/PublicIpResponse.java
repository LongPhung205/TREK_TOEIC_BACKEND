package com.phungvanlong.trektoeic.classroom.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicIpResponse {

    private String ip;
    private String clientIp;
    private String echoIp;
    private Boolean isPublic;
    private String source;
}
