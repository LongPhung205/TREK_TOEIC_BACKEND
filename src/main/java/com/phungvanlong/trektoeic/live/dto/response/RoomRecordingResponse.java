package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomRecordingResponse {

    private Long id;
    private Long roomId;
    private String fileName;
    private String fileUrl;
    private Long fileSizeBytes;
    private Integer durationSeconds;
    private String status;
    private LocalDateTime createdAt;
}
