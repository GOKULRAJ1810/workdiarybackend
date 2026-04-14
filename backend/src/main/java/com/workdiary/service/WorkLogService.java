package com.workdiary.service;

import com.workdiary.dto.WorkLogDto;
import com.workdiary.model.WorkLog;
import com.workdiary.repository.WorkLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WorkLogService {

    private final WorkLogRepository workLogRepository;
    private final GeminiService geminiService;

    public WorkLogService(WorkLogRepository workLogRepository, GeminiService geminiService) {
        this.workLogRepository = workLogRepository;
        this.geminiService = geminiService;
    }

    // ─── CREATE ──────────────────────────────────────────────────────────────

    public WorkLogDto.Response createLog(WorkLogDto.CreateRequest request) {
        LocalDate logDate = request.getLogDate() != null ? request.getLogDate() : LocalDate.now();

        // Generate summary and tags via LLM
        String summary = geminiService.summarizeWorkLog(
                request.getRawContent(),
                logDate.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        String tags = geminiService.extractTags(request.getRawContent());

        WorkLog log = new WorkLog();
        log.setLogDate(logDate);
        log.setRawContent(request.getRawContent());
        log.setSummary(summary);
        log.setTags(tags);
        log.setMood(request.getMood());

        WorkLog saved = workLogRepository.save(log);
        return mapToResponse(saved);
    }

    // ─── READ ─────────────────────────────────────────────────────────────────

    public List<WorkLogDto.Response> getAllLogs() {
        return workLogRepository.findAllByOrderByLogDateDesc()
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<WorkLogDto.Response> getLogsByDate(LocalDate date) {
        return workLogRepository.findByLogDateOrderByCreatedAtDesc(date)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<WorkLogDto.Response> getLogsByDateRange(LocalDate start, LocalDate end) {
        return workLogRepository.findByLogDateBetweenOrderByLogDateDesc(start, end)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<WorkLogDto.Response> getLogsByTag(String tag) {
        return workLogRepository.findByTagContaining(tag)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    public WorkLogDto.Response updateLog(Long id, WorkLogDto.UpdateRequest request) {
        WorkLog log = workLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Log not found with id: " + id));

        log.setRawContent(request.getRawContent());

        // Re-generate summary and tags
        String summary = geminiService.summarizeWorkLog(
                request.getRawContent(),
                log.getLogDate().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        String tags = geminiService.extractTags(request.getRawContent());

        log.setSummary(summary);
        log.setTags(tags);
        if (request.getMood() != null)
            log.setMood(request.getMood());

        return mapToResponse(workLogRepository.save(log));
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    public void deleteLog(Long id) {
        workLogRepository.deleteById(id);
    }

    // ─── SMART QUERY ──────────────────────────────────────────────────────────

    public WorkLogDto.QueryResponse smartQuery(WorkLogDto.QueryRequest request) {
        String query = request.getQuery().toLowerCase();

        // Fetch relevant logs based on query analysis
        List<WorkLog> relevantLogs = fetchRelevantLogs(query);

        // Build context string for LLM
        String context = buildLogsContext(relevantLogs);

        // Get LLM answer
        String answer = geminiService.answerQuery(request.getQuery(), context);

        WorkLogDto.QueryResponse response = new WorkLogDto.QueryResponse();
        response.setQuery(request.getQuery());
        response.setAnswer(answer);
        response.setLogs(relevantLogs.stream().map(this::mapToResponse).collect(Collectors.toList()));
        response.setTotalMatches(relevantLogs.size());

        return response;
    }

    // ─── WEEKLY SUMMARY ───────────────────────────────────────────────────────

    public WorkLogDto.WeeklySummaryResponse getWeeklySummary(LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);
        List<WorkLog> logs = workLogRepository.findByLogDateBetweenOrderByLogDateDesc(weekStart, weekEnd);

        String context = buildLogsContext(logs);
        String weekRange = weekStart.format(DateTimeFormatter.ofPattern("MMM dd")) +
                " - " + weekEnd.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"));
        String overallSummary = geminiService.generateWeeklySummary(context, weekRange);

        // Collect all tags
        List<String> allTags = logs.stream()
                .filter(l -> l.getTags() != null)
                .flatMap(l -> Arrays.stream(l.getTags().split(",")))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        WorkLogDto.WeeklySummaryResponse response = new WorkLogDto.WeeklySummaryResponse();
        response.setWeekStart(weekStart);
        response.setWeekEnd(weekEnd);
        response.setOverallSummary(overallSummary);
        response.setDailyLogs(logs.stream().map(this::mapToResponse).collect(Collectors.toList()));
        response.setTopTags(allTags);

        return response;
    }

    // ─── HELPERS ──────────────────────────────────────────────────────────────

    private List<WorkLog> fetchRelevantLogs(String query) {
        // Parse date-related queries
        if (query.contains("last week")) {
            LocalDate start = LocalDate.now().minusWeeks(1).with(java.time.DayOfWeek.MONDAY);
            return workLogRepository.findByLogDateBetweenOrderByLogDateDesc(start, LocalDate.now());
        }
        if (query.contains("this week")) {
            LocalDate start = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
            return workLogRepository.findByLogDateBetweenOrderByLogDateDesc(start, LocalDate.now());
        }
        if (query.contains("yesterday")) {
            return workLogRepository.findByLogDateOrderByCreatedAtDesc(LocalDate.now().minusDays(1));
        }
        if (query.contains("today")) {
            return workLogRepository.findByLogDateOrderByCreatedAtDesc(LocalDate.now());
        }
        if (query.contains("past") || query.contains("last")) {
            // Extract number of days
            for (int days = 1; days <= 30; days++) {
                if (query.contains(days + " day")) {
                    return workLogRepository.findByLogDateBetweenOrderByLogDateDesc(
                            LocalDate.now().minusDays(days), LocalDate.now());
                }
            }
            // Days of week
            Map<String, Integer> dayOffsets = Map.of(
                    "monday", 0, "tuesday", 1, "wednesday", 2, "thursday", 3,
                    "friday", 4, "saturday", 5, "sunday", 6);
            for (Map.Entry<String, Integer> entry : dayOffsets.entrySet()) {
                if (query.contains(entry.getKey())) {
                    LocalDate targetDay = LocalDate.now();
                    while (targetDay.getDayOfWeek().getValue() - 1 != entry.getValue()) {
                        targetDay = targetDay.minusDays(1);
                    }
                    return workLogRepository.findByLogDateBetweenOrderByLogDateDesc(targetDay, LocalDate.now());
                }
            }
        }

        // Keyword/technology search
        List<WorkLog> tagResults = new ArrayList<>();
        String[] words = query.split("\\s+");
        for (String word : words) {
            if (word.length() > 2) {
                tagResults.addAll(workLogRepository.findByTagContaining(word));
                tagResults.addAll(workLogRepository.searchByKeyword(word));
            }
        }

        // Deduplicate
        return tagResults.stream()
                .distinct()
                .sorted(Comparator.comparing(WorkLog::getLogDate).reversed())
                .collect(Collectors.toList());
    }

    private String buildLogsContext(List<WorkLog> logs) {
        if (logs.isEmpty())
            return "No work log entries found.";

        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, MMMM dd, yyyy");

        logs.stream()
                .sorted(Comparator.comparing(WorkLog::getLogDate))
                .forEach(log -> {
                    sb.append("📅 ").append(log.getLogDate().format(fmt)).append("\n");
                    sb.append("Raw: ").append(log.getRawContent()).append("\n");
                    if (log.getSummary() != null) {
                        sb.append("Summary: ").append(log.getSummary()).append("\n");
                    }
                    if (log.getTags() != null) {
                        sb.append("Tags: ").append(log.getTags()).append("\n");
                    }
                    sb.append("---\n");
                });

        return sb.toString();
    }

    public WorkLogDto.Response mapToResponse(WorkLog log) {
        WorkLogDto.Response response = new WorkLogDto.Response();
        response.setId(log.getId());
        response.setLogDate(log.getLogDate());
        response.setRawContent(log.getRawContent());
        response.setSummary(log.getSummary());
        response.setMood(log.getMood());
        response.setCreatedAt(log.getCreatedAt());
        response.setUpdatedAt(log.getUpdatedAt());

        if (log.getTags() != null && !log.getTags().isEmpty()) {
            response.setTags(Arrays.asList(log.getTags().split(",")));
        } else {
            response.setTags(new ArrayList<>());
        }

        return response;
    }
}
