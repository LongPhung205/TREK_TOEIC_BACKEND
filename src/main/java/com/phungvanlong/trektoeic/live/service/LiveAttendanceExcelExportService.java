package com.phungvanlong.trektoeic.live.service;

import lombok.*;
import org.apache.poi.ss.usermodel.*;
import com.phungvanlong.trektoeic.live.dto.response.LiveParticipantAuditItemResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveSessionSummaryResponse;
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
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Slf4j
public class LiveAttendanceExcelExportService {

    private static final String FONT_NAME = "Times New Roman";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public byte[] exportSessionAttendance(LiveSessionSummaryResponse summary) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("BaoCaoDiemDanh_Buoi" + summary.getSessionNumber());
            sheet.setDisplayGridlines(true);

            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle subtitleStyle = createSubtitleStyle(workbook);
            CellStyle labelStyle = createLabelStyle(workbook);
            CellStyle valueStyle = createValueStyle(workbook);
            CellStyle tableHeaderStyle = createTableHeaderStyle(workbook);
            CellStyle dataCellStyle = createDataCellStyle(workbook);
            CellStyle centerDataCellStyle = createCenterDataCellStyle(workbook);

            int rowIdx = 0;

            // Row 0: Center Brand Name
            Row titleRow = sheet.createRow(rowIdx++);
            titleRow.setHeightInPoints(24);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("TRUNG TAM NGOAI NGU TREK TOEIC");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            // Row 1: Subtitle
            Row subRow = sheet.createRow(rowIdx++);
            subRow.setHeightInPoints(20);
            Cell subCell = subRow.createCell(0);
            subCell.setCellValue("BAO CAO DIEM DANH LOP HOC TRUC TUYEN (PH04)");
            subCell.setCellStyle(subtitleStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 8));

            rowIdx++; // Empty line

            // Info Grid
            Row infoRow1 = sheet.createRow(rowIdx++);
            createInfoCell(infoRow1, 0, "Lop hoc:", labelStyle);
            createInfoCell(infoRow1, 1, summary.getClassCode() + " - " + summary.getClassName(), valueStyle);
            createInfoCell(infoRow1, 4, "Buoi hoc so:", labelStyle);
            createInfoCell(infoRow1, 5, "Buoi " + summary.getSessionNumber(), valueStyle);

            Row infoRow2 = sheet.createRow(rowIdx++);
            createInfoCell(infoRow2, 0, "Ngay day:", labelStyle);
            createInfoCell(infoRow2, 1, summary.getSessionDate() != null ? summary.getSessionDate().format(DATE_FMT) : "N/A", valueStyle);
            createInfoCell(infoRow2, 4, "Khung gio:", labelStyle);
            createInfoCell(infoRow2, 5, summary.getStartTime() + " - " + summary.getEndTime(), valueStyle);

            Row infoRow3 = sheet.createRow(rowIdx++);
            createInfoCell(infoRow3, 0, "Giang vien:", labelStyle);
            createInfoCell(infoRow3, 1, summary.getTeacherName() != null ? summary.getTeacherName() : "N/A", valueStyle);
            createInfoCell(infoRow3, 4, "Ty le chuyen can:", labelStyle);
            createInfoCell(infoRow3, 5, (summary.getAttendanceRate() != null ? summary.getAttendanceRate() : 0.0) + "%", valueStyle);

            Row infoRow4 = sheet.createRow(rowIdx++);
            createInfoCell(infoRow4, 0, "Tong hoc vien:", labelStyle);
            createInfoCell(infoRow4, 1, String.valueOf(summary.getTotalEnrolled() != null ? summary.getTotalEnrolled() : 0), valueStyle);
            createInfoCell(infoRow4, 4, "Thong ke:", labelStyle);
            createInfoCell(infoRow4, 5, String.format("Co mat: %d | Muon: %d | Ve som: %d | Vang: %d",
                    summary.getPresentCount() != null ? summary.getPresentCount() : 0,
                    summary.getLateCount() != null ? summary.getLateCount() : 0,
                    summary.getLeftEarlyCount() != null ? summary.getLeftEarlyCount() : 0,
                    summary.getAbsentCount() != null ? summary.getAbsentCount() : 0), valueStyle);

            rowIdx++; // Empty line

            // Table Headers
            String[] headers = {
                    "STT", "Ma HV", "Ho Va Ten", "Email",
                    "Gio Vao Dau", "Gio Roi Cuoi", "Thoi Luong (phut)",
                    "Trang Thai", "Ghi Chu"
            };

            Row headerRow = sheet.createRow(rowIdx++);
            headerRow.setHeightInPoints(22);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(tableHeaderStyle);
            }

            // Table Data
            List<LiveParticipantAuditItemResponse> participants = summary.getParticipants();
            if (participants != null && !participants.isEmpty()) {
                int stt = 1;
                for (LiveParticipantAuditItemResponse p : participants) {
                    Row dataRow = sheet.createRow(rowIdx++);
                    dataRow.setHeightInPoints(19);

                    Cell c0 = dataRow.createCell(0);
                    c0.setCellValue(stt++);
                    c0.setCellStyle(centerDataCellStyle);

                    Cell c1 = dataRow.createCell(1);
                    c1.setCellValue(p.getUserId() != null ? "HV" + String.format("%04d", p.getUserId()) : "N/A");
                    c1.setCellStyle(centerDataCellStyle);

                    Cell c2 = dataRow.createCell(2);
                    c2.setCellValue(p.getFullName() != null ? p.getFullName() : "");
                    c2.setCellStyle(dataCellStyle);

                    Cell c3 = dataRow.createCell(3);
                    c3.setCellValue(p.getEmail() != null ? p.getEmail() : "");
                    c3.setCellStyle(dataCellStyle);

                    Cell c4 = dataRow.createCell(4);
                    c4.setCellValue(p.getFirstJoinTime() != null ? p.getFirstJoinTime().format(TIME_FMT) : "--:--");
                    c4.setCellStyle(centerDataCellStyle);

                    Cell c5 = dataRow.createCell(5);
                    c5.setCellValue(p.getLastLeaveTime() != null ? p.getLastLeaveTime().format(TIME_FMT) : "--:--");
                    c5.setCellStyle(centerDataCellStyle);

                    Cell c6 = dataRow.createCell(6);
                    int mins = p.getTotalDurationSeconds() != null ? p.getTotalDurationSeconds() / 60 : 0;
                    c6.setCellValue(mins);
                    c6.setCellStyle(centerDataCellStyle);

                    Cell c7 = dataRow.createCell(7);
                    c7.setCellValue(translateStatus(p.getAttendanceStatus()));
                    c7.setCellStyle(centerDataCellStyle);

                    Cell c8 = dataRow.createCell(8);
                    c8.setCellValue(p.getNote() != null ? p.getNote() : "");
                    c8.setCellStyle(dataCellStyle);
                }
            } else {
                Row emptyRow = sheet.createRow(rowIdx++);
                Cell c = emptyRow.createCell(0);
                c.setCellValue("Chua co du lieu diem danh hoc vien trong buoi hoc nay.");
                c.setCellStyle(dataCellStyle);
                sheet.addMergedRegion(new CellRangeAddress(rowIdx - 1, rowIdx - 1, 0, headers.length - 1));
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                int currentWidth = sheet.getColumnWidth(i);
                sheet.setColumnWidth(i, Math.max(currentWidth + 1024, 3200));
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("Failed to export attendance session Excel: {}", e.getMessage(), e);
            throw new RuntimeException("Loi tao file Excel bao cao diem danh", e);
        }
    }

    private String translateStatus(String status) {
        if (status == null) return "VANG MAT";
        return switch (status.toUpperCase()) {
            case "PRESENT" -> "CO MAT";
            case "LATE" -> "DI MUON";
            case "LEFT_EARLY" -> "VE SOM";
            case "EXCUSED" -> "CO PHEP";
            case "ABSENT", "ABSENT_UNEXCUSED" -> "VANG MAT";
            default -> status;
        };
    }

    private void createInfoCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 16);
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
        font.setFontHeightInPoints((short) 12);
        font.setBold(true);
        font.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createLabelStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private CellStyle createValueStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        return style;
    }

    private CellStyle createTableHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private CellStyle createDataCellStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(style);
        return style;
    }

    private CellStyle createCenterDataCellStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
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
    }
}
