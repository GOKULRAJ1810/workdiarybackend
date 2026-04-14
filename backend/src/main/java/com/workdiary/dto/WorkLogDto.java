package com.workdiary.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class WorkLogDto {

    public static class CreateRequest {
        private LocalDate logDate;
        private String rawContent;
        private String mood;

        public LocalDate getLogDate() {
            return logDate;
        }

        public void setLogDate(LocalDate logDate) {
            this.logDate = logDate;
        }

        public String getRawContent() {
            return rawContent;
        }

        public void setRawContent(String rawContent) {
            this.rawContent = rawContent;
        }

        public String getMood() {
            return mood;
        }

        public void setMood(String mood) {
            this.mood = mood;
        }
    }

    public static class UpdateRequest {
        private String rawContent;
        private String mood;

        public String getRawContent() {
            return rawContent;
        }

        public void setRawContent(String rawContent) {
            this.rawContent = rawContent;
        }

        public String getMood() {
            return mood;
        }

        public void setMood(String mood) {
            this.mood = mood;
        }
    }

    public static class Response {
        private Long id;
        private LocalDate logDate;
        private String rawContent;
        private String summary;
        private List<String> tags;
        private String mood;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public LocalDate getLogDate() {
            return logDate;
        }

        public void setLogDate(LocalDate logDate) {
            this.logDate = logDate;
        }

        public String getRawContent() {
            return rawContent;
        }

        public void setRawContent(String rawContent) {
            this.rawContent = rawContent;
        }

        public String getSummary() {
            return summary;
        }

        public void setSummary(String summary) {
            this.summary = summary;
        }

        public List<String> getTags() {
            return tags;
        }

        public void setTags(List<String> tags) {
            this.tags = tags;
        }

        public String getMood() {
            return mood;
        }

        public void setMood(String mood) {
            this.mood = mood;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
        }

        public LocalDateTime getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
        }
    }

    public static class QueryRequest {
        private String query;

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }
    }

    public static class QueryResponse {
        private String query;
        private String answer;
        private List<Response> logs;
        private int totalMatches;

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }

        public List<Response> getLogs() {
            return logs;
        }

        public void setLogs(List<Response> logs) {
            this.logs = logs;
        }

        public int getTotalMatches() {
            return totalMatches;
        }

        public void setTotalMatches(int totalMatches) {
            this.totalMatches = totalMatches;
        }
    }

    public static class WeeklySummaryResponse {
        private LocalDate weekStart;
        private LocalDate weekEnd;
        private String overallSummary;
        private List<Response> dailyLogs;
        private List<String> topTags;

        public LocalDate getWeekStart() {
            return weekStart;
        }

        public void setWeekStart(LocalDate weekStart) {
            this.weekStart = weekStart;
        }

        public LocalDate getWeekEnd() {
            return weekEnd;
        }

        public void setWeekEnd(LocalDate weekEnd) {
            this.weekEnd = weekEnd;
        }

        public String getOverallSummary() {
            return overallSummary;
        }

        public void setOverallSummary(String overallSummary) {
            this.overallSummary = overallSummary;
        }

        public List<Response> getDailyLogs() {
            return dailyLogs;
        }

        public void setDailyLogs(List<Response> dailyLogs) {
            this.dailyLogs = dailyLogs;
        }

        public List<String> getTopTags() {
            return topTags;
        }

        public void setTopTags(List<String> topTags) {
            this.topTags = topTags;
        }
    }
}
