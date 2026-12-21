package com.phungvanlong.trektoeic.ai.api.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentUpdateRequest {
    @NotBlank
    @Size(max = 255)
    private String sourceName;

    @NotBlank
    private String category;
}
