package com.workdiary.controller;

import com.workdiary.dto.WorkLogDto;
import com.workdiary.service.ExportService;
import com.workdiary.service.WorkLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api/logs")
@CrossOrigin(origins = "*")
public class WorkLogController {

    private final WorkLogService workLogService;
    private final ExportService exportService;

    public WorkLogController(WorkLogService workLogService, ExportService exportService) {
        this.workLogService = workLogService;
        this.exportService = exportService;
    }

    // ─── CREATE ──────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<WorkLogDto.Response> createLog(@RequestBody WorkLogDto.CreateRequest request) {
        return ResponseEntity.ok(workLogService.createLog(request));
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<WorkLogDto.Response>> getAllLogs() {
        return ResponseEntity.ok(workLogService.getAllLogs());
    }

    @GetMapping("/date/{date}")
    public ResponseEntity<List<WorkLogDto.Response>> getLogsByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(workLogService.getLogsByDate(date));
    }

    @GetMapping("/range")
    public ResponseEntity<List<WorkLogDto.Response>> getLogsByRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(workLogService.getLogsByDateRange(start, end));
    }

    @GetMapping("/tag/{tag}")
    public ResponseEntity<List<WorkLogDto.Response>> getLogsByTag(@PathVariable String tag) {
        return ResponseEntity.ok(workLogService.getLogsByTag(tag));
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    @PutMapping("/{id}")
    public ResponseEntity<WorkLogDto.Response> updateLog(
            @PathVariable Long id,
            @RequestBody WorkLogDto.UpdateRequest request) {
        return ResponseEntity.ok(workLogService.updateLog(id, request));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLog(@PathVariable Long id) {
        workLogService.deleteLog(id);
        return ResponseEntity.noContent().build();
    }

    // ─── SMART QUERY ──────────────────────────────────────────────────────────

    @PostMapping("/query")
    public ResponseEntity<WorkLogDto.QueryResponse> smartQuery(@RequestBody WorkLogDto.QueryRequest request) {
        return ResponseEntity.ok(workLogService.smartQuery(request));
    }

    // ─── WEEKLY SUMMARY ───────────────────────────────────────────────────────

    @GetMapping("/weekly-summary")
    public ResponseEntity<WorkLogDto.WeeklySummaryResponse> getWeeklySummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        if (weekStart == null) {
            weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        }
        return ResponseEntity.ok(workLogService.getWeeklySummary(weekStart));
    }

    // ─── EXPORT ───────────────────────────────────────────────────────────────

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        try {
            byte[] pdf = exportService.exportToPdf(start, end);
            String filename = "workdiary_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".pdf";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        try {
            byte[] csv = exportService.exportToCsv(start, end);
            String filename = "workdiary_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".csv";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .body(csv);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
