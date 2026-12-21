package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhiteboardStateResponse {
    private Long roomId;
    private List<String> strokes;
}

