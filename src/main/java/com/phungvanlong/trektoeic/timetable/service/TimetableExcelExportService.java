package com.phungvanlong.trektoeic.timetable.service;

import lombok.*;
import org.apache.poi.ss.usermodel.*;
import com.phungvanlong.trektoeic.timetable.dto.TimetableDailyCellDto;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;
import com.phungvanlong.trektoeic.timetable.dto.TimetableRoomRowDto;
import com.phungvanlong.trektoeic.timetable.dto.TimetableSessionDto;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class TimetableExcelExportService {

    private static final String FONT_NAME = "Times New Roman";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public byte[] exportWeeklyTimetable(TimetableGridResponse grid) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Create styles
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle subtitleStyle = createSubtitleStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle subHeaderStyle = createSubHeaderStyle(workbook);
            CellStyle dataCellStyle = createDataCellStyle(workbook);
            CellStyle emptyCellStyle = createEmptyCellStyle(workbook);
            CellStyle summaryStyle = createSummaryStyle(workbook);

            // ==========================================
            // SHEET 1: THỜI KHÓA BIỂU TUẦN
            // ==========================================
            Sheet sheet1 = workbook.createSheet("Thời Khóa Biểu Tuần");
            sheet1.setDisplayGridlines(true);

            int rowIdx = 0;

            // Row 0: Center Brand Name
            Row titleRow = sheet1.createRow(rowIdx++);
            titleRow.setHeightInPoints(24);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("TRUNG TÂM NGOẠI NGỮ TREK TOEIC");
            titleCell.setCellStyle(titleStyle);
            sheet1.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            // Row 1: Subtitle & Date range
            String campusText = grid.getSelectedCampus() != null ? grid.getSelectedCampus() : "TẤT CẢ CƠ SỞ";
            String dateRange = grid.getWeekStartDate().format(DATE_FMT) + " - " + grid.getWeekEndDate().format(DATE_FMT);
            Row subRow = sheet1.createRow(rowIdx++);
            subRow.setHeightInPoints(20);
            Cell subCell = subRow.createCell(0);
            subCell.setCellValue("THỜI KHÓA BIỂU TỔNG THỂ HÀNG TUẦN (Tuần: " + dateRange + " | Cơ sở: " + campusText + ")");
            subCell.setCellStyle(subtitleStyle);
            sheet1.addMergedRegion(new CellRangeAddress(1, 1, 0, 8));

            // Row 2: Empty spacer
            sheet1.createRow(rowIdx++).setHeightInPoints(8);

            // Row 3: Grid Table Headers
            Row headerRow = sheet1.createRow(rowIdx++);
            headerRow.setHeightInPoints(28);

            String[] staticHeaders = {"Phòng Học / Campus", "Sức Chứa"};
            for (int i = 0; i < staticHeaders.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(staticHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            // Days of week (columns 2 to 8)
            String[] dayNames = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật"};
            for (int i = 0; i < grid.getWeekDates().size() && i < 7; i++) {
                Cell cell = headerRow.createCell(i + 2);
                String label = dayNames[i] + "\n(" + grid.getWeekDates().get(i).format(SHORT_DATE_FMT) + ")";
                cell.setCellValue(label);
                cell.setCellStyle(headerStyle);
            }

            // Data Rows for Sheet 1
            for (TimetableRoomRowDto roomRow : grid.getRows()) {
                Row r = sheet1.createRow(rowIdx++);
                r.setHeightInPoints(46);

                // Col 0: Room Code & Campus
                Cell c0 = r.createCell(0);
                c0.setCellValue(roomRow.getClassroomCode() + "\n(" + roomRow.getCampus() + ")");
                c0.setCellStyle(subHeaderStyle);

                // Col 1: Capacity
                Cell c1 = r.createCell(1);
                c1.setCellValue(roomRow.getCapacity() != null ? roomRow.getCapacity() + " chỗ" : "-");
                c1.setCellStyle(subHeaderStyle);

                // Col 2..8: Daily cells
                for (int d = 0; d < roomRow.getCells().size() && d < 7; d++) {
                    TimetableDailyCellDto dailyCell = roomRow.getCells().get(d);
                    Cell cDay = r.createCell(d + 2);

                    if (dailyCell.getSessions() == null || dailyCell.getSessions().isEmpty()) {
                        cDay.setCellValue("Trống");
                        cDay.setCellStyle(emptyCellStyle);
                    } else {
                        StringBuilder sb = new StringBuilder();
                        for (TimetableSessionDto session : dailyCell.getSessions()) {
                            if (sb.length() > 0) sb.append("\n---\n");
                            sb.append(session.getClassCode())
                                    .append(" (").append(session.getStartTime().format(TIME_FMT))
                                    .append("-").append(session.getEndTime().format(TIME_FMT)).append(")\n")
                                    .append("GV: ").append(session.getTeacherName() != null ? session.getTeacherName() : "N/A");
                            if (Boolean.TRUE.equals(session.getIsSubstitute())) {
                                sb.append(" [Dạy thay]");
                            }
                            sb.append("\nSĩ số: ").append(session.getCurrentStudents() != null ? session.getCurrentStudents() : 0)
                                    .append("/").append(session.getMaxStudents() != null ? session.getMaxStudents() : 0);
                        }
                        cDay.setCellValue(sb.toString());
                        cDay.setCellStyle(dataCellStyle);
                    }
                }
            }

            // Auto-size columns for Sheet 1
            sheet1.setColumnWidth(0, 18 * 256);
            sheet1.setColumnWidth(1, 12 * 256);
            for (int i = 2; i <= 8; i++) {
                sheet1.setColumnWidth(i, 26 * 256);
            }

            // ==========================================
            // SHEET 2: THỐNG KÊ CÔNG SUẤT PHÒNG
            // ==========================================
            Sheet sheet2 = workbook.createSheet("Thống Kê Công Suất Phòng");
            sheet2.setDisplayGridlines(true);

            int s2RowIdx = 0;

            // Title Sheet 2
            Row s2TitleRow = sheet2.createRow(s2RowIdx++);
            s2TitleRow.setHeightInPoints(24);
            Cell s2TitleCell = s2TitleRow.createCell(0);
            s2TitleCell.setCellValue("THỐNG KÊ CÔNG SUẤT VÀ TỶ LỆ LẤP ĐẦY PHÒNG HỌC");
            s2TitleCell.setCellStyle(titleStyle);
            sheet2.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            // Subtitle Sheet 2
            Row s2SubRow = sheet2.createRow(s2RowIdx++);
            s2SubRow.setHeightInPoints(20);
            Cell s2SubCell = s2SubRow.createCell(0);
            s2SubCell.setCellValue("Đơn vị tính: 21 ca học tiêu chuẩn/tuần | Tuần: " + dateRange);
            s2SubCell.setCellStyle(subtitleStyle);
            sheet2.addMergedRegion(new CellRangeAddress(1, 1, 0, 7));

            // Spacer
            sheet2.createRow(s2RowIdx++).setHeightInPoints(8);

            // Headers Sheet 2
            Row s2HeaderRow = sheet2.createRow(s2RowIdx++);
            s2HeaderRow.setHeightInPoints(26);
            String[] s2Headers = {"STT", "Mã Phòng", "Cơ Sở (Campus)", "Sức Chứa", "Hình Thức", "Trạng Thái", "Tổng Số Buổi / Tuần", "Tỷ Lệ Lấp Đầy (%)"};
            for (int i = 0; i < s2Headers.length; i++) {
                Cell c = s2HeaderRow.createCell(i);
                c.setCellValue(s2Headers[i]);
                c.setCellStyle(headerStyle);
            }

            int stt = 1;
            int totalSessionsAllRooms = 0;
            for (TimetableRoomRowDto rowDto : grid.getRows()) {
                Row r = sheet2.createRow(s2RowIdx++);
                r.setHeightInPoints(20);

                totalSessionsAllRooms += (rowDto.getTotalSessionsInWeek() != null ? rowDto.getTotalSessionsInWeek() : 0);

                Cell c0 = r.createCell(0); c0.setCellValue(stt++); c0.setCellStyle(subHeaderStyle);
                Cell c1 = r.createCell(1); c1.setCellValue(rowDto.getClassroomCode()); c1.setCellStyle(subHeaderStyle);
                Cell c2 = r.createCell(2); c2.setCellValue(rowDto.getCampus() != null ? rowDto.getCampus() : ""); c2.setCellStyle(subHeaderStyle);
                Cell c3 = r.createCell(3); c3.setCellValue(rowDto.getCapacity() != null ? rowDto.getCapacity() : 0); c3.setCellStyle(subHeaderStyle);
                Cell c4 = r.createCell(4); c4.setCellValue(rowDto.getRoomType() != null ? rowDto.getRoomType().name() : ""); c4.setCellStyle(subHeaderStyle);
                Cell c5 = r.createCell(5); c5.setCellValue(rowDto.getStatus() != null ? rowDto.getStatus().name() : ""); c5.setCellStyle(subHeaderStyle);
                Cell c6 = r.createCell(6); c6.setCellValue(rowDto.getTotalSessionsInWeek() != null ? rowDto.getTotalSessionsInWeek() : 0); c6.setCellStyle(subHeaderStyle);
                Cell c7 = r.createCell(7); c7.setCellValue(String.format("%.1f%%", rowDto.getRoomUtilizationRate() != null ? rowDto.getRoomUtilizationRate() : 0.0)); c7.setCellStyle(subHeaderStyle);
            }

            // Summary Row Sheet 2
            Row summaryRow = sheet2.createRow(s2RowIdx++);
            summaryRow.setHeightInPoints(24);
            Cell sumLabel = summaryRow.createCell(0);
            sumLabel.setCellValue("TỔNG CỘNG / TRUNG BÌNH TOÀN HỆ THỐNG");
            sumLabel.setCellStyle(summaryStyle);
            sheet2.addMergedRegion(new CellRangeAddress(s2RowIdx - 1, s2RowIdx - 1, 0, 5));

            for (int i = 1; i <= 5; i++) {
                summaryRow.createCell(i).setCellStyle(summaryStyle);
            }

            Cell sumSessions = summaryRow.createCell(6);
            sumSessions.setCellValue(totalSessionsAllRooms + " buổi");
            sumSessions.setCellStyle(summaryStyle);

            Cell avgRate = summaryRow.createCell(7);
            avgRate.setCellValue(String.format("%.1f%%", grid.getAverageUtilizationRate() != null ? grid.getAverageUtilizationRate() : 0.0));
            avgRate.setCellStyle(summaryStyle);

            // Auto-size columns for Sheet 2
            for (int i = 0; i < s2Headers.length; i++) {
                sheet2.setColumnWidth(i, 20 * 256);
            }
            sheet2.setColumnWidth(0, 8 * 256);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Failed to generate master timetable Excel: {}", e.getMessage(), e);
            throw new RuntimeException("Could not export timetable excel", e);
        }
    }

    // ==========================================
    // CellStyle Builders
    // ==========================================
    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 14);
        font.setBold(true);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createSubtitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setItalic(true);
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);

        // #1E40AF Navy blue
        byte[] rgb = new byte[]{(byte) 30, (byte) 64, (byte) 175};
        ((XSSFCellStyle) style).setFillForegroundColor(new XSSFColor(rgb, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        setBorders(style);
        return style;
    }

    private CellStyle createSubHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 10);
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        setBorders(style);
        return style;
    }

    private CellStyle createDataCellStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.TOP);
        style.setWrapText(true);
        setBorders(style);
        return style;
    }

    private CellStyle createEmptyCellStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 10);
        font.setItalic(true);
        font.setColor(IndexedColors.GREY_40_PERCENT.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private CellStyle createSummaryStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setBold(true);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);

        byte[] rgb = new byte[]{(byte) 224, (byte) 242, (byte) 254}; // #E0F2FE light blue
        ((XSSFCellStyle) style).setFillForegroundColor(new XSSFColor(rgb, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private void setBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }
}
