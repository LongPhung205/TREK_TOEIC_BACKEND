package com.phungvanlong.trektoeic.course;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.phungvanlong.trektoeic.course.service.VietnamHolidayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;


class VietnamHolidayServiceTest {

    private VietnamHolidayService holidayService;

    @BeforeEach
    void setUp() {
        holidayService = new VietnamHolidayService();
    }

    @Test
    @DisplayName("Năm 2026: Nhận diện chính xác Tết Dương lịch, 30/4, 1/5 và Quốc khánh 2/9")
    void testSolarHolidays2026() {
        // Tết Dương lịch
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 1, 1)));
        assertEquals("Tết Dương lịch", holidayService.getHolidayName(LocalDate.of(2026, 1, 1)));

        // 30/4 & 1/5
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 4, 30)));
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 5, 1)));

        // Quốc khánh 2/9
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 9, 1)));
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 9, 2)));

        // Ngày Nhà giáo Việt Nam 20/11
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 11, 20)));
        assertEquals("Ngày Nhà giáo Việt Nam (20/11)", holidayService.getHolidayName(LocalDate.of(2026, 11, 20)));

        // Ngày thường không phải ngày lễ
        assertFalse(holidayService.isHoliday(LocalDate.of(2026, 3, 15)));
        assertFalse(holidayService.isHoliday(LocalDate.of(2026, 6, 20)));
    }

    @Test
    @DisplayName("Năm 2026: Tự động tính toán Tết Nguyên Đán Bính Ngọ qua IBM ICU4J (Tháng 2/2026)")
    void testLunarTet2026() {
        // Mùng 1 Tết Bính Ngọ 2026 là ngày 17/02/2026 Dương lịch
        LocalDate tetMung1 = LocalDate.of(2026, 2, 17);
        assertTrue(holidayService.isHoliday(tetMung1));
        assertTrue(holidayService.getHolidayName(tetMung1).contains("Mùng 1 Tết"));

        // Mùng 2, Mùng 3, Mùng 4, Mùng 5 Tết
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 2, 18))); // Mùng 2
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 2, 19))); // Mùng 3
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 2, 20))); // Mùng 4
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 2, 21))); // Mùng 5

        // Ngày 29/30 tháng Chạp (trước mùng 1)
        assertTrue(holidayService.isHoliday(LocalDate.of(2026, 2, 16)));
    }

    @Test
    @DisplayName("Năm 2026: Tự động tính toán Giỗ Tổ Hùng Vương 10/03 Âm lịch qua IBM ICU4J")
    void testHungKing2026() {
        // Giỗ Tổ Hùng Vương 10/03 Âm lịch năm 2026 rơi vào ngày 26/04/2026 Dương lịch (Chủ Nhật)
        LocalDate gioTo = LocalDate.of(2026, 4, 26);
        assertTrue(holidayService.isHoliday(gioTo));
        assertTrue(holidayService.getHolidayName(gioTo).contains("Giỗ Tổ Hùng Vương"));

        // Do ngày 26/04/2026 là Chủ Nhật -> Hệ thống phải tự động tính nghỉ bù vào ngày kế tiếp!
        Map<LocalDate, String> holidays2026 = holidayService.computeHolidaysForYear(2026);
        boolean hasCompensatoryDay = holidays2026.entrySet().stream()
                .anyMatch(entry -> entry.getValue().contains("Nghỉ bù") && entry.getValue().contains("Giỗ Tổ"));
        assertTrue(hasCompensatoryDay, "Phải có ngày nghỉ bù khi Giỗ Tổ rơi vào cuối tuần");
    }

    @Test
    @DisplayName("Năm 2027: Tự động tính toán chính xác không cần sửa code (Tết Đinh Mùi tháng 2/2027)")
    void testYear2027DynamicCalculation() {
        // 2027: 30 Tết là ngày 06/02/2027, Mùng 1 Tết Đinh Mùi 2027 là ngày 07/02/2027 Dương lịch
        LocalDate tet2027GiaoThua = LocalDate.of(2027, 2, 6);
        assertTrue(holidayService.isHoliday(tet2027GiaoThua));
        assertTrue(holidayService.getHolidayName(tet2027GiaoThua).contains("30 Tết"));

        LocalDate tet2027Mung1 = LocalDate.of(2027, 2, 7);
        assertTrue(holidayService.isHoliday(tet2027Mung1));
        assertTrue(holidayService.getHolidayName(tet2027Mung1).contains("Mùng 1 Tết"));

        // Mùng 2 Tết 2027 (08/02/2027)
        assertTrue(holidayService.isHoliday(LocalDate.of(2027, 2, 8)));
    }

    @Test
    @DisplayName("Hàm convertToLunar chuyển đổi chuẩn xác từ Dương lịch sang Âm lịch")
    void testConvertToLunar() {
        // Ngày 17/02/2026 Dương lịch phải là ngày 1 tháng 1 Âm lịch
        VietnamHolidayService.LunarDate lunar = holidayService.convertToLunar(LocalDate.of(2026, 2, 17));
        assertEquals(1, lunar.month());
        assertEquals(1, lunar.day());
        assertFalse(lunar.isLeap());
    }
}
