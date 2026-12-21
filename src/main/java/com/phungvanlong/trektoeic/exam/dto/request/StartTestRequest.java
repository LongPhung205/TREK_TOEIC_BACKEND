package com.phungvanlong.trektoeic.exam.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;

import java.util.List;

/**
 * DTO yêu cầu khởi tạo lượt thi / luyện tập theo Part.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartTestRequest {

    private AttemptMode mode; // FULL_TEST hoặc PRACTICE_PART

    private List<Integer> parts; // Danh sách Part muốn luyện (ví dụ: [1, 2])
}
