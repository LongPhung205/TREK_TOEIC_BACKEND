package com.phungvanlong.trektoeic.common;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;


class PageResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Chuyển đổi từ Spring Data Page sang PageResponse chính xác")
    void testFromSpringPage() {
        List<String> content = List.of("Item A", "Item B");
        PageRequest pageRequest = PageRequest.of(1, 2);
        Page<String> springPage = new PageImpl<>(content, pageRequest, 10);

        PageResponse<String> response = PageResponse.from(springPage);

        assertNotNull(response);
        assertEquals(2, response.getContent().size());
        assertEquals(1, response.getPageNumber());
        assertEquals(2, response.getPageSize());
        assertEquals(10L, response.getTotalElements());
        assertEquals(5, response.getTotalPages());
        assertFalse(response.isLast());
        assertFalse(response.isFirst());
        assertFalse(response.isEmpty());
    }

    @Test
    @DisplayName("Xử lý an toàn khi đầu vào Spring Page là null")
    void testFromNullSpringPage() {
        PageResponse<String> response = PageResponse.from(null);

        assertNotNull(response);
        assertTrue(response.getContent().isEmpty());
        assertEquals(0, response.getPageNumber());
        assertEquals(0, response.getPageSize());
        assertEquals(0L, response.getTotalElements());
        assertEquals(0, response.getTotalPages());
        assertTrue(response.isLast());
        assertTrue(response.isFirst());
        assertTrue(response.isEmpty());
    }

    @Test
    @DisplayName("Serialize JSON chứa đầy đủ các trường tương thích với cả PageResponse và SpringPageResponse trên Frontend")
    void testJsonSerializationCompatibility() throws Exception {
        List<String> content = List.of("Record 1");
        PageRequest pageRequest = PageRequest.of(0, 10);
        Page<String> springPage = new PageImpl<>(content, pageRequest, 1);

        PageResponse<String> response = PageResponse.from(springPage);
        String json = objectMapper.writeValueAsString(response);

        assertNotNull(json);

        // Đọc lại dưới dạng Map để kiểm tra sự hiện diện của các thuộc tính
        Map<?, ?> map = objectMapper.readValue(json, Map.class);

        // Các thuộc tính của PageResponse truyền thống
        assertEquals(0, map.get("pageNumber"));
        assertEquals(10, map.get("pageSize"));
        assertEquals(1, map.get("totalElements"));
        assertEquals(1, map.get("totalPages"));

        // Các thuộc tính alias tương thích với Spring Data / SpringPageResponse
        assertEquals(0, map.get("number"));
        assertEquals(10, map.get("size"));
        assertEquals(true, map.get("last"));
        assertEquals(true, map.get("first"));
        assertEquals(false, map.get("empty"));
    }
}
