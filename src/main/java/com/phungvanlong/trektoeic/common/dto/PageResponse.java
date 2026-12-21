package com.phungvanlong.trektoeic.common.dto;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.domain.Page;

import java.util.Collections;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageResponse<T> {

    private List<T> content;
    private int pageNumber;
    private int pageSize;
    private long totalElements;
    private int totalPages;
    @JsonProperty("last")
    private boolean isLast;

    @JsonProperty("number")
    public int getNumber() {
        return pageNumber;
    }

    @JsonProperty("size")
    public int getSize() {
        return pageSize;
    }

    @JsonProperty("first")
    public boolean isFirst() {
        return pageNumber == 0;
    }

    @JsonProperty("empty")
    public boolean isEmpty() {
        return content == null || content.isEmpty();
    }

    public static <T> PageResponse<T> from(Page<T> page) {
        if (page == null) {
            return PageResponse.<T>builder()
                    .content(Collections.emptyList())
                    .pageNumber(0)
                    .pageSize(0)
                    .totalElements(0)
                    .totalPages(0)
                    .isLast(true)
                    .build();
        }
        return PageResponse.<T>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }
}

