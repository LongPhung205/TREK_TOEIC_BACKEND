package com.phungvanlong.trektoeic.course.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ibm.icu.util.ChineseCalendar;
import com.ibm.icu.util.TimeZone;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Service tính toán ngày nghỉ lễ toàn quốc của Việt Nam tự động (Dương lịch & Âm lịch).
 * Tích hợp IBM ICU4J (ChineseCalendar) để tính toán chính xác ngày lễ Âm lịch
 * (Tết Nguyên Đán, Giỗ Tổ Hùng Vương) cho bất kỳ năm nào mà không cần hardcode danh sách.
 * Hỗ trợ tự động tính ngày nghỉ bù theo Bộ luật Lao động Việt Nam.
 */
@Service
public class VietnamHolidayService {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    // Cache kết quả kiểm tra từng năm để tối ưu hiệu năng O(1)
    private final Map<Integer, Map<LocalDate, String>> holidayCacheByYear = new HashMap<>();

    /**
     * Kiểm tra xem ngày cụ thể có phải là ngày nghỉ lễ toàn quốc (hoặc nghỉ bù) không.
     *
     * @param date ngày cần kiểm tra
     * @return true nếu là ngày nghỉ lễ hoặc ngày nghỉ bù
     */
    public boolean isHoliday(LocalDate date) {
        if (date == null) {
            return false;
        }
        return getHolidayName(date) != null;
    }

    /**
     * Lấy tên ngày nghỉ lễ (nếu có).
     *
     * @param date ngày cần kiểm tra
     * @return Tên ngày lễ (VD: "Tết Nguyên Đán (Mùng 1)", "Giỗ Tổ Hùng Vương") hoặc null nếu là ngày bình thường
     */
    public String getHolidayName(LocalDate date) {
        if (date == null) {
            return null;
        }
        Map<LocalDate, String> yearHolidays = holidayCacheByYear.computeIfAbsent(date.getYear(), this::computeHolidaysForYear);
        return yearHolidays.get(date);
    }

