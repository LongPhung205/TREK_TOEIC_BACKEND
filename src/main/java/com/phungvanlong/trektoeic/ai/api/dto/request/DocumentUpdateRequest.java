package com.phungvanlong.trektoeic.ai.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
