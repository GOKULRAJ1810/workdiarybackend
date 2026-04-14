package com.workdiary.scheduler;

import com.workdiary.dto.WorkLogDto;
import com.workdiary.service.WorkLogService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

@Component
public class WeeklySummaryScheduler {

    private final WorkLogService workLogService;

    public WeeklySummaryScheduler(WorkLogService workLogService) {
        this.workLogService = workLogService;
    }

    // Every Monday at 8:00 AM - generate last week's summary
    @Scheduled(cron = "0 0 8 * * MON")
    public void generateWeeklySummary() {
        LocalDate lastMonday = LocalDate.now()
                .with(TemporalAdjusters.previous(DayOfWeek.MONDAY));
        LocalDate lastSunday = lastMonday.plusDays(6);

        try {
            WorkLogDto.WeeklySummaryResponse summary = workLogService.getWeeklySummary(lastMonday);

            String weekRange = lastMonday + " to " + lastSunday;
            System.out.println("✅ Weekly summary generated for week: " + weekRange);
            System.out.println("Summary: " + summary.getOverallSummary());

        } catch (Exception e) {
            System.err.println("❌ Failed to generate weekly summary: " + e.getMessage());
        }
    }
}