    /**
     * Tính toán toàn bộ danh sách ngày nghỉ lễ chính thức và ngày nghỉ bù cho một năm Dương lịch.
     */
    public synchronized Map<LocalDate, String> computeHolidaysForYear(int year) {
        Map<LocalDate, String> holidays = new HashMap<>();
        List<LocalDate> weekendHolidays = new ArrayList<>();

        // 1. CÁC NGÀY NGHỈ LỄ DƯƠNG LỊCH CỐ ĐỊNH
        // 1.1. Tết Dương lịch (01/01)
        LocalDate newYear = LocalDate.of(year, 1, 1);
        holidays.put(newYear, "Tết Dương lịch");
        if (isWeekend(newYear)) {
            weekendHolidays.add(newYear);
        }

        // 1.2. Ngày Giải phóng Miền Nam (30/04) & Quốc tế Lao động (01/05)
        LocalDate liberationDay = LocalDate.of(year, 4, 30);
        LocalDate laborDay = LocalDate.of(year, 5, 1);
        holidays.put(liberationDay, "Ngày Giải phóng Miền Nam (30/4)");
        holidays.put(laborDay, "Ngày Quốc tế Lao động (1/5)");
        if (isWeekend(liberationDay)) {
            weekendHolidays.add(liberationDay);
        }
        if (isWeekend(laborDay)) {
            weekendHolidays.add(laborDay);
        }

        // 1.3. Quốc khánh (02/09) và 1 ngày liền kề (01/09 hoặc 03/09 theo quy định Chính phủ)
        LocalDate nationalDay = LocalDate.of(year, 9, 2);
        LocalDate nationalDayEve = LocalDate.of(year, 9, 1);
        holidays.put(nationalDayEve, "Nghỉ lễ Quốc khánh (1/9)");
        holidays.put(nationalDay, "Quốc khánh (2/9)");
        if (isWeekend(nationalDayEve)) {
            weekendHolidays.add(nationalDayEve);
        }
        if (isWeekend(nationalDay)) {
            weekendHolidays.add(nationalDay);
        }

        // 1.4. Ngày Nhà giáo Việt Nam (20/11) - Toàn trung tâm nghỉ học/nghỉ dạy tri ân thầy cô
        LocalDate teachersDay = LocalDate.of(year, 11, 20);
        holidays.put(teachersDay, "Ngày Nhà giáo Việt Nam (20/11)");
        if (isWeekend(teachersDay)) {
            weekendHolidays.add(teachersDay);
        }

        // 2. CÁC NGÀY NGHỈ LỄ ÂM LỊCH (DÒ TỰ ĐỘNG QUA IBM ICU4J)
        // Duyệt toàn bộ các ngày từ 01/01 đến 31/05 Dương lịch để tìm Tết Nguyên Đán và Giỗ Tổ
        LocalDate scanStart = LocalDate.of(year, 1, 1);
        LocalDate scanEnd = LocalDate.of(year, 5, 31);

        LocalDate curr = scanStart;
        while (!curr.isAfter(scanEnd)) {
            LunarDate lunar = convertToLunar(curr);

            // Giỗ Tổ Hùng Vương (10/03 Âm lịch)
            if (lunar.month == 3 && lunar.day == 10 && !lunar.isLeap) {
                holidays.put(curr, "Giỗ Tổ Hùng Vương (10/3 Âm lịch)");
                if (isWeekend(curr)) {
                    weekendHolidays.add(curr);
                }
            }

            // Tết Nguyên Đán: Nghỉ từ 29 tháng Chạp (tháng 12 AL) đến hết Mùng 5 tháng Giêng (tháng 1 AL)
            if (!lunar.isLeap) {
                if (lunar.month == 12 && (lunar.day == 29 || lunar.day == 30)) {
                    holidays.put(curr, "Tết Nguyên Đán (" + lunar.day + " Tết)");
                    if (isWeekend(curr)) {
                        weekendHolidays.add(curr);
                    }
                } else if (lunar.month == 1 && lunar.day >= 1 && lunar.day <= 5) {
                    holidays.put(curr, "Tết Nguyên Đán (Mùng " + lunar.day + " Tết)");
                    if (isWeekend(curr)) {
                        weekendHolidays.add(curr);
                    }
                }
            }

            curr = curr.plusDays(1);
        }

        // 3. TÍNH TOÁN NGÀY NGHỈ BÙ CHO CÁC NGÀY LỄ RƠI VÀO THỨ 7 HOẶC CHỦ NHẬT
        // Sắp xếp các ngày lễ rơi vào cuối tuần theo thứ tự thời gian
        Collections.sort(weekendHolidays);
        for (LocalDate weekendHoliday : weekendHolidays) {
            LocalDate compensatoryDay = weekendHoliday.plusDays(1);
            // Tìm ngày làm việc kế tiếp chưa phải là ngày lễ hoặc cuối tuần
            while (isWeekend(compensatoryDay) || holidays.containsKey(compensatoryDay)) {
                compensatoryDay = compensatoryDay.plusDays(1);
            }
            holidays.put(compensatoryDay, "Nghỉ bù (" + holidays.get(weekendHoliday) + ")");
        }

        return holidays;
    }

    /**
     * Chuyển đổi LocalDate Dương lịch sang ngày Âm lịch bằng IBM ICU4J ChineseCalendar.
     */
    public LunarDate convertToLunar(LocalDate solarDate) {
        ChineseCalendar cc = new ChineseCalendar(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        cc.setTime(Date.from(solarDate.atTime(12, 0).atZone(VIETNAM_ZONE).toInstant()));

        int lunarMonth = cc.get(ChineseCalendar.MONTH) + 1; // 0-based to 1-based
        int lunarDay = cc.get(ChineseCalendar.DAY_OF_MONTH);
        boolean isLeap = cc.get(ChineseCalendar.IS_LEAP_MONTH) == 1;

        return new LunarDate(lunarMonth, lunarDay, isLeap);
    }

    private boolean isWeekend(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    /**
     * Record đại diện cho ngày Âm lịch.
     */
    public record LunarDate(int month, int day, boolean isLeap) {}
}
