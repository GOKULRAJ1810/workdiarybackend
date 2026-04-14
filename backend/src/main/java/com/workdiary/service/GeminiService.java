package com.workdiary.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key}")
    private String apiKey;

    private static final String MODEL = "gemini-2.5-flash";
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    public GeminiService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.webClient = WebClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String summarizeWorkLog(String rawContent, String date) {
        String prompt = String.format("""
                You are an IT professional's work diary assistant.
                Summarize the following work log entry for %s in a single concise line (max 15 words).
                Focus on the main accomplishment or task completed.

                Work Log:
                %s

                Provide ONLY the single-line summary, no preamble or extra text.
                """, date, rawContent);

        return callGemini(prompt);
    }

    public String extractTags(String rawContent) {
        String prompt = String.format("""
                Extract technical tags/keywords from this IT work log entry.
                Return ONLY a comma-separated list of lowercase tags (max 8 tags).
                Focus on: tools (jenkins, docker, kubernetes), activities (deployment, code-review, debugging),
                technologies (java, react, aws), and topics (meetings, sprint, release).

                Work Log:
                %s

                Return ONLY comma-separated tags, nothing else. Example: jenkins,deployment,code-review,java
                """, rawContent);

        return callGemini(prompt).toLowerCase().replaceAll("\\s+", "");
    }

    public String answerQuery(String query, String logsContext) {
        String prompt = String.format("""
                You are an IT professional's smart work diary assistant.
                Answer the following query based on the work log entries provided.
                Be specific, reference dates, and provide a useful summary.

                Query: %s

                Work Log Entries:
                %s

                Provide a clear, helpful answer. If asking about specific tasks/tools, group findings by date.
                If no relevant entries found, say so clearly.
                """, query, logsContext);

        return callGemini(prompt);
    }

    public String generateWeeklySummary(String logsContext, String weekRange) {
        String prompt = String.format(
                """
                        Generate a comprehensive weekly work summary report for an IT professional for the week of %s.

                        1. Start with a single professional paragraph that summarizes the week's major accomplishments, tools/technologies, milestones, and any blockers.
                        2. Use markdown formatting: **bold** for major achievements, *italics* for issues or risks.
                        3. After the paragraph, add a short markdown list of 4-6 key points under the heading **Key Points:**.
                        4. Do NOT repeat full raw logs. Use the logs only to inform the summary.

                        Based on these daily work logs:

                        %s

                        Output exactly one paragraph, followed by the markdown heading **Key Points:** and a concise bullet list.
                        """,
                weekRange, logsContext);

        return callGemini(prompt);
    }

    private String callGemini(String userMessage) {
        final int MAX_RETRIES = 3;
        final long INITIAL_WAIT = 1000; // 1 second

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                ObjectNode requestBody = objectMapper.createObjectNode();

                ArrayNode contentsArray = objectMapper.createArrayNode();
                ObjectNode content = objectMapper.createObjectNode();

                ArrayNode partsArray = objectMapper.createArrayNode();
                ObjectNode part = objectMapper.createObjectNode();
                part.put("text", userMessage);
                partsArray.add(part);

                content.set("parts", partsArray);
                contentsArray.add(content);
                requestBody.set("contents", contentsArray);

                ObjectNode generationConfig = objectMapper.createObjectNode();
                generationConfig.put("temperature", 0.3);
                generationConfig.put("topK", 40);
                generationConfig.put("topP", 0.95);
                generationConfig.put("maxOutputTokens", 1024);
                requestBody.set("generationConfig", generationConfig);

                String url = String.format("/v1beta/models/%s:generateContent?key=%s", MODEL, apiKey);

                String responseBody = webClient.post()
                        .uri(url)
                        .bodyValue(requestBody.toString())
                        .retrieve()
                        .bodyToMono(String.class)
                        .block();

                JsonNode response = objectMapper.readTree(responseBody);
                String text = response.path("candidates").get(0).path("content").path("parts").get(0).path("text")
                        .asText();
                return sanitizeModelText(text);

            } catch (Exception e) {
                String errorMsg = e.getMessage();
                boolean isRetryable = errorMsg != null
                        && (errorMsg.contains("503") || errorMsg.contains("Service Unavailable")
                                || errorMsg.contains("timeout") || errorMsg.contains("Connection refused"));

                if (isRetryable && attempt < MAX_RETRIES) {
                    long waitTime = INITIAL_WAIT * (long) Math.pow(2, attempt - 1);
                    System.err.println("⚠️ Gemini API temporarily unavailable (attempt " + attempt + "/" + MAX_RETRIES
                            + "). Retrying in " + waitTime + "ms...");
                    try {
                        Thread.sleep(waitTime);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                } else {
                    // Graceful fallback when API fails
                    System.err.println("⚠️ Gemini API unavailable: " + e.getMessage());
                    return generateLocalSummary(userMessage);
                }
            }
        }

        return generateLocalSummary(userMessage);
    }

    private String sanitizeModelText(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.trim();
        String[] markers = { "Provide ONLY", "Return ONLY", "Provide only", "Return only", "Provide ONLY the",
                "Return ONLY the" };
        for (String marker : markers) {
            int idx = cleaned.indexOf(marker);
            if (idx > 0) {
                cleaned = cleaned.substring(0, idx).trim();
            }
        }
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    private String generateLocalSummary(String userMessage) {
        if (userMessage.contains("weekly work summary report") || userMessage.contains("single paragraph summary")) {
            return generateWeeklyFallback(userMessage);
        }

        String content = "";
        if (userMessage.contains("Work Log:\n")) {
            content = userMessage.substring(userMessage.indexOf("Work Log:\n") + 10);
        } else if (userMessage.contains("Based on these daily work logs:\n")) {
            content = userMessage.substring(userMessage.indexOf("Based on these daily work logs:\n") + 31);
        } else if (userMessage.contains("Work Log Entries:\n")) {
            content = userMessage.substring(userMessage.indexOf("Work Log Entries:\n") + 18);
        }

        if (!content.isEmpty()) {
            String[] sentences = content.split("\\.\\s+");
            String localSummary = sentences[0] + (sentences.length > 1 ? ". " + sentences[1] + "." : "");
            return localSummary;
        } else {
            return "Unable to generate summary.";
        }
    }

    private String generateWeeklyFallback(String userMessage) {
        List<String> entries = new ArrayList<>();
        String[] lines = userMessage.split("\\r?\\n");
        String date = null;
        String raw = null;

        for (String line : lines) {
            if (line.startsWith("📅 ")) {
                date = line.substring(2).trim();
            } else if (line.startsWith("Raw: ")) {
                raw = line.substring(5).trim();
            } else if (line.startsWith("---")) {
                if (date != null && raw != null) {
                    entries.add("On " + date + ", " + raw);
                }
                date = null;
                raw = null;
            }
        }
        if (date != null && raw != null) {
            entries.add("On " + date + ", " + raw);
        }

        if (entries.isEmpty()) {
            return "Unable to generate summary.";
        }

        StringBuilder paragraph = new StringBuilder("**Weekly summary:** ");
        for (int i = 0; i < entries.size(); i++) {
            paragraph.append(entries.get(i));
            if (i < entries.size() - 1) {
                paragraph.append(" ");
            } else {
                paragraph.append(".");
            }
        }

        StringBuilder keyPoints = new StringBuilder("\n\n**Key Points:**\n");
        for (int i = 0; i < entries.size() && i < 5; i++) {
            String entry = entries.get(i);
            String point = entry;
            if (entry.contains(", ")) {
                point = entry.substring(entry.indexOf(", ") + 2);
            }
            if (point.length() > 120) {
                point = point.substring(0, 117).trim() + "...";
            }
            keyPoints.append("- ").append(point).append("\n");
        }

        return paragraph.toString() + keyPoints.toString().trim();
    }
}
