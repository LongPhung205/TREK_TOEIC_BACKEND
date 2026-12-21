package com.phungvanlong.trektoeic.timetable.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.timetable.dto.TimetableGridResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.timetable.service.TimetableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping({"/api/v1/admin/timetable", "/admin/timetable"})
@RequiredArgsConstructor
@Tag(name = "Admin Timetable", description = "Endpoints for Master Timetable matrix grid and Excel export")
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
public class AdminTimetableController {

    private final TimetableService timetableService;

    @GetMapping
    @Operation(summary = "Get weekly timetable matrix grid by campus and date in week")
    public ResponseEntity<ApiResponse<TimetableGridResponse>> getWeeklyTimetable(
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        TimetableGridResponse grid = timetableService.getWeeklyTimetable(campus, date);
        return ResponseEntity.ok(ApiResponse.success(grid));
    }

    @GetMapping("/export-excel")
    @Operation(summary = "Export master weekly timetable to Excel (.xlsx)")
    public ResponseEntity<byte[]> exportTimetableExcel(
            @RequestParam(required = false) String campus,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        TimetableGridResponse grid = timetableService.getWeeklyTimetable(campus, date);
        byte[] excelBytes = timetableService.exportWeeklyTimetableExcel(campus, date);

        String filename = String.format("TrekToeic_ThoiKhoaBieu_%s_%s.xlsx",
                grid.getWeekStartDate().format(DateTimeFormatter.ofPattern("yyyyMMdd")),
                grid.getWeekEndDate().format(DateTimeFormatter.ofPattern("yyyyMMdd")));

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
